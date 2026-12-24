package com.artwidj.genshinmacro.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artwidj.genshinmacro.domain.engine.ExecutionSnapshot
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.ui.components.AmbientBackground
import com.artwidj.genshinmacro.ui.components.GlassCard
import com.artwidj.genshinmacro.ui.components.GlassPill
import com.artwidj.genshinmacro.ui.components.GlassRowButton
import com.artwidj.genshinmacro.ui.theme.AppPalette

@Composable
fun DashboardScreen(
    overlayPermissionGranted: Boolean,
    overlayRunning: Boolean,
    accessibilityConnected: Boolean,
    accessibilityEnabledInSettings: Boolean,
    activeRotation: Rotation?,
    rotationCount: Int,
    executionState: ExecutionSnapshot,
    versionLabel: String,
    onPermissionClick: () -> Unit,
    onToggleOverlay: () -> Unit,
    onOpenGestureTest: () -> Unit,
    onOpenRotations: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenHardeningInfo: () -> Unit
) {
    val glowAlpha by animateFloatAsState(
        targetValue = if (overlayRunning) 0.20f else 0.09f,
        label = "ambient-glow"
    )
    val accent by animateColorAsState(
        targetValue = if (overlayRunning) AppPalette.Accent else Color(0xFF7E91A5),
        label = "status-accent"
    )

    AmbientBackground(glowAlpha = glowAlpha) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Rotation Macro",
                    color = AppPalette.PrimaryText,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.6).sp
                )
                GlassPill(text = versionLabel, tint = AppPalette.Accent, horizontalPadding = 12)
            }

            // P1 preserved primary overlay control card
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            Modifier
                                .size(9.dp)
                                .shadow(8.dp, CircleShape, ambientColor = accent, spotColor = accent)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            if (overlayRunning) "BẢNG NỔI ĐANG HOẠT ĐỘNG" else "BẢNG NỔI ĐANG TẮT",
                            color = AppPalette.SecondaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.05.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        if (overlayRunning) "Đang hiển thị" else "Sẵn sàng",
                        color = AppPalette.PrimaryText,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.7).sp
                    )

                    Text(
                        when {
                            executionState.phase.isActive ->
                                "Đang thực thi: ${executionState.statusMessage}"
                            overlayRunning ->
                                "Bảng điều khiển nổi đang nằm trên màn hình."
                            overlayPermissionGranted ->
                                "Bật bảng nổi để điều khiển Start / Pause / Skip / Stop nhanh."
                            else ->
                                "Cấp quyền hiển thị để sử dụng bảng nổi."
                        },
                        color = AppPalette.SecondaryText,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .shadow(
                                if (overlayRunning) 12.dp else 4.dp,
                                CircleShape,
                                ambientColor = AppPalette.Accent.copy(alpha = 0.22f),
                                spotColor = AppPalette.Accent.copy(alpha = 0.22f)
                            )
                            .clip(CircleShape)
                            .background(
                                if (overlayRunning) {
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF155F59), Color(0xFF1C796F))
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF263747), Color(0xFF34495B))
                                    )
                                }
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                            .clickable(onClick = onToggleOverlay)
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                if (overlayRunning) "Ⅱ" else "＋",
                                color = Color.White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                when {
                                    overlayRunning -> "Tắt bảng nổi"
                                    overlayPermissionGranted -> "Bật bảng nổi"
                                    else -> "Cấp quyền & bật bảng nổi"
                                },
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Permissions summary card
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Quyền hệ thống",
                            color = AppPalette.PrimaryText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        GlassPill(
                            text = if (overlayPermissionGranted && accessibilityConnected) "ĐỦ QUYỀN" else "CẦN THIẾT LẬP",
                            tint = if (overlayPermissionGranted && accessibilityConnected) {
                                AppPalette.Accent
                            } else {
                                AppPalette.Warning
                            },
                            horizontalPadding = 11
                        )
                    }

                    GlassRowButton(
                        title = "Quyền hiển thị trên ứng dụng khác",
                        subtitle = if (overlayPermissionGranted) "Đã cấp cho bảng nổi." else "Chạm để mở Cài đặt Android.",
                        badge = if (overlayPermissionGranted) "ĐÃ CẤP" else "CHƯA CẤP",
                        badgeTint = if (overlayPermissionGranted) AppPalette.Accent else AppPalette.Warning,
                        onClick = onPermissionClick
                    )

                    GlassRowButton(
                        title = "Trợ năng (chỉ gửi thao tác chạm)",
                        subtitle = when {
                            accessibilityConnected -> "Đã kết nối · Không đọc nội dung màn hình."
                            accessibilityEnabledInSettings -> "Đã bật trong Cài đặt nhưng chưa kết nối."
                            else -> "Cần bật thủ công để thử TAP/HOLD."
                        },
                        badge = when {
                            accessibilityConnected -> "KẾT NỐI"
                            accessibilityEnabledInSettings -> "CHỜ"
                            else -> "TẮT"
                        },
                        badgeTint = when {
                            accessibilityConnected -> AppPalette.Accent
                            accessibilityEnabledInSettings -> AppPalette.Info
                            else -> AppPalette.Warning
                        },
                        onClick = onOpenGestureTest
                    )
                }
            }

            // Workspace modules navigation
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18) {
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text(
                        "Công cụ",
                        color = AppPalette.PrimaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )

                    GlassRowButton(
                        title = "Thử cử chỉ TAP / HOLD",
                        subtitle = "Màn hình kiểm thử an toàn tách biệt với trò chơi.",
                        badge = "P2",
                        badgeTint = AppPalette.Accent,
                        onClick = onOpenGestureTest
                    )

                    GlassRowButton(
                        title = "Chuỗi thao tác (Rotation)",
                        subtitle = if (activeRotation != null) {
                            "Đang chọn: ${activeRotation.name} (${activeRotation.steps.size} bước)"
                        } else {
                            "Đã lưu $rotationCount chuỗi · Chạm để tạo hoặc nhập JSON."
                        },
                        badge = "$rotationCount",
                        badgeTint = AppPalette.Info,
                        onClick = onOpenRotations
                    )

                    GlassRowButton(
                        title = "Hiệu chỉnh tọa độ",
                        subtitle = "Chuẩn hóa theo kích thước màn hình, hướng xoay & tai thỏ.",
                        badge = "P5",
                        badgeTint = AppPalette.Info,
                        onClick = onOpenCalibration
                    )

                    GlassRowButton(
                        title = "Thiết bị & ranh giới an toàn",
                        subtitle = "Hướng dẫn OriginOS (vivo X200s), quyền riêng tư & phiên bản.",
                        badge = "P6·P7",
                        badgeTint = AppPalette.SecondaryText,
                        onClick = onOpenHardeningInfo
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color.White.copy(alpha = 0.035f))
                    .border(1.dp, AppPalette.BorderGlass, RoundedCornerShape(15.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(AppPalette.Accent))
                Text(
                    "Lưu trữ cục bộ · Không mạng · Không đọc màn hình",
                    color = AppPalette.SecondaryText,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                "Lưu ý: Việc tự động chạm với trò chơi bên thứ ba có thể vi phạm điều khoản nhà phát hành và gây rủi ro tài khoản. Không có cam kết an toàn hay không bị phát hiện.",
                color = AppPalette.SecondaryText.copy(alpha = 0.78f),
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}
