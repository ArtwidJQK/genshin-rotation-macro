package com.artwidj.genshinmacro

import com.artwidj.genshinmacro.data.LocalRotationRepository
import com.artwidj.genshinmacro.domain.model.ActionType
import com.artwidj.genshinmacro.domain.model.NormalizedPoint
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.RotationStep
import com.artwidj.genshinmacro.domain.model.ScreenOrientation
import com.artwidj.genshinmacro.domain.storage.DecodeResult
import com.artwidj.genshinmacro.domain.storage.RotationJsonCodec
import com.artwidj.genshinmacro.domain.storage.StorageResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class RotationStorageTest {
    private fun sampleRotation(id: String = "r1", name: String = "Combo A"): Rotation = Rotation(
        id = id,
        name = name,
        description = "Demo",
        orientation = ScreenOrientation.LANDSCAPE,
        steps = listOf(
            RotationStep.single(
                id = "s1",
                label = "Skill E",
                actionType = ActionType.TAP,
                point = NormalizedPoint(0.8f, 0.7f),
                delayAfterMs = 250L
            ),
            RotationStep.single(
                id = "s2",
                label = "Charged",
                actionType = ActionType.HOLD,
                point = NormalizedPoint(0.85f, 0.65f),
                holdDurationMs = 600L,
                delayAfterMs = 400L
            )
        )
    )

    @Test
    fun `json round trip preserves rotations and steps`() {
        val original = listOf(sampleRotation())
        val json = RotationJsonCodec.encodeRotations(original)
        val decoded = RotationJsonCodec.decodeRotations(json)
        assertTrue(decoded is DecodeResult.Success)
        val list = (decoded as DecodeResult.Success).value
        assertEquals(1, list.size)
        assertEquals("Combo A", list[0].name)
        assertEquals(2, list[0].steps.size)
        assertEquals(ActionType.HOLD, list[0].steps[1].asSimple()!!.actionType)
        assertEquals(600L, list[0].steps[1].asSimple()!!.holdDurationMs)
    }

    @Test
    fun `rejects invalid json schema and out of bounds coordinates`() {
        assertTrue(RotationJsonCodec.decodeRotations("not json") is DecodeResult.Failure)
        assertTrue(RotationJsonCodec.decodeRotations("{\"rotations\":[]}") is DecodeResult.Failure)
        assertTrue(
            RotationJsonCodec.decodeRotations("{\"schemaVersion\":99,\"rotations\":[]}")
                is DecodeResult.Failure
        )
        val badCoords = """
            {
              "schemaVersion": 1,
              "rotations": [{
                "id": "x1",
                "name": "Bad",
                "orientation": "LANDSCAPE",
                "steps": [{
                  "id": "s1",
                  "label": "Tap",
                  "actionType": "TAP",
                  "x": 1.25,
                  "y": 0.5,
                  "delayAfterMs": 100
                }]
              }]
            }
        """.trimIndent()
        assertTrue(RotationJsonCodec.decodeRotations(badCoords) is DecodeResult.Failure)
    }

    @Test
    fun `local repository persists CRUD and rejects corrupt import safely`() {
        val dir = Files.createTempDirectory("grm_repo_test").toFile()
        try {
            val repo = LocalRotationRepository(dir)
            assertTrue(repo.save(sampleRotation("r1", "First")) is StorageResult.Success)
            assertEquals(1, repo.rotations.value.size)

            val dup = repo.duplicate("r1")
            assertTrue(dup is StorageResult.Success)
            val dupVal = (dup as StorageResult.Success).value
            assertNotEquals("r1", dupVal.id)
            assertNotEquals(repo.rotations.value.last().steps.first().id, dupVal.steps.first().id)

            // Failed import must not corrupt existing data
            val badImport = repo.importJson("{broken")
            assertTrue(badImport is StorageResult.Error)
            assertEquals(2, repo.rotations.value.size)

            // Reload from disk verifies persistence
            val reloaded = LocalRotationRepository(dir)
            assertEquals(2, reloaded.rotations.value.size)

            assertTrue(reloaded.delete("r1") is StorageResult.Success)
            assertEquals(1, reloaded.rotations.value.size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `corrupted disk file is backed up with warning instead of crashing`() {
        val dir = Files.createTempDirectory("grm_corrupt_test").toFile()
        try {
            File(dir, LocalRotationRepository.FILE_NAME).writeText("{{{corrupted")
            val repo = LocalRotationRepository(dir)
            assertTrue(repo.rotations.value.isEmpty())
            assertNotNull(repo.lastWarning.value)
            val backups = dir.listFiles { _, name -> name.startsWith("rotations.corrupt.") }
            assertEquals(1, backups?.size ?: 0)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `import remaps duplicate ids without overwriting existing rotation`() {
        val dir = Files.createTempDirectory("grm_import_test").toFile()
        try {
            val repo = LocalRotationRepository(dir)
            repo.save(sampleRotation("r1", "Original"))
            val exported = repo.exportAll()
            val importResult = repo.importJson(exported)
            assertTrue(importResult is StorageResult.Success)
            assertEquals(2, repo.rotations.value.size)
            assertEquals(2, repo.rotations.value.map { it.id }.toSet().size)
        } finally {
            dir.deleteRecursively()
        }
    }
}
