package com.artwidj.genshinmacro

import com.artwidj.genshinmacro.domain.engine.*
import com.artwidj.genshinmacro.domain.model.*
import com.artwidj.genshinmacro.domain.storage.*
import org.junit.Assert.*
import org.junit.Test

class NamedStepTest {
    private val p = NormalizedPoint(.3f, .4f)
    private val q = NormalizedPoint(.7f, .8f)
    private val viewport = ViewportInfo(240, 120, ScreenOrientation.LANDSCAPE)

    @Test fun namedStepsAppendActionsInOrderAndOpenGroupsOnlyOnPlacement() {
        val e = RotationAction.Tap(point = p)
        val qTap = RotationAction.Tap(point = q)
        val attacks = RotationAction.Tap(point = q, delayAfterMs = 100, repeatCount = 2)
        val start = Rotation(name = "Team").appendToStep(e, null, null, "Mavuika", ExecutionMode.SEQUENTIAL)
        val bennett = start.appendToStep(qTap, null, null, "Bennett", ExecutionMode.SEQUENTIAL)
        val xilonen = bennett.appendToStep(e.withId("x-e"), null, null, "Xilonen", ExecutionMode.SEQUENTIAL)
        val x = xilonen.steps.last()
        val next = xilonen.appendToStep(attacks, x.id, x.groups.single().id, "ignored", ExecutionMode.SEQUENTIAL)
        val hold = RotationAction.Hold(point = p, durationMs = 500)
        val mixed = next.appendToStep(hold, x.id, null, "ignored", ExecutionMode.PARALLEL)
        val g = mixed.steps.last().groups.last()
        val final = mixed.appendToStep(qTap.withId("x-tap"), x.id, g.id, "ignored", ExecutionMode.PARALLEL)
        assertEquals(listOf("Mavuika", "Bennett", "Xilonen"), final.steps.map { it.label })
        assertEquals(2, final.steps.last().groups.size)
        assertEquals(2, final.steps.last().groups.first().actions.size)
        assertTrue(final.validateForExecution().isEmpty())
        val ops = final.steps.last().compile(viewport)
        assertEquals(3, ops.count { it.gesture is GestureCommand.Tap })
        assertEquals(listOf(100L, 100L), ops.filter { it.waitMs > 0 }.map { it.waitMs })
        val batch = ops.last().gesture as GestureCommand.Batch
        assertEquals(listOf(500L, 50L), batch.strokes.map { it.durationMs })
        assertEquals(850L, final.steps.last().ms)
    }

    @Test fun repeatSurvivesEditDuplicateAndJson() {
        val action = RotationAction.Tap(point = p, repeatCount = 3, delayAfterMs = 200)
        val r = Rotation(name = "Repeat").appendToStep(action, null, null, "X", ExecutionMode.SEQUENTIAL)
        val decoded = RotationJsonCodec.decodeRotations(RotationJsonCodec.encodeSingle(r)) as DecodeResult.Success
        assertEquals(r, decoded.value.single())
        assertEquals(3, action.edit(Kind.HOLD).repeatCount)
        assertEquals(3, action.edit(path = listOf(q)).repeatCount)
        assertEquals(3, r.withFreshIds().steps.single().groups.single().actions.single().repeatCount)
        assertNull(r.steps.single().asSimple())
        assertTrue(action.withRepeat(0).validate().isNotEmpty())
        assertTrue(action.withRepeat(21).validate().isNotEmpty())
        assertTrue(ActionGroup(mode = ExecutionMode.PARALLEL, actions = listOf(action)).validate().isNotEmpty())
        assertTrue(RotationJsonCodec.decodeRotations(RotationJsonCodec.encodeSingle(r).replace("\"repeatCount\": 3", "\"repeatCount\": 3.5")) is DecodeResult.Failure)
    }

    @Test fun v2MissingRepeatMigratesWithoutLosingFreePointsOrIds() {
        val r = Rotation(name = "Old", free = listOf(RotationAction.Tap(point = q)))
            .appendToStep(RotationAction.Tap(point = p), null, null, "Old", ExecutionMode.SEQUENTIAL)
        val json = RotationJsonCodec.encodeSingle(r)
            .replace("\"schemaVersion\": 3", "\"schemaVersion\": 2")
            .replace(Regex("\\s*\"repeatCount\": 1,?"), "")
            .replace(Regex("\\s*\"startOffsetMs\": 0,?"), "")
        val result = RotationJsonCodec.decodeRotations(json) as DecodeResult.Success
        assertEquals(2, result.migratedFromVersion)
        assertEquals(r, result.value.single())
    }

    @Test fun samplePreservesSeventeenActionsAndCanBeImportedAsCopy() {
        val r = RotationSamples.mavuika()
        assertEquals("Mavuika", r.name)
        assertEquals(16, r.steps.size)
        val acts = r.steps.flatMap { it.groups.flatMap { g -> g.actions } }
        assertEquals(17, acts.size)
        assertTrue(r.validateForExecution().isEmpty())
        val pairs = r.steps[5].groups.single().actions
        assertEquals(pairs[0].points, pairs[1].points)
        assertEquals(listOf(350L, 500L), pairs.map { it.delayAfterMs })
        assertEquals(listOf(550L, 450L, 450L), acts.filterIsInstance<RotationAction.Hold>().map { it.durationMs })
        val imported = RotationJsonCodec.decodeForImport(RotationJsonCodec.encodeSingle(r), setOf(r.id)) as DecodeResult.Success
        assertNotEquals(r.id, imported.value.single().id)
        assertEquals(r.steps.map { it.groups.flatMap { g -> g.actions.map { a -> a.points } } },
            imported.value.single().steps.map { it.groups.flatMap { g -> g.actions.map { a -> a.points } } })
    }

    @Test fun simultaneousConversionClearsOnlyDelayAndKeepsIds() {
        val a = RotationAction.Tap(point = p, delayAfterMs = 300)
        val b = RotationAction.Hold(point = q, durationMs = 500, delayAfterMs = 200)
        val original = Rotation(name = "Pair").appendToStep(a, null, null, "Pair", ExecutionMode.SEQUENTIAL)
        val s = original.steps.single()
        val g = s.groups.single()
        val r = original.appendToStep(b, s.id, g.id, s.label, ExecutionMode.SEQUENTIAL)
        val changed = r.changeGroupMode(g.id, ExecutionMode.PARALLEL)
        assertTrue(changed.validateForExecution().isEmpty())
        val batch = changed.steps.single().compile(viewport).single().gesture as GestureCommand.Batch
        assertEquals(2, batch.strokes.size)
        assertEquals(listOf(a.id, b.id), changed.steps.single().groups.single().actions.map { it.id })
    }
    @Test fun offsetTapStartsDuringHoldAndBatchUsesLatestEnd() {
        val hold = RotationAction.Hold(point = p, durationMs = 1_200)
        val tap = RotationAction.Tap(point = q, startOffsetMs = 500)
        val late = RotationAction.Tap(point = q, startOffsetMs = 1_300)
        val g = ActionGroup(mode = ExecutionMode.PARALLEL, actions = listOf(hold, tap, late))
        val r = Rotation(name = "Overlap", steps = listOf(RotationStep(label = "Mavuika", groups = listOf(g))))
        val batch = r.steps.single().compile(viewport).single().gesture as GestureCommand.Batch
        assertEquals(listOf(0L, 500L, 1_300L), batch.strokes.map { it.startOffsetMs })
        assertEquals(1_350L, batch.durationMs)
        assertEquals(1_350L, r.steps.single().ms)
        val decoded = RotationJsonCodec.decodeRotations(RotationJsonCodec.encodeSingle(r)) as DecodeResult.Success
        assertEquals(r, decoded.value.single())
        assertEquals(500L, tap.edit(path = listOf(p)).startOffsetMs)
        assertTrue(g.copy(mode = ExecutionMode.SEQUENTIAL).validate().isNotEmpty())
        assertTrue(r.changeGroupMode(g.id, ExecutionMode.SEQUENTIAL).validateForExecution().isEmpty())
        assertTrue(tap.withStartOffset(5_001L).validate().isNotEmpty())
        val long = RotationAction.Swipe(path = listOf(p,q), durationMs = 60_000, startOffsetMs = 1)
        assertTrue(g.copy(actions = listOf(long)).validate().isNotEmpty())
    }

}
