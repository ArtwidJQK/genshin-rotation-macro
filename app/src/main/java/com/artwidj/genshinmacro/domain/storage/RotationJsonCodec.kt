package com.artwidj.genshinmacro.domain.storage

import com.artwidj.genshinmacro.domain.engine.GestureCommand
import com.artwidj.genshinmacro.domain.model.ActionGroup
import com.artwidj.genshinmacro.domain.model.ActionType
import com.artwidj.genshinmacro.domain.model.ExecutionMode
import com.artwidj.genshinmacro.domain.model.LoopMode
import com.artwidj.genshinmacro.domain.model.LoopSettings
import com.artwidj.genshinmacro.domain.model.NormalizedPoint
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.RotationAction
import com.artwidj.genshinmacro.domain.model.RotationStep
import com.artwidj.genshinmacro.domain.model.ScreenOrientation
import org.json.JSONArray
import org.json.JSONObject

sealed interface DecodeResult<out T> {
    data class Success<T>(val value: T, val migratedFromVersion: Int? = null) : DecodeResult<T>
    data class Failure(val message: String) : DecodeResult<Nothing>
}

/**
 * Versioned JSON codec for rotations (schema v3, reads v1/v2).
 *
 * Uses org.json so there are zero runtime reflection/plugin dependencies and
 * identical behavior on Android and JVM unit tests (with org.json test artifact).
 */
object RotationJsonCodec {
    const val CURRENT_SCHEMA_VERSION = 3

    fun encodeRotations(rotations: List<Rotation>): String {
        val root = JSONObject().apply {
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("rotations", JSONArray().apply {
                rotations.forEach { put(encodeRotationObject(it)) }
            })
        }
        return root.toString(2)
    }

    fun encodeSingle(rotation: Rotation): String = encodeRotations(listOf(rotation))

    fun decodeRotations(rawJson: String): DecodeResult<List<Rotation>> {
        if (rawJson.isBlank()) {
            return DecodeResult.Failure("Nội dung JSON trống.")
        }

        val root = try {
            val input = org.json.JSONTokener(rawJson)
            JSONObject(input).also { require(input.nextClean() == 0.toChar()) }
        } catch (_: StackOverflowError) {
            return DecodeResult.Failure("JSON quá sâu.")
        } catch (e: Exception) {
            return DecodeResult.Failure("JSON không hợp lệ: ${e.message ?: "lỗi cú pháp"}")
        }

        if (!root.has("schemaVersion")) {
            return DecodeResult.Failure("Thiếu trường schemaVersion bắt buộc.")
        }

        val schemaVersion = try {
            root.whole("schemaVersion")
        } catch (_: Exception) {
            return DecodeResult.Failure("Trường schemaVersion không hợp lệ.")
        }

        if (schemaVersion <= 0 || schemaVersion > CURRENT_SCHEMA_VERSION.toLong()) {
            return DecodeResult.Failure(
                "Phiên bản dữ liệu (v$schemaVersion) không được hỗ trợ (hỗ trợ đến v$CURRENT_SCHEMA_VERSION)."
            )
        }

        val array = root.optJSONArray("rotations")
            ?: return DecodeResult.Failure("Thiếu danh sách rotations trong tệp JSON.")

        val decoded = mutableListOf<Rotation>()
        val seenIds = mutableSetOf<String>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
                ?: return DecodeResult.Failure("Mục rotation #${i + 1} không phải đối tượng JSON hợp lệ.")
            val rotation = when (val itemResult = try {
                decodeRotationObject(obj, i, schemaVersion.toInt())
            } catch (e: SchemaException) {
                return DecodeResult.Failure("Rotation #${i + 1}: ${e.message}")
            }) {
                is DecodeResult.Success -> itemResult.value
                is DecodeResult.Failure -> return itemResult
            }
            if (!seenIds.add(rotation.id)) {
                return DecodeResult.Failure("Trùng mã định danh rotation: ${rotation.id}.")
            }
            val errors = rotation.validateForSave()
            if (errors.isNotEmpty()) {
                return DecodeResult.Failure("Rotation '${rotation.name}' không hợp lệ: ${errors.first()}")
            }
            decoded.add(rotation)
        }

        val migrated = if (schemaVersion < CURRENT_SCHEMA_VERSION.toLong()) schemaVersion.toInt() else null
        return DecodeResult.Success(decoded, migratedFromVersion = migrated)
    }

    /**
     * Decodes imported rotations and assigns fresh IDs when conflicts occur with existing items.
     */
    fun decodeForImport(rawJson: String, existingIds: Set<String>): DecodeResult<List<Rotation>> {
        val base = decodeRotations(rawJson)
        if (base is DecodeResult.Failure) return base
        val list = (base as DecodeResult.Success).value
        if (list.isEmpty()) {
            return DecodeResult.Failure("Tệp JSON không chứa chuỗi thao tác nào.")
        }
        val remapped = list.map { rotation ->
            val unique = if (rotation.id in existingIds) rotation.withFreshIds() else rotation
            unique.copy(updatedAtEpochMs = System.currentTimeMillis())
        }
        return DecodeResult.Success(remapped, migratedFromVersion = base.migratedFromVersion)
    }

    private fun encodeRotationObject(rotation: Rotation): JSONObject = JSONObject().apply {
        put("id", rotation.id)
        put("name", rotation.name)
        put("description", rotation.description)
        put("orientation", rotation.orientation.name)
        put("updatedAtEpochMs", rotation.updatedAtEpochMs)
        put("loop", JSONObject().apply {
            put("mode", rotation.loop.mode.name)
            put("count", rotation.loop.count)
            put("intervalMs", rotation.loop.intervalMs)
        })
        put("free", JSONArray().apply { rotation.free.forEach { put(encodeAction(it)) } })
        put("steps", JSONArray().apply { rotation.steps.forEach { put(encodeStep(it)) } })
    }

    private fun encodeStep(step: RotationStep): JSONObject = JSONObject()
        .put("id", step.id)
        .put("label", step.label)
        .put("groups", JSONArray().apply {
            step.groups.forEach { group ->
                put(
                    JSONObject()
                        .put("id", group.id)
                        .put("mode", group.mode.name)
                        .put("actions", JSONArray().apply { group.actions.forEach { put(encodeAction(it)) } })
                )
            }
        })

    private fun encodePoint(p: NormalizedPoint, into: JSONObject = JSONObject()): JSONObject =
        into.put("x", p.x.toDouble()).put("y", p.y.toDouble())

    private fun encodePath(path: List<NormalizedPoint>) =
        JSONArray().apply { path.forEach { put(encodePoint(it)) } }

    private fun encodeAction(action: RotationAction): JSONObject {
        val o = JSONObject().put("id", action.id).put("repeatCount", action.repeatCount).put("startOffsetMs", action.startOffsetMs)
        when (action) {
            is RotationAction.Tap -> encodePoint(action.point, o.put("type", "TAP"))
                .put("holdDurationMs", action.holdDurationMs)
            is RotationAction.Hold ->
                encodePoint(action.point, o.put("type", "HOLD")).put("durationMs", action.durationMs)
            is RotationAction.Swipe ->
                o.put("type", "SWIPE").put("path", encodePath(action.path)).put("durationMs", action.durationMs)
            is RotationAction.Drag ->
                o.put("type", "DRAG").put("path", encodePath(action.path)).put("durationMs", action.durationMs)
            is RotationAction.Joystick -> encodePoint(action.center, o.put("type", "JOYSTICK"))
                .put("targetX", action.target.x.toDouble())
                .put("targetY", action.target.y.toDouble())
                .put("durationMs", action.durationMs)
            is RotationAction.Delay -> o.put("type", "DELAY").put("durationMs", action.durationMs)
        }
        if (action !is RotationAction.Delay) o.put("delayAfterMs", action.delayAfterMs)
        return o
    }

    // --- Strict v2 readers: a missing or mistyped field rejects the whole document. ---

    private class SchemaException(message: String) : Exception(message)

    private fun JSONObject.text(key: String): String =
        opt(key) as? String ?: throw SchemaException("trường '$key' phải là chuỗi")

    private fun JSONObject.number(key: String): Double =
        (opt(key) as? Number)?.toDouble()?.takeIf { it in 0.0..1.0 } ?: throw SchemaException("trường '$key' phải là số")

    private fun JSONObject.whole(key: String): Long {
        val value = opt(key) as? Number ?: throw SchemaException("trường '$key' phải là số")
        return try {
            java.math.BigDecimal(value.toString()).longValueExact()
        } catch (_: ArithmeticException) {
            throw SchemaException("trường '$key' phải là số nguyên trong giới hạn")
        } catch (_: NumberFormatException) {
            throw SchemaException("trường '$key' không hợp lệ")
        }
    }

    private fun JSONObject.obj(key: String): JSONObject =
        optJSONObject(key) ?: throw SchemaException("thiếu đối tượng '$key'")

    private fun <T> JSONObject.items(key: String, map: (JSONObject) -> T): List<T> {
        val array = optJSONArray(key) ?: throw SchemaException("thiếu mảng '$key'")
        return (0 until array.length()).map { i ->
            map(array.optJSONObject(i) ?: throw SchemaException("phần tử trong '$key' không hợp lệ"))
        }
    }

    private inline fun <reified E : Enum<E>> JSONObject.enum(key: String): E {
        val raw = text(key)
        return enumValues<E>().firstOrNull { it.name == raw }
            ?: throw SchemaException("giá trị '$raw' của '$key' không được hỗ trợ")
    }

    private fun point(o: JSONObject, x: String = "x", y: String = "y") =
        NormalizedPoint(o.number(x).toFloat(), o.number(y).toFloat())

    private fun decodeAction(o: JSONObject): RotationAction {
        val id = o.text("id")
        val type = o.text("type")
        val count = if (o.has("repeatCount")) o.whole("repeatCount") else 1L
        if (count !in 1L..RotationAction.MAX_REPEAT.toLong()) throw SchemaException("số lần lặp thao tác ngoài giới hạn")
        val offset = if (o.has("startOffsetMs")) o.whole("startOffsetMs") else 0L
        if (offset !in 0L..RotationAction.MAX_START_OFFSET_MS) throw SchemaException("lệch bắt đầu ngoài giới hạn")
        if (type == "DELAY") return RotationAction.Delay(id, o.whole("durationMs"), count.toInt(), offset)
        val after = o.whole("delayAfterMs")
        return when (type) {
            "TAP" -> RotationAction.Tap(id, point(o), after,
                if (o.has("holdDurationMs")) o.whole("holdDurationMs") else GestureCommand.MIN_HOLD_DURATION_MS)
            "HOLD" -> RotationAction.Hold(id, point(o), o.whole("durationMs"), after)
            "SWIPE" -> RotationAction.Swipe(id, o.items("path") { point(it) }, o.whole("durationMs"), after)
            "DRAG" -> RotationAction.Drag(id, o.items("path") { point(it) }, o.whole("durationMs"), after)
            "JOYSTICK" -> RotationAction.Joystick(
                id, point(o), point(o, "targetX", "targetY"), o.whole("durationMs"), after
            )
            else -> throw SchemaException("loại thao tác '$type' không được hỗ trợ")
        }.withRepeat(count.toInt()).withStartOffset(offset)
    }

    private fun decodeStepV2(o: JSONObject) = RotationStep(
        id = o.text("id"),
        label = o.text("label"),
        groups = o.items("groups") { g ->
            ActionGroup(
                id = g.text("id"),
                mode = g.enum<ExecutionMode>("mode"),
                actions = g.items("actions") { decodeAction(it) }
            )
        }
    )

    private fun decodeLoop(o: JSONObject): LoopSettings {
        val count = o.whole("count")
        if (count !in 1L..LoopSettings.MAX_COUNT.toLong()) throw SchemaException("số vòng lặp ngoài giới hạn")
        return LoopSettings(o.enum<LoopMode>("mode"), count.toInt(), o.whole("intervalMs"))
    }

    private fun decodeRotationObject(
        obj: JSONObject,
        index: Int,
        schemaVersion: Int
    ): DecodeResult<Rotation> {
        val id = obj.text("id")
        val name = obj.text("name")
        val description = if (obj.has("description")) obj.text("description") else ""
        val orientationRaw = if (schemaVersion == 1 && !obj.has("orientation")) ScreenOrientation.LANDSCAPE.name else obj.text("orientation")
        val orientation = ScreenOrientation.entries.firstOrNull { it.name == orientationRaw }
            ?: return DecodeResult.Failure("Rotation #${index + 1}: hướng màn hình '$orientationRaw' không hợp lệ.")
        val updatedAt = if (obj.has("updatedAtEpochMs")) obj.whole("updatedAtEpochMs") else System.currentTimeMillis()

        var loop = LoopSettings()
        val steps: List<RotationStep>
        if (schemaVersion >= 2) {
            try {
                loop = decodeLoop(obj.obj("loop"))
                steps = obj.items("steps") { decodeStepV2(it) }
            } catch (e: SchemaException) {
                return DecodeResult.Failure("Rotation #${index + 1}: ${e.message}.")
            }
        } else {
            steps = when (val result = decodeStepsV1(obj, index)) {
                is DecodeResult.Success -> result.value
                is DecodeResult.Failure -> return result
            }
        }

        return DecodeResult.Success(
            Rotation(
                id = id,
                name = name,
                description = description,
                orientation = orientation,
                steps = steps,
                updatedAtEpochMs = updatedAt,
                free = if (schemaVersion >= 2 && obj.has("free")) obj.items("free", ::decodeAction) else emptyList(),
                loop = loop
            )
        )
    }

    private fun decodeStepsV1(obj: JSONObject, index: Int): DecodeResult<List<RotationStep>> {
        val stepsArray = obj.optJSONArray("steps")
            ?: return DecodeResult.Failure("Rotation #${index + 1}: thiếu mảng steps.")

        val steps = mutableListOf<RotationStep>()
        for (j in 0 until stepsArray.length()) {
            val s = stepsArray.optJSONObject(j)
                ?: return DecodeResult.Failure("Rotation #${index + 1}, bước #${j + 1}: không hợp lệ.")
            val stepId = s.text("id")
            val label = s.text("label")
            val actionRaw = s.text("actionType")
            val action = ActionType.entries.firstOrNull { it.name == actionRaw }
                ?: return DecodeResult.Failure(
                    "Rotation #${index + 1}, bước #${j + 1}: loại thao tác '$actionRaw' không hợp lệ."
                )

            val x = s.number("x").toFloat()
            val y = s.number("y").toFloat()
            val holdMs = if (s.has("holdDurationMs")) {
                s.whole("holdDurationMs")
            } else {
                GestureCommand.MIN_HOLD_DURATION_MS
            }
            val delayMs = if (s.has("delayAfterMs")) s.whole("delayAfterMs") else 0L

            steps.add(
                RotationStep.single(
                    id = stepId,
                    label = label,
                    actionType = action,
                    point = NormalizedPoint(x = x, y = y),
                    holdDurationMs = holdMs,
                    delayAfterMs = delayMs
                )
            )
        }

        return DecodeResult.Success(steps)
    }
}
