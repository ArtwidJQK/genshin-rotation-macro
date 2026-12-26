package com.artwidj.genshinmacro.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.artwidj.genshinmacro.di.AppContainer
import com.artwidj.genshinmacro.domain.engine.ExecutionSnapshot
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.estimate
import com.artwidj.genshinmacro.ui.components.AmbientBackground
import com.artwidj.genshinmacro.ui.components.GlassCard
import com.artwidj.genshinmacro.ui.components.GlassPrimaryButton
import com.artwidj.genshinmacro.ui.components.GlassRowButton
import com.artwidj.genshinmacro.ui.theme.AppPalette
import kotlinx.coroutines.launch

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
    onOpenHardeningInfo: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    AmbientBackground {
        Column(
            Modifier.fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(AppPalette.spacing),
        ) {
            Text(
                "ROTATION   /   $versionLabel",
                style = MaterialTheme.typography.labelMedium,
                color = AppPalette.Accent,
            )
            if (executionState.phase.isActive)
                GlassPrimaryButton(
                    "Dừng khẩn cấp",
                    { scope.launch { AppContainer.executionCoordinator.stop() } },
                    Modifier.fillMaxWidth(),
                    danger = true,
                )
            Text("Không gian làm việc", style = MaterialTheme.typography.headlineMedium)
            GlassCard(Modifier.fillMaxWidth()) {
                Text(
                    if (activeRotation == null) "BẮT ĐẦU" else "CHUỖI ĐÃ CHỌN",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppPalette.Accent,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    activeRotation?.name ?: "Tạo chuỗi đầu tiên",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    activeRotation?.let {
                        "${it.orientation.displayName}   /   ${it.steps.size} bước   /   ${it.estimate}"
                    } ?: "Chọn hướng, thêm bước và đặt điểm.",
                    color = AppPalette.SecondaryText,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onOpenRotations) { Text("Thư viện chuỗi  ·  $rotationCount") }
            }
            GlassRowButton("Hiệu chỉnh", "Đặt điểm trên màn hình thật", onClick = onOpenCalibration)
            GlassRowButton(
                "Thử cử chỉ",
                when {
                    accessibilityConnected -> "Trợ năng đã kết nối"
                    accessibilityEnabledInSettings -> "Đã bật · chờ kết nối"
                    else -> "Kiểm tra an toàn và bật Trợ năng"
                },
                onClick = onOpenGestureTest,
            )
            HorizontalDivider()
            Text("Điều khiển nổi", style = MaterialTheme.typography.titleMedium)
            Text(
                if (executionState.phase.isActive)
                    "${executionState.loopText}   ·   ${executionState.statusMessage}"
                else if (overlayPermissionGranted) "Kéo để di chuyển. Chạm tên để mở rộng."
                else "Cần quyền hiển thị trên ứng dụng khác để điều khiển và dừng chuỗi.",
                color = AppPalette.SecondaryText,
            )
            GlassPrimaryButton(
                if (overlayRunning) "Tắt bảng nổi"
                else if (overlayPermissionGranted) "Hiện bảng nổi" else "Cấp quyền hiển thị",
                if (!overlayRunning && !overlayPermissionGranted) onPermissionClick
                else onToggleOverlay,
                Modifier.fillMaxWidth(),
                highlighted = true,
            )
            GlassRowButton(
                "Tùy chỉnh & an toàn",
                "Giao diện, chuyển động và OriginOS",
                onClick = onOpenHardeningInfo,
            )
        }
    }
}
