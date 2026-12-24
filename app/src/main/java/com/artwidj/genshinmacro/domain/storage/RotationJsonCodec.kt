package com.artwidj.genshinmacro.domain.storage

import com.artwidj.genshinmacro.domain.engine.GestureCommand
import com.artwidj.genshinmacro.domain.model.ActionType
import com.artwidj.genshinmacro.domain.model.NormalizedPoint
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.RotationStep
import com.artwidj.genshinmacro.domain.model.ScreenOrientation
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface DecodeResult<out T> {
    data class Success<T>(val value: T, val migratedFromVersion: Int? = null) : DecodeResult<T>
    data class Failure(val message: String) : DecodeResult<Nothing>
}

/**
 * Versioned JSON codec for rotations (schema v1).
 *
 * Uses org.json so there are zero runtime reflection/plugin dependencies and
 * identical behavior on Android and JVM unit tests (with org.json test artifact).
 */
object RotationJsonCodec {
    const val CURRENT_SCHEMA_VERSION = 1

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
            JSONObject(rawJson)
        } catch (e: Exception) {
            return DecodeResult.Failure("JSON không hợp lệ: ${e.message ?: "lỗi cú pháp"}")
        }

        if (!root.has("schemaVersion")) {
            return DecodeResult.Failure("Thiếu trường schemaVersion bắt buộc.")
        }

        val schemaVersion = try {
            root.getInt("schemaVersion")
        } catch (_: Exception) {
            return DecodeResult.Failure("Trường schemaVersion không hợp lệ.")
        }

        if (schemaVersion <= 0 || schemaVersion > CURRENT_SCHEMA_VERSION) {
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
            val rotation = when (val itemResult = decodeRotationObject(obj, index = i)) {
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

        val migrated = if (schemaVersion < CURRENT_SCHEMA_VERSION) schemaVersion else null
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
            val newId = if (rotation.id in existingIds) UUID.randomUUID().toString() else rotation.id
            val newSteps = rotation.steps.map { step ->
                if (newId != rotation.id) step.copy(id = UUID.randomUUID().toString()) else step
            }
            rotation.copy(
                id = newId,
                steps = newSteps,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
        return DecodeResult.Success(remapped, migratedFromVersion = base.migratedFromVersion)
    }

    private fun encodeRotationObject(rotation: Rotation): JSONObject = JSONObject().apply {
        put("id", rotation.id)
        put("name", rotation.name)
        put("description", rotation.description)
        put("orientation", rotation.orientation.name)
        put("updatedAtEpochMs", rotation.updatedAtEpochMs)
        put("steps", JSONArray().apply {
            rotation.steps.forEach { step ->
                put(JSONObject().apply {
                    put("id", step.id)
                    put("label", step.label)
                    put("actionType", step.actionType.name)
                    put("x", step.point.x.toDouble())
                    put("y", step.point.y.toDouble())
                    put("holdDurationMs", step.holdDurationMs)
                    put("delayAfterMs", step.delayAfterMs)
                })
            }
        })
    }

    private fun decodeRotationObject(obj: JSONObject, index: Int): DecodeResult<Rotation> {
        val id = obj.optString("id", "").trim()
        val name = obj.optString("name", "").trim()
        val description = obj.optString("description", "")
        val orientationRaw = obj.optString("orientation", ScreenOrientation.LANDSCAPE.name)
        val orientation = ScreenOrientation.entries.firstOrNull { it.name == orientationRaw }
            ?: return DecodeResult.Failure("Rotation #${index + 1}: hướng màn hình '$orientationRaw' không hợp lệ.")
        val updatedAt = obj.optLong("updatedAtEpochMs", System.currentTimeMillis())

        val stepsArray = obj.optJSONArray("steps")
            ?: return DecodeResult.Failure("Rotation #${index + 1}: thiếu mảng steps.")

        val steps = mutableListOf<RotationStep>()
        for (j in 0 until stepsArray.length()) {
            val s = stepsArray.optJSONObject(j)
                ?: return DecodeResult.Failure("Rotation #${index + 1}, bước #${j + 1}: không hợp lệ.")
            val stepId = s.optString("id", "").trim()
            val label = s.optString("label", "").trim()
            val actionRaw = s.optString("actionType", "")
            val action = ActionType.entries.firstOrNull { it.name == actionRaw }
                ?: return DecodeResult.Failure(
                    "Rotation #${index + 1}, bước #${j + 1}: loại thao tác '$actionRaw' không hợp lệ."
                )

            val x = s.optDouble("x", Double.NaN).toFloat()
            val y = s.optDouble("y", Double.NaN).toFloat()
            val holdMs = if (s.has("holdDurationMs")) {
                s.optLong("holdDurationMs", GestureCommand.MIN_HOLD_DURATION_MS)
            } else {
                GestureCommand.MIN_HOLD_DURATION_MS
            }
            val delayMs = s.optLong("delayAfterMs", 0L)

            steps.add(
                RotationStep(
                    id = stepId,
                    label = label,
                    actionType = action,
                    point = NormalizedPoint(x = x, y = y),
                    holdDurationMs = holdMs,
                    delayAfterMs = delayMs
                )
            )
        }

        return DecodeResult.Success(
            Rotation(
                id = id,
                name = name,
                description = description,
                orientation = orientation,
                steps = steps,
                updatedAtEpochMs = updatedAt
            )
        )
    }
}
