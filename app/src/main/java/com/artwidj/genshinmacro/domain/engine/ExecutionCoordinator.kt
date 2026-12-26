package com.artwidj.genshinmacro.domain.engine

import com.artwidj.genshinmacro.domain.model.ActionType
import com.artwidj.genshinmacro.domain.model.CalibrationProfile
import com.artwidj.genshinmacro.domain.model.CalibrationValidator
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.RotationStep
import com.artwidj.genshinmacro.domain.model.ViewportInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Pure Kotlin contract for the hybrid execution engine.
 */
interface ExecutionCoordinator {
    val state: StateFlow<ExecutionSnapshot>

    /**
     * Starts a rotation from step 0. Returns false if another run is already active.
     */
    suspend fun start(
        rotation: Rotation,
        viewport: ViewportInfo,
        calibrationProfile: CalibrationProfile?,
        requireCalibrationMatch: Boolean = true
    ): Boolean

    /**
     * Pauses execution.
     * - During an in-flight gesture: cancels waiting for that gesture; Resume retries the same step.
     * - During post-step delay: cancels remaining delay; Resume advances cleanly to the next step.
     */
    suspend fun pause(): Boolean

    /**
     * Resumes from PAUSED state without creating duplicate execution loops.
     */
    suspend fun resume(): Boolean

    /**
     * Skips exactly one step. Never double-skips when called rapidly.
     */
    suspend fun skip(): Boolean

    /**
     * Stops execution immediately, cancelling pending delays and gestures.
     */
    suspend fun stop(reason: String = "Đã dừng theo yêu cầu người dùng."): Boolean

    /**
     * Handles unexpected AccessibilityService disconnection.
     * Forces active execution to ERROR without auto-resume.
     */
    suspend fun onServiceDisconnected(message: String = "Dịch vụ Trợ năng đã ngắt kết nối.")

    /**
     * Returns STOPPED / COMPLETED / ERROR back to IDLE when no run is active.
     */
    suspend fun resetToIdle(): Boolean
}

/**
 * Single-loop, coroutine-safe implementation of the hybrid execution state machine.
 *
 * State transitions:
 * IDLE / STOPPED / COMPLETED / ERROR -> PREPARING -> RUNNING | ERROR
 * RUNNING -> PAUSED -> RUNNING
 * RUNNING / PAUSED -> SKIP (single step) -> RUNNING | PAUSED | COMPLETED
 * PREPARING / RUNNING / PAUSED -> STOPPING -> STOPPED
 * RUNNING -> COMPLETED
 * PREPARING / RUNNING -> ERROR (on service disconnect or dispatch failure)
 */
class DefaultExecutionCoordinator(
    private val gestureDispatcher: GestureDispatcher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val delayFn: suspend (Long) -> Unit = { delay(it) }
) : ExecutionCoordinator {

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val lock = Mutex()

    private val _state = MutableStateFlow(ExecutionSnapshot())
    override val state: StateFlow<ExecutionSnapshot> = _state.asStateFlow()

    private var activeJob: Job? = null
    private var activeRunId: Long = 0L
    private var activeRotation: Rotation? = null
    private var activeViewport: ViewportInfo? = null
    private var nextStepIndex: Int = 0
    private var completedSteps: Int = 0
    private var skippedSteps: Int = 0
    private var skipConsumedForGeneration: Long = -1L
    private var stepGeneration: Long = 0L
    private var pauseRequested: Boolean = false
    private var stopRequested: Boolean = false
    private var pendingSkip: Boolean = false
    private var inFlightKind: StepSubPhase = StepSubPhase.NONE

    override suspend fun start(
        rotation: Rotation,
        viewport: ViewportInfo,
        calibrationProfile: CalibrationProfile?,
        requireCalibrationMatch: Boolean
    ): Boolean = lock.withLock {
        if (!_state.value.phase.canStart) {
            return@withLock false
        }

        val runId = ++activeRunId
        pauseRequested = false
        stopRequested = false
        pendingSkip = false
        nextStepIndex = 0
        completedSteps = 0
        skippedSteps = 0
        stepGeneration = 0L
        skipConsumedForGeneration = -1L
        inFlightKind = StepSubPhase.NONE

        _state.value = ExecutionSnapshot(
            phase = ExecutionPhase.PREPARING,
            rotationId = rotation.id,
            rotationName = rotation.name,
            currentStepIndex = 0,
            totalSteps = rotation.steps.size,
            statusMessage = "Đang kiểm tra chuỗi thao tác..."
        )

        val validationErrors = rotation.validateForExecution()
        if (validationErrors.isNotEmpty()) {
            failLocked(
                code = ExecutionErrorCode.INVALID_ROTATION,
                message = validationErrors.first(),
                stepIndex = null
            )
            return@withLock false
        }

        if (requireCalibrationMatch) {
            val calibrationCheck = CalibrationValidator.validate(
                profile = calibrationProfile,
                expectedOrientation = rotation.orientation,
                currentViewport = viewport
            )
            if (!calibrationCheck.isValid) {
                failLocked(
                    code = ExecutionErrorCode.CALIBRATION_MISMATCH,
                    message = calibrationCheck.message,
                    stepIndex = null
                )
                return@withLock false
            }
        } else if (!viewport.isValid()) {
            failLocked(
                code = ExecutionErrorCode.OUT_OF_BOUNDS_COORDINATE,
                message = "Kích thước màn hình không hợp lệ.",
                stepIndex = null
            )
            return@withLock false
        }

        if (!gestureDispatcher.connectionState.value.connected) {
            failLocked(
                code = ExecutionErrorCode.SERVICE_DISCONNECTED,
                message = "Dịch vụ Trợ năng chưa được bật hoặc chưa kết nối.",
                stepIndex = null
            )
            return@withLock false
        }

        activeRotation = rotation
        activeViewport = viewport
        activeJob = launchExecutionLoop(runId, rotation, viewport)
        true
    }

    override suspend fun pause(): Boolean = lock.withLock {
        val current = _state.value
        if (!current.phase.canPause || stopRequested) return@withLock false

        pauseRequested = true
        // Invalidate the current run ID so the cancelled loop cannot mutate state late.
        activeRunId += 1
        // If pausing during post-step delay, resume should advance to the next step.
        val advancePastCompletedStep = inFlightKind == StepSubPhase.WAITING_DELAY
        if (advancePastCompletedStep) {
            nextStepIndex = (nextStepIndex + 1).coerceAtMost(current.totalSteps)
        }

        val jobToCancel = activeJob
        activeJob = null
        gestureDispatcher.cancelActive()
        jobToCancel?.cancel()

        val rotation = activeRotation
        val pausedIndex = nextStepIndex.coerceAtMost((current.totalSteps - 1).coerceAtLeast(0))
        val pausedLabel = rotation?.steps?.getOrNull(pausedIndex)?.label

        if (rotation != null && nextStepIndex >= rotation.steps.size) {
            // Delay of the final step was interrupted by pause; complete cleanly.
            completeLocked(rotation)
            return@withLock true
        }

        _state.value = current.copy(
            phase = ExecutionPhase.PAUSED,
            currentStepIndex = pausedIndex,
            currentStepLabel = pausedLabel,
            subPhase = StepSubPhase.NONE,
            completedSteps = completedSteps,
            skippedSteps = skippedSteps,
            statusMessage = if (advancePastCompletedStep) {
                "Đã tạm dừng. Tiếp tục từ bước #${pausedIndex + 1}."
            } else {
                "Đã tạm dừng. Tiếp tục sẽ thử lại bước #${pausedIndex + 1}."
            }
        )
        true
    }

    override suspend fun resume(): Boolean = lock.withLock {
        val current = _state.value
        if (!current.phase.canResume) return@withLock false

        val rotation = activeRotation ?: return@withLock false
        val viewport = activeViewport ?: return@withLock false

        if (!gestureDispatcher.connectionState.value.connected) {
            failLocked(
                code = ExecutionErrorCode.SERVICE_DISCONNECTED,
                message = "Không thể tiếp tục: Dịch vụ Trợ năng đã ngắt kết nối.",
                stepIndex = nextStepIndex
            )
            return@withLock false
        }

        if (nextStepIndex >= rotation.steps.size) {
            completeLocked(rotation)
            return@withLock true
        }

        pauseRequested = false
        stopRequested = false
        pendingSkip = false
        val runId = ++activeRunId
        activeJob = launchExecutionLoop(runId, rotation, viewport)
        true
    }

    override suspend fun skip(): Boolean = lock.withLock {
        val current = _state.value
        if (!current.phase.canSkip || stopRequested) return@withLock false

        val rotation = activeRotation ?: return@withLock false
        val viewport = activeViewport ?: return@withLock false

        if (current.phase == ExecutionPhase.PAUSED) {
            // Advance strictly one step while remaining paused (or complete if last step).
            skippedSteps += 1
            nextStepIndex += 1
            if (nextStepIndex >= rotation.steps.size) {
                completeLocked(rotation)
            } else {
                _state.value = current.copy(
                    currentStepIndex = nextStepIndex,
                    currentStepLabel = rotation.steps[nextStepIndex].label,
                    skippedSteps = skippedSteps,
                    statusMessage = "Đã bỏ qua 1 bước. Đang tạm dừng ở bước #${nextStepIndex + 1}."
                )
            }
            return@withLock true
        }

        // RUNNING: guard against double-skip on the same step generation.
        if (pendingSkip || skipConsumedForGeneration == stepGeneration) {
            return@withLock false
        }
        pendingSkip = true
        skipConsumedForGeneration = stepGeneration
        skippedSteps += 1
        activeRunId += 1

        val jobToCancel = activeJob
        activeJob = null
        gestureDispatcher.cancelActive()
        jobToCancel?.cancel()

        nextStepIndex += 1
        pendingSkip = false

        if (nextStepIndex >= rotation.steps.size) {
            completeLocked(rotation)
            return@withLock true
        }

        _state.value = current.copy(
            currentStepIndex = nextStepIndex,
            currentStepLabel = rotation.steps[nextStepIndex].label,
            subPhase = StepSubPhase.NONE,
            skippedSteps = skippedSteps,
            statusMessage = "Đang bỏ qua sang bước #${nextStepIndex + 1}."
        )

        val runId = activeRunId
        activeJob = launchExecutionLoop(runId, rotation, viewport)
        true
    }

    override suspend fun stop(reason: String): Boolean {
        val jobToJoin: Job?
        val runIdSnapshot: Long
        lock.withLock {
            val current = _state.value
            if (!current.phase.canStop) return false

            stopRequested = true
            pauseRequested = false
            pendingSkip = false
            runIdSnapshot = ++activeRunId
            jobToJoin = activeJob
            activeJob = null

            _state.value = current.copy(
                phase = ExecutionPhase.STOPPING,
                subPhase = StepSubPhase.NONE,
                statusMessage = "Đang dừng..."
            )
            gestureDispatcher.cancelActive()
            jobToJoin?.cancel()
        }

        if (jobToJoin != null) {
            try {
                jobToJoin.join()
            } catch (_: Exception) {
                // Already cancelled/completed.
            }
        }

        lock.withLock {
            if (activeRunId == runIdSnapshot) {
                activeRotation = null
                activeViewport = null
                inFlightKind = StepSubPhase.NONE
                stopRequested = false
                _state.value = _state.value.copy(
                    phase = ExecutionPhase.STOPPED,
                    subPhase = StepSubPhase.NONE,
                    completedSteps = completedSteps,
                    skippedSteps = skippedSteps,
                    error = null,
                    statusMessage = reason
                )
            }
        }
        return true
    }

    override suspend fun onServiceDisconnected(message: String) {
        lock.withLock {
            if (!_state.value.phase.isActive && _state.value.phase != ExecutionPhase.PREPARING) {
                return@withLock
            }
            val failedIndex = nextStepIndex
            stopRequested = true
            activeRunId += 1
            val jobToCancel = activeJob
            activeJob = null
            gestureDispatcher.cancelActive()
            jobToCancel?.cancel()
            failLocked(
                code = ExecutionErrorCode.SERVICE_DISCONNECTED,
                message = message,
                stepIndex = failedIndex
            )
        }
    }

    override suspend fun resetToIdle(): Boolean = lock.withLock {
        if (_state.value.phase.isActive) return@withLock false
        activeRotation = null
        activeViewport = null
        nextStepIndex = 0
        completedSteps = 0
        skippedSteps = 0
        _state.value = ExecutionSnapshot()
        true
    }

    private fun launchExecutionLoop(
        runId: Long,
        rotation: Rotation,
        viewport: ViewportInfo
    ): Job = scope.launch {
        try {
            while (true) {
                val step: RotationStep
                val stepIndex: Int
                lock.withLock {
                    if (activeRunId != runId || stopRequested || pauseRequested) return@launch
                    stepIndex = nextStepIndex
                    if (stepIndex >= rotation.steps.size) {
                        completeLocked(rotation)
                        return@launch
                    }
                    step = rotation.steps[stepIndex]
                    stepGeneration += 1
                    inFlightKind = StepSubPhase.DISPATCHING_GESTURE
                    _state.value = ExecutionSnapshot(
                        phase = ExecutionPhase.RUNNING,
                        rotationId = rotation.id,
                        rotationName = rotation.name,
                        currentStepIndex = stepIndex,
                        totalSteps = rotation.steps.size,
                        currentStepLabel = step.label,
                        subPhase = StepSubPhase.DISPATCHING_GESTURE,
                        completedSteps = completedSteps,
                        skippedSteps = skippedSteps,
                        statusMessage = "Đang chạy bước #${stepIndex + 1}: ${step.label}"
                    )
                }

                // validateForExecution() guarantees every step is simple at start.
                val simple = requireNotNull(step.asSimple())
                val screenPoint = viewport.denormalize(simple.point)
                if (screenPoint == null) {
                    lock.withLock {
                        if (activeRunId == runId) {
                            failLocked(
                                code = ExecutionErrorCode.OUT_OF_BOUNDS_COORDINATE,
                                message = "Tọa độ bước #${stepIndex + 1} nằm ngoài vùng màn hình.",
                                stepIndex = stepIndex
                            )
                        }
                    }
                    return@launch
                }

                val command = when (simple.actionType) {
                    ActionType.TAP -> GestureCommand.Tap(point = screenPoint)
                    ActionType.HOLD -> GestureCommand.Hold(
                        point = screenPoint,
                        durationMs = simple.holdDurationMs
                    )
                }

                val result = gestureDispatcher.dispatch(command)

                // Check cancellation / superseded run before interpreting result.
                val abortAfterDispatch = lock.withLock {
                    if (activeRunId != runId || stopRequested || pauseRequested) {
                        true
                    } else {
                        when (result) {
                            is GestureResult.Completed -> {
                                completedSteps += 1
                                inFlightKind = StepSubPhase.WAITING_DELAY
                                _state.value = _state.value.copy(
                                    subPhase = StepSubPhase.WAITING_DELAY,
                                    completedSteps = completedSteps,
                                    statusMessage = if (simple.delayAfterMs > 0L) {
                                        "Chờ ${simple.delayAfterMs} ms sau bước #${stepIndex + 1}."
                                    } else {
                                        "Hoàn tất bước #${stepIndex + 1}."
                                    }
                                )
                                false
                            }
                            is GestureResult.Failed -> {
                                val errorCode = if (result.reason == GestureFailureReason.SERVICE_DISCONNECTED) {
                                    ExecutionErrorCode.SERVICE_DISCONNECTED
                                } else {
                                    ExecutionErrorCode.DISPATCH_FAILED
                                }
                                failLocked(
                                    code = errorCode,
                                    message = result.message,
                                    stepIndex = stepIndex
                                )
                                true
                            }
                        }
                    }
                }
                if (abortAfterDispatch) return@launch

                if (simple.delayAfterMs > 0L) {
                    delayFn(simple.delayAfterMs)
                }

                lock.withLock {
                    if (activeRunId != runId || stopRequested || pauseRequested) return@launch
                    inFlightKind = StepSubPhase.NONE
                    nextStepIndex = stepIndex + 1
                }
            }
        } catch (ce: CancellationException) {
            withContext(NonCancellable) {
                gestureDispatcher.cancelActive()
            }
            throw ce
        } catch (ex: Exception) {
            lock.withLock {
                if (activeRunId == runId && !stopRequested && !pauseRequested) {
                    failLocked(
                        code = ExecutionErrorCode.UNEXPECTED_ERROR,
                        message = ex.message ?: "Lỗi không xác định trong bộ thực thi.",
                        stepIndex = nextStepIndex
                    )
                }
            }
        }
    }

    private fun completeLocked(rotation: Rotation) {
        activeJob = null
        activeRotation = null
        activeViewport = null
        inFlightKind = StepSubPhase.NONE
        pauseRequested = false
        stopRequested = false
        _state.value = ExecutionSnapshot(
            phase = ExecutionPhase.COMPLETED,
            rotationId = rotation.id,
            rotationName = rotation.name,
            currentStepIndex = (rotation.steps.size - 1).coerceAtLeast(0),
            totalSteps = rotation.steps.size,
            currentStepLabel = null,
            subPhase = StepSubPhase.NONE,
            completedSteps = completedSteps,
            skippedSteps = skippedSteps,
            statusMessage = "Đã hoàn tất chuỗi thao tác ($completedSteps bước thực hiện, $skippedSteps bỏ qua)."
        )
    }

    private fun failLocked(code: ExecutionErrorCode, message: String, stepIndex: Int?) {
        activeJob = null
        activeRotation = null
        activeViewport = null
        inFlightKind = StepSubPhase.NONE
        pauseRequested = false
        stopRequested = false
        _state.value = _state.value.copy(
            phase = ExecutionPhase.ERROR,
            subPhase = StepSubPhase.NONE,
            error = ExecutionError(code = code, message = message, stepIndex = stepIndex),
            statusMessage = message
        )
    }
}
