package com.artwidj.genshinmacro.ui.settings

import android.os.Build
import androidx.compose.material3.*
import com.artwidj.genshinmacro.ui.editor.Tool
import com.artwidj.genshinmacro.ui.editor.Tools
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artwidj.genshinmacro.BuildConfig
import com.artwidj.genshinmacro.ui.components.AmbientBackground
import com.artwidj.genshinmacro.ui.components.GlassCard
import com.artwidj.genshinmacro.ui.components.GlassPill
import com.artwidj.genshinmacro.ui.components.ScreenHeader
import com.artwidj.genshinmacro.ui.theme.AppPalette

@Composable
fun HardeningInfoScreen(
    onBack: () -> Unit
) {
    AmbientBackground(glowAlpha = 0.08f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeader(
                title = "Tùy chỉnh",
                subtitle = "Giao diện và an toàn",
                onBack = onBack,
                trailing = {
                    GlassPill(
                        text = "v${BuildConfig.VERSION_NAME}",
                        tint = AppPalette.Info,
                        horizontalPadding = 10
                    )
                }
            )

            val a = AppPalette.style
            GlassCard {
                Text("Giao diện", style = MaterialTheme.typography.titleLarge)
                Tools {
                    listOf("Tối","Sáng","Hệ thống").forEachIndexed { i, name ->
                        Tool(name, selected = a.theme == i) { AppPalette.save(a.copy(theme = i)) }
                    }
                }
                Text("Màu nhấn")
                Tools {
                    listOf("Băng","Ngọc","Tử đinh hương").forEachIndexed { i, name ->
                        Tool(name, selected = a.accent == i) { AppPalette.save(a.copy(accent = i)) }
                    }
                }
                Text("Độ đục · ${a.opacity}%")
                Slider(a.opacity.toFloat(), { AppPalette.save(a.copy(opacity = it.toInt().coerceIn(84,100))) },
                    valueRange = 84f..100f, steps = 3)
                Text("Chuyển động")
                Tools {
                    listOf("Giảm","Chuẩn","Mở rộng").forEachIndexed { i, name ->
                        Tool(name, selected = a.motion == i) { AppPalette.save(a.copy(motion = i)) }
                    }
                }
                Text("Phản hồi rung khi sửa và điều khiển")
                Switch(a.haptic, { AppPalette.save(a.copy(haptic = it)) })
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Thông tin bản dựng",
                        color = AppPalette.PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    InfoRow("Phiên bản", "${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
                    InfoRow("Android thiết bị", "API ${Build.VERSION.SDK_INT} (${Build.MANUFACTURER} ${Build.MODEL})")
                    InfoRow("Lưu trữ", "Cục bộ trên máy (JSON có kiểm tra lỗi)")
                    InfoRow("Kết nối mạng", "Không yêu cầu quyền INTERNET")
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Quyền được khai báo",
                        color = AppPalette.PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Bullet("SYSTEM_ALERT_WINDOW: Hiển thị bảng điều khiển nổi theo yêu cầu.")
                    Bullet("FOREGROUND_SERVICE_SPECIAL_USE: Giữ bảng nổi không bị tắt đột ngột khi chuyển ứng dụng.")
                    Bullet("BIND_ACCESSIBILITY_SERVICE (canPerformGestures=true): Chỉ gửi cử chỉ do bạn cấu hình; không đọc cửa sổ hay lắng nghe sự kiện ứng dụng khác.")
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Hướng dẫn vivo X200s / OriginOS",
                        color = AppPalette.PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Bullet("Nếu OriginOS tự dừng bảng nổi ở nền, kiểm tra Cài đặt → Pin → mức tiêu thụ nền cho Rotation Macro.")
                    Bullet("Nếu dịch vụ Trợ năng hiện 'Đang bật' nhưng app báo chưa kết nối, hãy tắt rồi bật lại dịch vụ trong Cài đặt Trợ năng.")
                    Bullet("Ứng dụng KHÔNG bao giờ tự chạy lại chuỗi thao tác sau khi tắt màn hình, văng app, hoặc khởi động lại dịch vụ.")
                    Bullet("Dừng khẩn cấp: Bấm nút ■ trên bảng nổi hoặc nút 'Tắt bảng nổi' trên thanh thông báo.")
                    Bullet("Hiệu ứng nền mờ toàn cửa sổ đã được loại bỏ cố định để tránh lỗi mờ nền trên OriginOS.")
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Ranh giới an toàn & giới hạn đã biết",
                        color = AppPalette.PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Bullet("Không đọc bộ nhớ tiến trình, không chèn mã, không sửa tệp game.")
                    Bullet("Không chụp màn hình, không OCR, không đọc cây giao diện (UI tree).")
                    Bullet("Chưa cam kết tương thích hay an toàn tài khoản với bất kỳ trò chơi nào. Người dùng tự chịu trách nhiệm về điều khoản của bên thứ ba.")
                    Bullet("Lệnh dispatchGesture đơn lẻ đã gửi sang Android không có API hủy giữa chừng mà không tạo chạm giả; Stop sẽ chặn mọi bước tiếp theo.")
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = AppPalette.SecondaryText, fontSize = 13.sp)
        Text(value, color = AppPalette.PrimaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Bullet(text: String) {
    Text(
        text = "• $text",
        color = AppPalette.SecondaryText,
        fontSize = 12.sp,
        lineHeight = 18.sp
    )
}
