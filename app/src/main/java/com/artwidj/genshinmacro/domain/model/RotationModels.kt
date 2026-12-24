package com.artwidj.genshinmacro.domain.model

import com.artwidj.genshinmacro.domain.engine.GestureCommand
import java.util.UUID

enum class ActionType(val displayName: String) {
    TAP("Chạm (TAP)"),
    HOLD("Giữ (HOLD)")
}

enum class ScreenOrientation(val displayName: String) {
    PORTRAIT("Dọc"),
    LANDSCAPE("Ngang")
}

/**
 * Coordinates normalized in [0f, 1f] relative to a calibrated usable viewport.
 */
data class NormalizedPoint(
    val x: Float,
    val y: Float
) {
    fun isInBounds(): Boolean =
        x.isFinite() && y.isFinite() && x in 0f..1f && y in 0f..1f
}

data class RotationStep(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val actionType: ActionType,
    val point: NormalizedPoint,
    val holdDurationMs: Long = GestureCommand.MIN_HOLD_DURATION_MS,
    val delayAfterMs: Long = 300L
) {
    fun validate(): List<String> = buildList {
        if (id.isBlank()) add("Mã bước không được để trống.")
        if (label.isBlank()) add("Tên bước không được để trống.")
        if (label.length > MAX_LABEL_LENGTH) add("Tên bước tối đa $MAX_LABEL_LENGTH ký tự.")
        if (!point.isInBounds()) add("Tọa độ phải nằm trong khoảng 0.0 đến 1.0.")
        if (actionType == ActionType.HOLD &&
            holdDurationMs !in GestureCommand.MIN_HOLD_DURATION_MS..GestureCommand.MAX_HOLD_DURATION_MS
        ) {
            add(
                "Thời lượng HOLD phải từ ${GestureCommand.MIN_HOLD_DURATION_MS} đến " +
                    "${GestureCommand.MAX_HOLD_DURATION_MS} ms."
            )
        }
        if (delayAfterMs !in MIN_DELAY_MS..MAX_DELAY_MS) {
            add("Độ trễ sau bước phải từ $MIN_DELAY_MS đến $MAX_DELAY_MS ms.")
        }
    }

    companion object {
        const val MAX_LABEL_LENGTH = 60
        const val MIN_DELAY_MS = 0L
        const val MAX_DELAY_MS = 60_000L
    }
}

data class Rotation(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val orientation: ScreenOrientation = ScreenOrientation.LANDSCAPE,
    val steps: List<RotationStep> = emptyList(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun validateForSave(): List<String> = buildList {
        if (id.isBlank()) add("Mã chuỗi thao tác không được để trống.")
        if (name.isBlank()) add("Tên chuỗi thao tác không được để trống.")
        if (name.length > MAX_NAME_LENGTH) add("Tên chuỗi thao tác tối đa $MAX_NAME_LENGTH ký tự.")
        if (description.length > MAX_DESCRIPTION_LENGTH) {
            add("Mô tả tối đa $MAX_DESCRIPTION_LENGTH ký tự.")
        }
        if (steps.size > MAX_STEPS) add("Mỗi chuỗi tối đa $MAX_STEPS bước.")
        val seenIds = mutableSetOf<String>()
        steps.forEachIndexed { index, step ->
            if (!seenIds.add(step.id)) {
                add("Bước #${index + 1} bị trùng mã định danh.")
            }
            step.validate().forEach { err ->
                add("Bước #${index + 1}: $err")
            }
        }
    }

    fun validateForExecution(): List<String> = buildList {
        addAll(validateForSave())
        if (steps.isEmpty()) add("Chuỗi thao tác chưa có bước nào để chạy.")
    }

    companion object {
        const val MAX_NAME_LENGTH = 80
        const val MAX_DESCRIPTION_LENGTH = 240
        const val MAX_STEPS = 200
    }
}
