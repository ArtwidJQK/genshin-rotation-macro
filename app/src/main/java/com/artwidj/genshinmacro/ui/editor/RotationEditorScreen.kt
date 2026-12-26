package com.artwidj.genshinmacro.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artwidj.genshinmacro.domain.engine.GestureCommand
import com.artwidj.genshinmacro.domain.model.ActionType
import com.artwidj.genshinmacro.domain.model.LoopSettings
import com.artwidj.genshinmacro.domain.model.SimpleAction
import com.artwidj.genshinmacro.domain.model.NormalizedPoint
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.RotationStep
import com.artwidj.genshinmacro.domain.model.ScreenOrientation
import com.artwidj.genshinmacro.domain.storage.StorageResult
import com.artwidj.genshinmacro.ui.components.AmbientBackground
import com.artwidj.genshinmacro.ui.components.GlassCard
import com.artwidj.genshinmacro.ui.components.GlassPrimaryButton
import com.artwidj.genshinmacro.ui.components.ScreenHeader
import com.artwidj.genshinmacro.ui.theme.AppPalette
import java.util.Locale
import java.util.UUID

@Composable
fun RotationEditorScreen(
    initialRotation: Rotation?,
    pickedPoint: NormalizedPoint?,
    onClearPickedPoint: () -> Unit,
    onOpenCalibrationPicker: (Rotation) -> Unit,
    onSave: (Rotation) -> StorageResult<Rotation>,
    onBack: () -> Unit
) {
    var name by remember(initialRotation?.id) { mutableStateOf(initialRotation?.name ?: "") }
    var description by remember(initialRotation?.id) { mutableStateOf(initialRotation?.description ?: "") }
    var orientation by remember(initialRotation?.id) {
        mutableStateOf(initialRotation?.orientation ?: ScreenOrientation.LANDSCAPE)
    }
    val steps = remember(initialRotation?.id) {
        mutableStateListOf<RotationStep>().apply {
            addAll(initialRotation?.steps ?: emptyList())
        }
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var editingStep by remember { mutableStateOf<Pair<Int?, RotationStep>?>(null) }

    val draftRotation = Rotation(
        id = initialRotation?.id ?: UUID.randomUUID().toString(),
        name = name,
        description = description,
        orientation = orientation,
        steps = steps.toList(),
        loop = initialRotation?.loop ?: LoopSettings()
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AppPalette.Accent,
        unfocusedBorderColor = AppPalette.BorderGlass,
        focusedTextColor = AppPalette.PrimaryText,
        unfocusedTextColor = AppPalette.PrimaryText,
        focusedLabelColor = AppPalette.Accent,
        unfocusedLabelColor = AppPalette.SecondaryText
    )

    AmbientBackground(glowAlpha = 0.09f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ScreenHeader(
                title = if (initialRotation == null) "Tạo chuỗi mới" else "Sửa chuỗi",
                subtitle = "${steps.size} bước",
                onBack = onBack
            )

            if (!errorMessage.isNullOrBlank()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12) {
                    Text(errorMessage!!, color = AppPalette.Danger, fontSize = 12.sp)
                }
            }

            if (pickedPoint != null) {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Tọa độ vừa chọn: (${fmt(pickedPoint.x)}, ${fmt(pickedPoint.y)})",
                            color = AppPalette.Accent,
                            fontSize = 12.sp
                        )
                        Text(
                            "Bỏ",
                            color = AppPalette.SecondaryText,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable(onClick = onClearPickedPoint)
                        )
                    }
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Tên chuỗi thao tác") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Ghi chú (không bắt buộc)") },
                        maxLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScreenOrientation.entries.forEach { option ->
                            val selected = orientation == option
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) AppPalette.Accent.copy(alpha = 0.2f)
                                        else Color.White.copy(alpha = 0.05f)
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) AppPalette.Accent else AppPalette.BorderGlass,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { orientation = option }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Hướng ${option.displayName}",
                                    color = if (selected) AppPalette.Accent else AppPalette.PrimaryText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Các bước (${steps.size})",
                            color = AppPalette.PrimaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Mở hiệu chỉnh ›",
                            color = AppPalette.Accent,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable { onOpenCalibrationPicker(draftRotation) }
                        )
                    }

                    if (steps.isEmpty()) {
                        Text(
                            "Chưa có bước nào. Chạm '＋ Thêm bước' bên dưới.",
                            color = AppPalette.SecondaryText,
                            fontSize = 12.sp
                        )
                    } else {
                        steps.forEachIndexed { index, step ->
                            val simple = step.asSimple()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.045f))
                                    .border(1.dp, AppPalette.BorderGlass, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "#${index + 1} · ${step.label}",
                                        color = AppPalette.PrimaryText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        simple?.actionType?.name ?: "NHÓM",
                                        color = if (simple?.actionType == ActionType.HOLD) AppPalette.Info else AppPalette.Accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    if (simple == null) {
                                        "${step.groups.size} nhóm · ${step.groups.sumOf { it.actions.size }} thao tác (chưa sửa được ở đây)"
                                    } else {
                                        "Tọa độ (${fmt(simple.point.x)}, ${fmt(simple.point.y)})" +
                                            (if (simple.actionType == ActionType.HOLD) " · Giữ ${simple.holdDurationMs} ms" else "") +
                                            " · Chờ ${simple.delayAfterMs} ms"
                                    },
                                    color = AppPalette.SecondaryText,
                                    fontSize = 11.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    StepAction("↑", enabled = index > 0) {
                                        val moved = steps.removeAt(index)
                                        steps.add(index - 1, moved)
                                    }
                                    StepAction("↓", enabled = index < steps.lastIndex) {
                                        val moved = steps.removeAt(index)
                                        steps.add(index + 1, moved)
                                    }
                                    StepAction("Sửa", enabled = simple != null) {
                                        editingStep = index to step
                                    }
                                    StepAction("Xóa", enabled = true, color = AppPalette.Danger) {
                                        steps.removeAt(index)
                                    }
                                }
                            }
                        }
                    }

                    GlassPrimaryButton(
                        text = "＋ Thêm bước",
                        onClick = {
                            val defaultPoint = pickedPoint ?: NormalizedPoint(0.5f, 0.5f)
                            editingStep = null to RotationStep.single(
                                label = "Bước ${steps.size + 1}",
                                actionType = ActionType.TAP,
                                point = defaultPoint,
                                holdDurationMs = 500L,
                                delayAfterMs = 350L
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            GlassPrimaryButton(
                text = "Lưu chuỗi thao tác",
                highlighted = true,
                onClick = {
                    val errors = draftRotation.validateForSave()
                    if (errors.isNotEmpty()) {
                        errorMessage = errors.first()
                        return@GlassPrimaryButton
                    }
                    when (val result = onSave(draftRotation)) {
                        is StorageResult.Success -> {
                            onClearPickedPoint()
                            onBack()
                        }
                        is StorageResult.Error -> errorMessage = result.message
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    editingStep?.let { (index, seed) ->
        StepEditDialog(
            initial = seed,
            pickedPoint = pickedPoint,
            onDismiss = { editingStep = null },
            onConfirm = { updated ->
                if (index == null) {
                    steps.add(updated)
                } else if (index in steps.indices) {
                    steps[index] = updated
                }
                errorMessage = null
                editingStep = null
            }
        )
    }
}

@Composable
private fun StepEditDialog(
    initial: RotationStep,
    pickedPoint: NormalizedPoint?,
    onDismiss: () -> Unit,
    onConfirm: (RotationStep) -> Unit
) {
    // The dialog is only opened for simple steps.
    val seed = remember(initial) { requireNotNull(initial.asSimple()) }
    var label by remember { mutableStateOf(initial.label) }
    var actionType by remember { mutableStateOf(seed.actionType) }
    var xText by remember { mutableStateOf(seed.point.x.toString()) }
    var yText by remember { mutableStateOf(seed.point.y.toString()) }
    var holdText by remember { mutableStateOf(seed.holdDurationMs.toString()) }
    var delayText by remember { mutableStateOf(seed.delayAfterMs.toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AppPalette.Accent,
        unfocusedBorderColor = AppPalette.BorderGlass,
        focusedTextColor = AppPalette.PrimaryText,
        unfocusedTextColor = AppPalette.PrimaryText,
        focusedLabelColor = AppPalette.Accent,
        unfocusedLabelColor = AppPalette.SecondaryText
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF152030),
        title = { Text("Cấu hình bước", color = AppPalette.PrimaryText) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Tên bước") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionType.entries.forEach { option ->
                        val selected = actionType == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) AppPalette.Accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
                                .border(1.dp, if (selected) AppPalette.Accent else AppPalette.BorderGlass, RoundedCornerShape(12.dp))
                                .clickable { actionType = option }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(option.name, color = if (selected) AppPalette.Accent else AppPalette.PrimaryText, fontSize = 12.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = xText,
                        onValueChange = { xText = it },
                        label = { Text("X (0–1)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = yText,
                        onValueChange = { yText = it },
                        label = { Text("Y (0–1)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pickedPoint != null) {
                    Text(
                        "Áp dụng tọa độ vừa chọn (${fmt(pickedPoint.x)}, ${fmt(pickedPoint.y)})",
                        color = AppPalette.Accent,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable {
                            xText = pickedPoint.x.toString()
                            yText = pickedPoint.y.toString()
                        }
                    )
                }
                if (actionType == ActionType.HOLD) {
                    OutlinedTextField(
                        value = holdText,
                        onValueChange = { holdText = it },
                        label = { Text("Thời lượng HOLD (ms, ${GestureCommand.MIN_HOLD_DURATION_MS}–${GestureCommand.MAX_HOLD_DURATION_MS})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = delayText,
                    onValueChange = { delayText = it },
                    label = { Text("Độ trễ sau bước (ms, 0–${RotationStep.MAX_DELAY_MS})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(validationError!!, color = AppPalette.Danger, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val x = xText.replace(',', '.').toFloatOrNull()
                val y = yText.replace(',', '.').toFloatOrNull()
                val hold = holdText.toLongOrNull() ?: 0L
                val delay = delayText.toLongOrNull()
                if (x == null || y == null) {
                    validationError = "Tọa độ X/Y phải là số hợp lệ từ 0.0 đến 1.0."
                    return@TextButton
                }
                if (delay == null) {
                    validationError = "Độ trễ phải là số nguyên ms."
                    return@TextButton
                }
                val candidate = initial.withSimple(
                    label = label.trim(),
                    simple = SimpleAction(
                        actionType = actionType,
                        point = NormalizedPoint(x, y),
                        holdDurationMs = if (actionType == ActionType.HOLD) hold else holdText.toLongOrNull() ?: seed.holdDurationMs,
                        delayAfterMs = delay
                    )
                )
                val errors = candidate.validate()
                if (errors.isNotEmpty()) {
                    validationError = errors.first()
                } else {
                    onConfirm(candidate)
                }
            }) {
                Text("Xác nhận", color = AppPalette.Accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = AppPalette.SecondaryText)
            }
        }
    )
}

@Composable
private fun StepAction(
    text: String,
    enabled: Boolean,
    color: Color = AppPalette.Accent,
    onClick: () -> Unit
) {
    Text(
        text = text,
        color = if (enabled) color else AppPalette.SecondaryText.copy(alpha = 0.4f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = if (enabled) 0.06f else 0.02f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

private fun fmt(value: Float): String = String.format(Locale.US, "%.3f", value)
