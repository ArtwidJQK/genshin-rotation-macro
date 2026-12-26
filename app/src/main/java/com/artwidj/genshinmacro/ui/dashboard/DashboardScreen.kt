package com.artwidj.genshinmacro.ui.dashboard

import androidx.compose.material3.*
import com.artwidj.genshinmacro.domain.model.estimate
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
    AmbientBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
            .padding(22.dp), verticalArrangement = Arrangement.spacedBy(AppPalette.spacing)) {
            Text("ROTATION   /   $versionLabel", style = MaterialTheme.typography.labelMedium, color = AppPalette.Accent)
            Text("Không gian làm việc", style = MaterialTheme.typography.headlineMedium)
            GlassCard(Modifier.fillMaxWidth()) {
                Text(if (activeRotation == null) "BẮT ĐẦU" else "CHUỖI ĐÃ CHỌN",
                    style = MaterialTheme.typography.labelMedium, color = AppPalette.Accent)
                Spacer(Modifier.height(10.dp))
                Text(activeRotation?.name ?: "Tạo chuỗi đầu tiên", style = MaterialTheme.typography.titleLarge)
                Text(activeRotation?.let { "${it.orientation.displayName}   /   ${it.steps.size} bước   /   ${it.estimate}" }
                    ?: "Chọn hướng, thêm bước và đặt điểm.", color = AppPalette.SecondaryText)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onOpenRotations) { Text("Thư viện chuỗi  ·  $rotationCount") }
            }
            GlassRowButton("Hiệu chỉnh", "Đặt điểm trên màn hình thật", onClick = onOpenCalibration)
            GlassRowButton("Thử cử chỉ", when {
                accessibilityConnected -> "Trợ năng đã kết nối"
                accessibilityEnabledInSettings -> "Đã bật · chờ kết nối"
                else -> "Kiểm tra an toàn và bật Trợ năng"
            }, onClick = onOpenGestureTest)
            HorizontalDivider()
            Text("Điều khiển nổi", style = MaterialTheme.typography.titleMedium)
            Text(if (executionState.phase.isActive) "${executionState.loopText}   ·   ${executionState.statusMessage}"
                else if (overlayPermissionGranted) "Kéo để di chuyển. Chạm tên để mở rộng."
                else "Cần quyền hiển thị trên ứng dụng khác để điều khiển và dừng chuỗi.",
                color = AppPalette.SecondaryText)
            GlassPrimaryButton(if (overlayRunning) "Tắt bảng nổi" else if (overlayPermissionGranted)
                "Hiện bảng nổi" else "Cấp quyền hiển thị",
                if (!overlayRunning && !overlayPermissionGranted) onPermissionClick else onToggleOverlay,
                Modifier.fillMaxWidth(), highlighted = true)
            GlassRowButton("Tùy chỉnh & an toàn", "Giao diện, chuyển động và OriginOS", onClick = onOpenHardeningInfo)
        }
    }
}
