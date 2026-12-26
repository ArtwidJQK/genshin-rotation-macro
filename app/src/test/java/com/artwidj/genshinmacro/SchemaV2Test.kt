package com.artwidj.genshinmacro

import com.artwidj.genshinmacro.data.LocalRotationRepository
import com.artwidj.genshinmacro.domain.model.ActionGroup
import com.artwidj.genshinmacro.domain.model.ActionType
import com.artwidj.genshinmacro.domain.model.ExecutionMode
import com.artwidj.genshinmacro.domain.model.LoopMode
import com.artwidj.genshinmacro.domain.model.LoopSettings
import com.artwidj.genshinmacro.domain.model.NormalizedPoint
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.RotationAction
import com.artwidj.genshinmacro.domain.model.RotationStep
import com.artwidj.genshinmacro.domain.storage.DecodeResult
import com.artwidj.genshinmacro.domain.storage.RotationJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SchemaV2Test {
    private val p = NormalizedPoint(0.25f, 0.75f)
    private val q = NormalizedPoint(0.5f, 0.5f)

    private val v1 = """
        {"schemaVersion":1,"rotations":[{"id":"r1","name":"Old","description":"d",
        "orientation":"PORTRAIT","updatedAtEpochMs":123,"steps":[
        {"id":"s1","label":"E","actionType":"TAP","x":0.25,"y":0.75,"holdDurationMs":80,"delayAfterMs":250},
        {"id":"s2","label":"Q","actionType":"HOLD","x":0.5,"y":0.5,"holdDurationMs":600,"delayAfterMs":0}]}]}
    """.trimIndent()

    private fun complex() = Rotation(
        id = "r2",
        name = "All types",
        loop = LoopSettings(LoopMode.INFINITE, 1, 1500L),
        updatedAtEpochMs = 5L,
        steps = listOf(
            RotationStep(
                id = "s",
                label = "Mixed",
                groups = listOf(
                    ActionGroup(
                        id = "g1",
                        mode = ExecutionMode.PARALLEL,
                        actions = listOf(
                            RotationAction.Joystick("a1", p, q, 900L),
                            RotationAction.Tap("a2", q)
                        )
                    ),
                    ActionGroup(
                        id = "g2",
                        actions = listOf(
                            RotationAction.Delay("a3", 100L),
                            RotationAction.Swipe("a4", listOf(p, q), 200L, 10L),
                            RotationAction.Drag("a5", listOf(q, p), 300L),
                            RotationAction.Hold("a6", p, 400L, 20L)
                        )
                    )
                )
            )
        )
    )

    private fun decode(json: String) = RotationJsonCodec.decodeRotations(json)
    private fun ok(json: String) = (decode(json) as DecodeResult.Success).value

    @Test
    fun `v1 migrates without losing fields and with deterministic ids`() {
        val result = decode(v1) as DecodeResult.Success
        assertEquals(1, result.migratedFromVersion)
        val rotation = result.value.single()
        assertEquals("r1", rotation.id)
        assertEquals("d", rotation.description)
        assertEquals("PORTRAIT", rotation.orientation.name)
        assertEquals(123L, rotation.updatedAtEpochMs)
        assertEquals(LoopSettings(), rotation.loop)
        assertEquals(listOf("s1", "s2"), rotation.steps.map { it.id })
        val tap = rotation.steps[0].asSimple()!!
        assertEquals(ActionType.TAP, tap.actionType)
        assertEquals(p, tap.point)
        assertEquals(250L, tap.delayAfterMs)
        assertEquals(80L, tap.holdDurationMs)
        assertEquals(result.value, ok(RotationJsonCodec.encodeRotations(result.value)))
        assertEquals(600L, rotation.steps[1].asSimple()!!.holdDurationMs)
        assertEquals(result.value, ok(v1))
        assertTrue(rotation.validateForExecution().isEmpty())
    }

    @Test
    fun `v2 round trip keeps every action type, group, loop and id`() {
        val original = listOf(complex())
        val result = decode(RotationJsonCodec.encodeRotations(original)) as DecodeResult.Success
        assertNull(result.migratedFromVersion)
        assertEquals(original, result.value)
    }

    @Test
    fun `complex steps and loops are saveable but not executable yet`() {
        val rotation = complex()
        assertTrue(rotation.validateForSave().isEmpty())
        assertEquals(2, rotation.validateForExecution().size)
    }

    @Test
    fun `invalid groups, ids, bounds and loops are rejected`() {
        val base = complex()
        fun withGroup(group: ActionGroup) = base.copy(steps = listOf(base.steps[0].copy(groups = listOf(group))))
        fun parallel(vararg a: RotationAction) = ActionGroup("g", ExecutionMode.PARALLEL, a.toList())
        val invalid = listOf(
            withGroup(ActionGroup("g", actions = emptyList())),
            withGroup(parallel(RotationAction.Delay("d", 10L))),
            withGroup(parallel(RotationAction.Tap("t", p, 5L))),
            withGroup(parallel(*Array(11) { RotationAction.Tap("t$it", p) })),
            withGroup(ActionGroup("g", actions = listOf(RotationAction.Tap("t", p), RotationAction.Tap("t", q)))),
            withGroup(ActionGroup("g", actions = listOf(RotationAction.Tap("t", NormalizedPoint(1.1f, 0f))))),
            withGroup(ActionGroup("g", actions = listOf(RotationAction.Swipe("w", listOf(p), 100L)))),
            base.copy(steps = listOf(base.steps[0].copy(groups = emptyList()))),
            base.copy(loop = LoopSettings(count = 0)),
            base.copy(loop = LoopSettings(intervalMs = -1L))
        )
        invalid.forEachIndexed { i, r -> assertTrue("case $i", r.validateForSave().isNotEmpty()) }
    }

    @Test
    fun `malformed v2 is rejected instead of silently defaulted`() {
        val good = RotationJsonCodec.encodeRotations(listOf(complex()))
        listOf(
            good.replace("\"JOYSTICK\"", "\"FLY\""),
            good.replace("\"PARALLEL\"", "\"RANDOM\""),
            good.replace("\"loop\"", "\"lop\""),
            good.replace("\"delayAfterMs\": 20", "\"delayAfterMs\": \"abc\""),
            good.replace("\"durationMs\": 400", "\"durationMs\": 400.5"),
            good.replace("\"schemaVersion\": 2", "\"schemaVersion\": 3"),
            good.replace("\"schemaVersion\": 2", "\"schemaVersion\": 2.5"),
            good.replace("\"schemaVersion\": 2", "\"schemaVersion\": \"2\"")
        ).forEachIndexed { i, json ->
            assertTrue("case $i changed", json != good)
            assertTrue("case $i", decode(json) is DecodeResult.Failure)
        }
    }

    @Test
    fun `importing a colliding rotation regenerates all ids`() {
        val original = complex()
        val imported = (RotationJsonCodec.decodeForImport(
            RotationJsonCodec.encodeSingle(original), setOf("r2")
        ) as DecodeResult.Success).value.single()
        fun ids(r: Rotation) = listOf(r.id) + r.steps.flatMap { s ->
            listOf(s.id) + s.groups.flatMap { g -> listOf(g.id) + g.actions.map { it.id } }
        }
        assertTrue(ids(imported).intersect(ids(original).toSet()).isEmpty())
    }

    @Test
    fun `editing a simple step keeps ids`() {
        val step = RotationStep.single("s9", "A", ActionType.TAP, p)
        val edited = step.withSimple("B", step.asSimple()!!.copy(actionType = ActionType.HOLD, holdDurationMs = 500L))
        assertEquals("s9", edited.id)
        assertEquals(step.groups[0].id, edited.groups[0].id)
        assertEquals(step.groups[0].actions[0].id, edited.groups[0].actions[0].id)
    }

    @Test
    fun `repository backs up v1 file before upgrading it`() {
        val dir = Files.createTempDirectory("grm_migrate").toFile()
        try {
            val file = File(dir, LocalRotationRepository.FILE_NAME)
            file.writeText(v1)
            val repo = LocalRotationRepository(dir)
            assertEquals(2, repo.rotations.value.single().steps.size)
            val backup = dir.listFiles()!!.single { it.name.startsWith("rotations.v1.backup.") }
            assertEquals(v1, backup.readText())
            assertTrue(file.readText().contains("\"schemaVersion\": 2"))
            assertEquals(repo.rotations.value, LocalRotationRepository(dir).rotations.value)
        } finally {
            dir.deleteRecursively()
        }
    }
    @Test fun rejectCoercionAndTrailingData() {
        listOf(v1 + "{}", v1.replace("0.25", "1.000000001"), v1.replace("250", "2.5"),
            v1.replace("\"s1\"", "42"), v1.replace("0.75", "\"0.75\"")).forEach {
            assertTrue(decode(it) is DecodeResult.Failure)
        }
    }

    @Test fun interruptedWriteDoesNotReplaceCommittedFile() {
        val dir = Files.createTempDirectory("interrupted").toFile()
        try {
            File(dir, "rotations.json").writeText(v1)
            File(dir, "rotations.json.tmp").writeText("{")
            assertEquals(ok(v1), LocalRotationRepository(dir).rotations.value)
        } finally {
            dir.deleteRecursively()
        }
    }
}
