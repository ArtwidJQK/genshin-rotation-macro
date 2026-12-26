package com.artwidj.genshinmacro.ui.calibration

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.artwidj.genshinmacro.data.Draft
import com.artwidj.genshinmacro.di.AppContainer
import com.artwidj.genshinmacro.domain.model.*
import com.artwidj.genshinmacro.ui.components.*

@Composable
fun CalibrationScreen(
    v: ViewportInfo,
    draft: Draft,
    test: () -> Unit,
    start: () -> Unit,
    back: () -> Unit,
) {
    val profiles by AppContainer.calibrationRepository.profiles.collectAsState()
    val insets by AppContainer.includeSystemInsets.collectAsState()
    val state by AppContainer.executionCoordinator.state.collectAsState()
    var warning by remember { mutableStateOf("") }
    LaunchedEffect(draft.closed) { if (draft.closed) back() }
    AmbientBackground {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScreenHeader("Hiệu chỉnh", draft.value.name, back)
            Text(
                "Quyền hiển thị trên ứng dụng khác cho phép đặt điểm trực tiếp. Chuyển tới màn hình cần dùng rồi nhấn Đặt điểm. Lớp phủ sẽ nhận mọi chạm, không đọc nội dung."
            )
            Text(
                "Xong lưu cả chuỗi và vùng đo. Thao tác tay thu lớp phủ về bảng nổi, giữ nháp để tiếp tục đặt. Hủy bỏ bản nháp. Tắt bảng nổi trong thông báo để thoát khẩn cấp."
            )
            if (state.phase.isActive) Text("Dừng chuỗi trước khi đặt điểm.")
            Button(onClick = start, enabled = !state.phase.isActive) { Text("Mở nút đặt điểm") }
            OutlinedButton(test) { Text("Chuyển đến vùng thử cử chỉ") }
            GlassCard {
                Text("${v.orientation.displayName}   ·   ${v.widthPx} × ${v.heightPx} px")
                Text(
                    "Lề L/T/R/B   ${v.insetLeftPx} / ${v.insetTopPx} / ${v.insetRightPx} / ${v.insetBottomPx} px"
                )
                Text(
                    CalibrationValidator.validate(profiles[v.orientation], v.orientation, v).message
                )
                Text("Trừ tai thỏ và thanh hệ thống (Android 11+)")
                Switch(
                    insets,
                    { AppContainer.setIncludeSystemInsets(it) },
                    enabled = android.os.Build.VERSION.SDK_INT >= 30 && !state.phase.isActive,
                )
                TextButton(
                    {
                        if (
                            !AppContainer.calibrationRepository.saveProfile(
                                CalibrationProfile(v.orientation, v)
                            )
                        )
                            warning = "Không thể lưu"
                    },
                    enabled = !state.phase.isActive,
                ) {
                    Text("Lưu riêng vùng đo")
                }
                TextButton(
                    {
                        if (!AppContainer.calibrationRepository.clearProfile(v.orientation))
                            warning = "Không thể xóa"
                    },
                    enabled = !state.phase.isActive,
                ) {
                    Text("Xóa vùng đo")
                }
                Text(warning)
            }
        }
    }
}
