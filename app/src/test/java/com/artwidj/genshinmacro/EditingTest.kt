package com.artwidj.genshinmacro

import com.artwidj.genshinmacro.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class EditingTest {
    @Test
    fun branchAfterUndoAndBoundHistory() {
        val h = History(0)
        repeat(100) { h.push(it + 1) }
        repeat(70) { h.undo() }
        assertEquals(36, h.current)
        h.redo()
        assertEquals(37, h.current)
        h.push(200)
        assertFalse(h.canRedo)
    }

    @Test
    fun moveAndDuplicateAtScale() {
        val steps = List(100) { RotationStep(label = "Item $it", groups = listOf(newGroup())) }
        val rotation =
            Rotation(
                name = "Test",
                steps = steps.move(99, 0) + steps.last().withFreshIds(),
                loop = LoopSettings(count = 2, intervalMs = 40),
            )
        assertEquals(steps.last(), rotation.steps.first())
        assertTrue(rotation.validateForSave().isEmpty())
        assertEquals("≈ 10140 ms", rotation.estimate)
    }

    @Test
    fun convertWithoutChangingIdentity() {
        val tap = newGroup().actions.single()
        Kind.entries.forEach {
            val next = tap.edit(it)
            assertEquals(it, next.kind)
            assertEquals(tap.id, next.id)
            assertTrue(next.validate().isEmpty())
        }
    }

    @Test
    fun draftRecoveryGuardsNewerCommits() {
        val base = Rotation(name = "Committed", updatedAtEpochMs = 1)
        val edit = base.copy(name = "Draft")
        val newer = base.copy(updatedAtEpochMs = 2)
        assertTrue(edit.canRestoreOver(base, listOf(base)))
        assertFalse(edit.canRestoreOver(newer, listOf(newer)))
        assertFalse(edit.canRestoreOver(base, emptyList()))
        assertFalse(edit.canRestoreOver(null, listOf(base)))
        assertTrue(edit.canRestoreOver(null, emptyList()))
    }
}
