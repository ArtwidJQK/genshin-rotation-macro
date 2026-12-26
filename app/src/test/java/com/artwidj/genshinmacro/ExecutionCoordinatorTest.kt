package com.artwidj.genshinmacro.domain.engine

import com.artwidj.genshinmacro.domain.model.*
import kotlinx.coroutines.test.*
import com.artwidj.genshinmacro.domain.model.ActionType
import com.artwidj.genshinmacro.domain.model.CalibrationProfile
import com.artwidj.genshinmacro.domain.model.NormalizedPoint
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.RotationStep
import com.artwidj.genshinmacro.domain.model.ScreenOrientation
import com.artwidj.genshinmacro.domain.model.ViewportInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections

private class FakeGestureDispatcher(
    initialConnected: Boolean = true
) : GestureDispatcher {
    private val _connectionState = MutableStateFlow(
        ServiceConnectionState(connected = initialConnected, lastEventMessage = "Fake")
    )
    override val connectionState: StateFlow<ServiceConnectionState> = _connectionState.asStateFlow()

    val dispatched = Collections.synchronizedList(mutableListOf<GestureCommand>())
    @Volatile var cancelCount = 0
    @Volatile var behavior: suspend (GestureCommand, Int) -> GestureResult = { cmd, _ ->
        GestureResult.Completed(cmd, cmd.durationMs)
    }

    fun setConnected(connected: Boolean) {
        _connectionState.value = ServiceConnectionState(connected = connected)
    }

    override suspend fun dispatch(command: GestureCommand): GestureResult {
        dispatched.add(command)
        return behavior(command, dispatched.size)
    }

    override fun cancelActive() {
        cancelCount += 1
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ExecutionCoordinatorTest {
    private val landscapeViewport = ViewportInfo(
        widthPx = 2400,
        heightPx = 1080,
        orientation = ScreenOrientation.LANDSCAPE
    )
    private val matchingCalibration = CalibrationProfile(
        orientation = ScreenOrientation.LANDSCAPE,
        viewport = landscapeViewport
    )

    private fun sampleRotation(stepCount: Int = 3, delayMs: Long = 100L): Rotation = Rotation(
        id = "rot-1",
        name = "Test Rotation",
        orientation = ScreenOrientation.LANDSCAPE,
        steps = (1..stepCount).map { idx ->
            RotationStep.single(
                id = "step-$idx",
                label = "Step $idx",
                actionType = if (idx == 2) ActionType.HOLD else ActionType.TAP,
                point = NormalizedPoint(0.2f * idx, 0.5f),
                holdDurationMs = 300L,
                delayAfterMs = delayMs
            )
        }
    )

    @Test
    fun `completes all steps sequentially`() = runTest {
        val dispatcher = FakeGestureDispatcher()
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { }
        )

        val started = coordinator.start(sampleRotation(3), landscapeViewport, matchingCalibration)
        assertTrue(started)
        advanceUntilIdle()

        val state = coordinator.state.value
        assertEquals(ExecutionPhase.COMPLETED, state.phase)
        assertEquals(3, state.completedSteps)
        assertEquals(0, state.skippedSteps)
        assertEquals(3, dispatcher.dispatched.size)
    }

    @Test
    fun `prevents duplicate execution loops on concurrent start`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val dispatcher = FakeGestureDispatcher().apply {
            behavior = { cmd, _ ->
                gate.await()
                GestureResult.Completed(cmd, 10L)
            }
        }
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { }
        )

        val first = async { coordinator.start(sampleRotation(2), landscapeViewport, matchingCalibration) }
        val second = async { coordinator.start(sampleRotation(2), landscapeViewport, matchingCalibration) }
        advanceUntilIdle()

        assertTrue(first.await() != second.await())
        assertEquals(ExecutionPhase.RUNNING, coordinator.state.value.phase)
        assertEquals(1, dispatcher.dispatched.size)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(ExecutionPhase.COMPLETED, coordinator.state.value.phase)
        assertEquals(2, dispatcher.dispatched.size)
    }

    @Test
    fun `pause during in-flight gesture cancels and resume retries same step`() = runTest {
        val firstAttemptGate = CompletableDeferred<Unit>()
        var attempts = 0
        val dispatcher = FakeGestureDispatcher().apply {
            behavior = { cmd, _ ->
                attempts += 1
                if (attempts == 1) {
                    firstAttemptGate.await()
                    GestureResult.Failed(GestureFailureReason.GESTURE_CANCELLED, "cancelled")
                } else {
                    GestureResult.Completed(cmd, 10L)
                }
            }
        }
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { }
        )

        assertTrue(coordinator.start(sampleRotation(2), landscapeViewport, matchingCalibration))
        advanceUntilIdle()
        assertEquals(ExecutionPhase.RUNNING, coordinator.state.value.phase)

        assertTrue(coordinator.pause())
        assertEquals(ExecutionPhase.PAUSED, coordinator.state.value.phase)
        assertEquals(0, coordinator.state.value.currentStepIndex)
        assertTrue(dispatcher.cancelCount >= 1)

        firstAttemptGate.complete(Unit)
        advanceUntilIdle()
        // Still paused at step 0, late cancellation must not move state to ERROR.
        assertEquals(ExecutionPhase.PAUSED, coordinator.state.value.phase)

        assertTrue(coordinator.resume())
        advanceUntilIdle()
        assertEquals(ExecutionPhase.COMPLETED, coordinator.state.value.phase)
        assertEquals(2, coordinator.state.value.completedSteps)
        // Attempt 1 (paused/cancelled) + Attempt 2 (step 1) + Attempt 3 (step 2)
        assertEquals(3, attempts)
    }

    @Test
    fun `pause during post-step delay advances to next step on resume`() = runTest {
        val delayGate = CompletableDeferred<Unit>()
        val dispatcher = FakeGestureDispatcher()
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { delayGate.await() }
        )

        assertTrue(coordinator.start(sampleRotation(2, delayMs = 500L), landscapeViewport, matchingCalibration))
        advanceUntilIdle()
        assertEquals(StepSubPhase.WAITING_DELAY, coordinator.state.value.subPhase)

        assertTrue(coordinator.pause())
        assertEquals(ExecutionPhase.PAUSED, coordinator.state.value.phase)
        assertEquals(1, coordinator.state.value.currentStepIndex)

        delayGate.complete(Unit)
        assertTrue(coordinator.resume())
        advanceUntilIdle()

        assertEquals(ExecutionPhase.COMPLETED, coordinator.state.value.phase)
        assertEquals(2, coordinator.state.value.completedSteps)
        assertEquals(2, dispatcher.dispatched.size)
    }

    @Test
    fun `skip while paused advances strictly one step`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val dispatcher = FakeGestureDispatcher().apply {
            behavior = { cmd, index ->
                if (index == 1) gate.await()
                GestureResult.Completed(cmd, 10L)
            }
        }
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { }
        )

        assertTrue(coordinator.start(sampleRotation(3), landscapeViewport, matchingCalibration))
        advanceUntilIdle()
        assertTrue(coordinator.pause())

        assertTrue(coordinator.skip())
        assertEquals(ExecutionPhase.PAUSED, coordinator.state.value.phase)
        assertEquals(1, coordinator.state.value.currentStepIndex)
        assertEquals(1, coordinator.state.value.skippedSteps)

        gate.complete(Unit)
        assertTrue(coordinator.resume())
        advanceUntilIdle()
        assertEquals(ExecutionPhase.COMPLETED, coordinator.state.value.phase)
        assertEquals(2, coordinator.state.value.completedSteps)
        assertEquals(1, coordinator.state.value.skippedSteps)
    }

    @Test
    fun `rapid double skip while running does not double skip`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val dispatcher = FakeGestureDispatcher().apply {
            behavior = { cmd, _ ->
                gate.await()
                GestureResult.Completed(cmd, 10L)
            }
        }
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { }
        )

        assertTrue(coordinator.start(sampleRotation(4), landscapeViewport, matchingCalibration))
        advanceUntilIdle()

        val firstSkip = coordinator.skip()
        val secondSkip = coordinator.skip()
        assertTrue(firstSkip)
        assertFalse(secondSkip)
        assertEquals(1, coordinator.state.value.skippedSteps)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(ExecutionPhase.COMPLETED, coordinator.state.value.phase)
        assertEquals(3, coordinator.state.value.completedSteps)
        assertEquals(1, coordinator.state.value.skippedSteps)
    }

    @Test
    fun `stop cancels pending execution and allows clean restart`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var block = true
        val dispatcher = FakeGestureDispatcher().apply {
            behavior = { cmd, _ ->
                if (block) gate.await()
                GestureResult.Completed(cmd, 10L)
            }
        }
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { }
        )

        assertTrue(coordinator.start(sampleRotation(2), landscapeViewport, matchingCalibration))
        advanceUntilIdle()

        assertTrue(coordinator.stop())
        assertEquals(ExecutionPhase.STOPPED, coordinator.state.value.phase)

        block = false
        gate.complete(Unit)
        assertTrue(coordinator.start(sampleRotation(2), landscapeViewport, matchingCalibration))
        advanceUntilIdle()
        assertEquals(ExecutionPhase.COMPLETED, coordinator.state.value.phase)
    }

    @Test
    fun `service disconnect transitions active run to error without auto resume`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val dispatcher = FakeGestureDispatcher().apply {
            behavior = { cmd, _ ->
                gate.await()
                GestureResult.Completed(cmd, 10L)
            }
        }
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { }
        )

        assertTrue(coordinator.start(sampleRotation(2), landscapeViewport, matchingCalibration))
        advanceUntilIdle()

        dispatcher.setConnected(false)
        coordinator.onServiceDisconnected("Disconnected")
        gate.complete(Unit)
        advanceUntilIdle()

        val state = coordinator.state.value
        assertEquals(ExecutionPhase.ERROR, state.phase)
        assertEquals(ExecutionErrorCode.SERVICE_DISCONNECTED, state.error?.code)

        // Reconnecting must NOT auto-resume.
        dispatcher.setConnected(true)
        advanceUntilIdle()
        assertEquals(ExecutionPhase.ERROR, coordinator.state.value.phase)
    }

    @Test
    fun `blocks start when calibration mismatches`() = runTest {
        val dispatcher = FakeGestureDispatcher()
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { }
        )
        val staleCalibration = CalibrationProfile(
            orientation = ScreenOrientation.LANDSCAPE,
            viewport = ViewportInfo(2200, 1000, ScreenOrientation.LANDSCAPE)
        )

        val started = coordinator.start(
            rotation = sampleRotation(2),
            viewport = landscapeViewport,
            calibrationProfile = staleCalibration,
            requireCalibrationMatch = true
        )
        assertFalse(started)
        assertEquals(ExecutionPhase.ERROR, coordinator.state.value.phase)
        assertEquals(ExecutionErrorCode.CALIBRATION_MISMATCH, coordinator.state.value.error?.code)
        assertEquals(0, dispatcher.dispatched.size)
    }

    @Test
    fun `blocks start when service disconnected`() = runTest {
        val dispatcher = FakeGestureDispatcher(initialConnected = false)
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = DefaultExecutionCoordinator(
            gestureDispatcher = dispatcher,
            dispatcher = testDispatcher,
            delayFn = { }
        )

        val started = coordinator.start(sampleRotation(2), landscapeViewport, matchingCalibration)
        assertFalse(started)
        assertEquals(ExecutionPhase.ERROR, coordinator.state.value.phase)
        assertEquals(ExecutionErrorCode.SERVICE_DISCONNECTED, coordinator.state.value.error?.code)
    }
    @Test fun mixedParallelLoopsUseOneDispatchAndExactWaits() = runTest {
        val fake = FakeGestureDispatcher()
        val runner = DefaultExecutionCoordinator(fake, StandardTestDispatcher(testScheduler))
        val p = NormalizedPoint(.2f,.3f)
        val q = NormalizedPoint(.4f,.7f)
        val step = RotationStep(label = "mixed", groups = listOf(
            ActionGroup(mode = ExecutionMode.PARALLEL, actions = listOf(
                RotationAction.Joystick(center = p, target = q, durationMs = 500),
                RotationAction.Tap(point = q))),
            ActionGroup(actions = listOf(RotationAction.Delay(durationMs = 60),
                RotationAction.Drag(path = listOf(p,q,p),durationMs = 90,delayAfterMs = 40)))
        ))
        val r = sampleRotation().copy(steps = listOf(step), loop = LoopSettings(count = 3, intervalMs = 400))
        assertTrue(runner.start(r, landscapeViewport, matchingCalibration))
        advanceUntilIdle()
        assertEquals(1100L, currentTime)
        assertEquals(6, fake.dispatched.size)
        val batch = fake.dispatched.first() as GestureCommand.Batch
        assertEquals(listOf(500L,50L),batch.strokes.map { it.durationMs })
        assertEquals(2,batch.strokes.first().points.size)
        assertEquals(500L,batch.durationMs)
        assertEquals("3/3",runner.state.value.loopText)
    }

    @Test fun infiniteStopDuringIntervalPreventsFurtherDispatch() = runTest {
        val fake = FakeGestureDispatcher()
        val runner = DefaultExecutionCoordinator(fake, StandardTestDispatcher(testScheduler))
        val r = sampleRotation(1,0).copy(loop = LoopSettings(LoopMode.INFINITE,intervalMs = 100))
        runner.start(r,landscapeViewport,matchingCalibration)
        advanceTimeBy(250)
        assertEquals("3/∞", runner.state.value.loopText)
        assertFalse(runner.skip())
        assertTrue(runner.stop())
        advanceUntilIdle()
        assertEquals(3,fake.dispatched.size)
    }

    @Test fun pauseInMixedStepNeverReplaysEarlierActions() = runTest {
        val fake = FakeGestureDispatcher()
        val runner = DefaultExecutionCoordinator(fake, StandardTestDispatcher(testScheduler))
        val step = RotationStep(label = "s", groups = listOf(newGroup(),
            ActionGroup(actions = listOf(RotationAction.Delay(durationMs = 120))), newGroup()))
        runner.start(sampleRotation().copy(steps = listOf(step)),landscapeViewport,matchingCalibration)
        runCurrent()
        assertTrue(runner.pause())
        assertTrue(runner.resume())
        assertFalse(runner.resume())
        advanceUntilIdle()
        assertEquals(2,fake.dispatched.size)
    }
    @Test fun viewportChangeBlocksNextOperation() = runTest {
        val fake = FakeGestureDispatcher()
        var valid = true
        val runner = DefaultExecutionCoordinator(fake, StandardTestDispatcher(testScheduler), permitted = { valid })
        runner.start(sampleRotation(),landscapeViewport,matchingCalibration)
        runCurrent()
        valid = false
        advanceUntilIdle()
        assertEquals(1, fake.dispatched.size)
        assertEquals(ExecutionErrorCode.CALIBRATION_MISMATCH, runner.state.value.error?.code)
    }

    @Test fun rejectedDispatchCannotContinueInfiniteLoop() = runTest {
        val fake = FakeGestureDispatcher().apply {
            behavior = { _, _ -> GestureResult.Failed(GestureFailureReason.DISPATCH_REJECTED, "rejected") }
        }
        val runner = DefaultExecutionCoordinator(fake, StandardTestDispatcher(testScheduler))
        runner.start(sampleRotation().copy(loop = LoopSettings(LoopMode.INFINITE)),landscapeViewport,matchingCalibration)
        advanceUntilIdle()
        assertEquals(1, fake.dispatched.size)
        assertEquals(ExecutionPhase.ERROR,runner.state.value.phase)
    }

    @Test fun rejectsStationarySwipeBeforeFirstTap() = runTest {
        val fake = FakeGestureDispatcher()
        val runner = DefaultExecutionCoordinator(fake, StandardTestDispatcher(testScheduler))
        val p = NormalizedPoint(.5f,.5f)
        val bad = RotationStep(label = "bad",groups = listOf(ActionGroup(actions =
            listOf(RotationAction.Swipe(path = listOf(p,p),durationMs = 100)))))
        val base = sampleRotation()
        assertFalse(runner.start(base.copy(steps = base.steps + bad),landscapeViewport,matchingCalibration))
        assertTrue(fake.dispatched.isEmpty())
    }

    @Test fun skipAcrossLoopBoundaryWhilePaused() = runTest {
        val fake = FakeGestureDispatcher().apply {
            behavior = { cmd, index ->
                if (index == 1) kotlinx.coroutines.awaitCancellation()
                GestureResult.Completed(cmd,50)
            }
        }
        val runner = DefaultExecutionCoordinator(fake, StandardTestDispatcher(testScheduler))
        val r = sampleRotation(1,0).copy(loop = LoopSettings(count = 2, intervalMs = 200))
        runner.start(r,landscapeViewport,matchingCalibration)
        runCurrent()
        assertTrue(runner.pause())
        assertTrue(runner.skip())
        assertTrue(runner.state.value.betweenLoops)
        assertTrue(runner.resume())
        advanceUntilIdle()
        assertEquals(200L,currentTime)
        assertEquals(1,runner.state.value.skippedSteps)
        assertEquals(1,runner.state.value.completedSteps)
        assertEquals("2/2", runner.state.value.loopText)
    }
}
