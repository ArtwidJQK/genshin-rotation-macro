package com.artwidj.genshinmacro.ui.calibration

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artwidj.genshinmacro.domain.model.CalibrationProfile
import com.artwidj.genshinmacro.domain.model.CalibrationValidator
import com.artwidj.genshinmacro.domain.model.NormalizedPoint
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.ScreenOrientation
import com.artwidj.genshinmacro.domain.model.ViewportInfo
import com.artwidj.genshinmacro.ui.components.AmbientBackground
import com.artwidj.genshinmacro.ui.components.GlassCard
import com.artwidj.genshinmacro.ui.components.GlassPill
import com.artwidj.genshinmacro.ui.components.GlassPrimaryButton
import com.artwidj.genshinmacro.ui.components.ScreenHeader
import com.artwidj.genshinmacro.ui.theme.AppPalette
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CalibrationScreen(
    currentViewport: ViewportInfo,
    includeSystemInsets: Boolean,
    onIncludeInsetsChange: (Boolean) -> Unit,
    profiles: Map<ScreenOrientation, CalibrationProfile>,
    activeRotation: Rotation?,
    onSaveProfile: (CalibrationProfile) -> Unit,
    onClearProfile: (ScreenOrientation) -> Unit,
    onPickPointForEditor: (NormalizedPoint) -> Unit,
    onBack: () -> Unit
) {
    val savedProfile = profiles[currentViewport.orientation]
    val validation = CalibrationValidator.validate(
        profile = savedProfile,
        expectedOrientation = currentViewport.orientation,
        currentViewport = currentViewport
    )

    var previewPoint by remember { mutableStateOf<NormalizedPoint?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val aspect = if (currentViewport.isValid()) {
        (currentViewport.usableWidthPx.toFloat() / currentViewport.usableHeightPx.toFloat())
            .coerceIn(0.45f, 2.3f)
    } else {
        16f / 9f
    }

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
                title = "Hiệu chỉnh tọa độ",
                subtitle = "Hướng hiện tại: ${currentViewport.orientation.displayName}",
                onBack = onBack,
                trailing = {
                    GlassPill(
                        text = if (validation.isValid) "KHỚP" else "CẦN LƯU",
                        tint = if (validation.isValid) AppPalette.Accent else AppPalette.Warning,
                        horizontalPadding = 10
                    )
                }
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Trạng thái vùng hiển thị",
                        color = AppPalette.PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        validation.message,
                        color = if (validation.isValid) AppPalette.Accent else AppPalette.Warning,
                        fontSize = 12.sp
                    )
                    Text(
                        "Kích thước gốc: ${currentViewport.widthPx}×${currentViewport.heightPx} px\n" +
                            "Vùng khả dụng: ${currentViewport.usableWidthPx}×${currentViewport.usableHeightPx} px\n" +
                            "Insets (T/Tr/P/D): ${currentViewport.insetTopPx}/${currentViewport.insetLeftPx}/" +
                            "${currentViewport.insetRightPx}/${currentViewport.insetBottomPx} px",
                        color = AppPalette.SecondaryText,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Trừ tai thỏ & thanh hệ thống", color = AppPalette.PrimaryText, fontSize = 13.sp)
                            Text(
                                "Tắt khi muốn chuẩn hóa toàn màn hình (immersive).",
                                color = AppPalette.SecondaryText,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = includeSystemInsets,
                            onCheckedChange = onIncludeInsetsChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AppPalette.Accent,
                                checkedTrackColor = AppPalette.Accent.copy(alpha = 0.35f)
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassPrimaryButton(
                            text = "Lưu hồ sơ ${currentViewport.orientation.displayName}",
                            highlighted = true,
                            onClick = {
                                onSaveProfile(
                                    CalibrationProfile(
                                        orientation = currentViewport.orientation,
                                        viewport = currentViewport
                                    )
                                )
                                statusMessage = "Đã lưu hồ sơ hiệu chỉnh cho hướng ${currentViewport.orientation.displayName}."
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (savedProfile != null) {
                            GlassPrimaryButton(
                                text = "Xóa",
                                danger = true,
                                onClick = {
                                    onClearProfile(currentViewport.orientation)
                                    statusMessage = "Đã xóa hồ sơ hướng ${currentViewport.orientation.displayName}."
                                }
                            )
                        }
                    }

                    if (statusMessage != null) {
                        Text(statusMessage!!, color = AppPalette.Accent, fontSize = 12.sp)
                    }
                }
            }

            // Visual calibration & preview pad
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Xem trước & chọn tọa độ chuẩn hóa",
                        color = AppPalette.PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Chạm vào khung mô phỏng tỷ lệ màn hình bên dưới để lấy tọa độ (0.000–1.000). Các điểm cyan là bước của chuỗi đang chọn.",
                        color = AppPalette.SecondaryText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth(if (aspect >= 1f) 1f else 0.7f)
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0A1422))
                                .border(1.dp, AppPalette.Accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        previewPoint = NormalizedPoint(
                                            x = (offset.x / w).coerceIn(0f, 1f),
                                            y = (offset.y / h).coerceIn(0f, 1f)
                                        )
                                    }
                                }
                        ) {
                            val padWidthPx = constraints.maxWidth.toFloat()
                            val padHeightPx = constraints.maxHeight.toFloat()

                            // Show existing steps of active rotation matching orientation
                            val markers = activeRotation?.steps.orEmpty().flatMapIndexed { index, step ->
                                step.groups.flatMap { g -> g.actions.flatMap { it.points } }
                                    .map { index to it }
                            }
                            markers.forEach { (index, point) ->
                                if (point.isInBounds()) {
                                    val px = (point.x * padWidthPx).roundToInt() - 18
                                    val py = (point.y * padHeightPx).roundToInt() - 18
                                    Box(
                                        modifier = Modifier
                                            .offset { IntOffset(px, py) }
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(AppPalette.Info.copy(alpha = 0.85f))
                                            .border(1.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${index + 1}",
                                            color = Color(0xFF06161B),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            previewPoint?.let { pt ->
                                val px = (pt.x * padWidthPx).roundToInt() - 16
                                val py = (pt.y * padHeightPx).roundToInt() - 16
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(px, py) }
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(AppPalette.Warning)
                                        .border(2.dp, Color.White, CircleShape)
                                )
                            }
                        }
                    }

                    previewPoint?.let { pt ->
                        val mapped = currentViewport.denormalize(pt)
                        Text(
                            "Điểm vừa chọn: (${fmt(pt.x)}, ${fmt(pt.y)})" +
                                if (mapped != null) " → (${mapped.x.toInt()}, ${mapped.y.toInt()}) px" else "",
                            color = AppPalette.Warning,
                            fontSize = 12.sp
                        )
                        GlassPrimaryButton(
                            text = "Dùng điểm này trong trình sửa bước",
                            highlighted = true,
                            onClick = { onPickPointForEditor(pt) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private fun fmt(v: Float): String = String.format(Locale.US, "%.3f", v)
