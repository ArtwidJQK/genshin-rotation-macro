package com.artwidj.genshinmacro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF172638)
private val MutedInk = Color(0xFF647487)
private val Sky = Color(0xFF4B9BC4)
private val Mint = Color(0xFF70B8A5)
private val PaleBlue = Color(0xFFE8F2F7)
private val PaleMint = Color(0xFFEAF5F0)
private val WarmWhite = Color(0xFFF5F7F8)

private val AppColors = lightColorScheme(
    primary = Color(0xFF347FA8),
    onPrimary = Color.White,
    secondary = Color(0xFF4C9C8A),
    onSecondary = Color.White,
    background = WarmWhite,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = PaleBlue,
    onSurfaceVariant = Color(0xFF385268),
    outline = Color(0xFFD4E0E7)
)

class MainActivity : ComponentActivity() {
    private var overlayPermissionGranted by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overlayPermissionGranted = Settings.canDrawOverlays(this)

        setContent {
            MaterialTheme(
                colorScheme = AppColors,
                typography = MaterialTheme.typography.copy(
                    headlineLarge = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp
                    ),
                    headlineMedium = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold
                    ),
                    titleLarge = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    titleMedium = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    bodyLarge = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 23.sp
                    ),
                    bodyMedium = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = WarmWhite) {
                    P1HomeScreen(
                        overlayPermissionGranted = overlayPermissionGranted,
                        onRequestPermission = { openOverlaySettings() },
                        onPrimaryAction = {
                            if (Settings.canDrawOverlays(this)) {
                                startOverlay()
                            } else {
                                overlayPermissionGranted = false
                                openOverlaySettings()
                            }
                        },
                        onStopOverlay = { stopService(Intent(this, OverlayService::class.java)) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        overlayPermissionGranted = Settings.canDrawOverlays(this)
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            overlayPermissionGranted = false
            openOverlaySettings()
            return
        }

        try {
            startForegroundService(Intent(this, OverlayService::class.java))
        } catch (_: Exception) {
            // Keep the screen usable if Android or the device vendor rejects startup.
        }
    }
}

@Composable
private fun P1HomeScreen(
    overlayPermissionGranted: Boolean,
    onRequestPermission: () -> Unit,
    onPrimaryAction: () -> Unit,
    onStopOverlay: () -> Unit
) {
    val statusScale by animateFloatAsState(
        targetValue = if (overlayPermissionGranted) 1f else 0.985f,
        label = "permission-status"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFEAF3F7), WarmWhite, Color(0xFFF0F5F2))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "ROTATION MACRO",
                        color = MutedInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp
                    )
                    Text(
                        "Bảng điều khiển",
                        color = Ink,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF77B7C9), Color(0xFF78BCA8)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("G", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF24465D), Color(0xFF347D91), Color(0xFF5B9F9A))
                        )
                    )
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFB9E7D8)))
                    Text(
                        "GIAI ĐOẠN P1 · BẢNG NỔI",
                        color = Color(0xFFD8EEF0),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                }
                Text(
                    "Gọn gàng trên màn hình.\nSẵn sàng khi bạn cần.",
                    color = Color.White,
                    fontSize = 23.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Điều khiển nổi có thể di chuyển giữa các ứng dụng. Tính năng tự động chạm chưa được triển khai.",
                    color = Color(0xFFE0EFF0),
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoPill("THIẾT KẾ NHẸ")
                    InfoPill("CHƯA TỰ ĐỘNG HÓA")
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .scaleCompat(statusScale),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFDCE7EB)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quyền hiển thị trên ứng dụng khác", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        StatusPill(overlayPermissionGranted)
                    }
                    Text(
                        if (overlayPermissionGranted) {
                            "Đã cấp quyền. Bạn có thể bật bảng điều khiển nổi."
                        } else {
                            "Chưa cấp quyền. Android cần quyền này để hiển thị bảng nổi trên ứng dụng khác."
                        },
                        color = MutedInk,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                    OutlinedButton(
                        onClick = onRequestPermission,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFFB9D0DC))
                    ) {
                        Text(
                            if (overlayPermissionGranted) "Kiểm tra quyền trong Cài đặt" else "Mở Cài đặt để cấp quyền",
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (overlayPermissionGranted) Color(0xFF347FA8) else Color(0xFF4D948D)
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
            ) {
                Text(
                    if (overlayPermissionGranted) "Bật bảng điều khiển nổi" else "Cấp quyền để bật bảng nổi",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onStopOverlay,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFD5E0E5))
            ) {
                Text("Tắt bảng điều khiển nổi", color = Color(0xFF536779), fontWeight = FontWeight.Medium)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = PaleMint)
            ) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Lộ trình hiện tại", color = Color(0xFF326E62), fontWeight = FontWeight.SemiBold)
                    Text(
                        "Hoàn thiện giao diện và trải nghiệm sử dụng trước. Sau đó tiếp tục kiểm thử P1, rồi mới chuyển sang bộ kiểm thử thao tác ở P2.",
                        color = Color(0xFF54756E),
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            Text(
                "Bản thử nghiệm · Chưa thực hiện thao tác chạm hoặc giữ trong trò chơi.",
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                color = MutedInk.copy(alpha = 0.8f),
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun InfoPill(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.15f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
    }
}

@Composable
private fun StatusPill(granted: Boolean) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (granted) PaleMint else Color(0xFFFFF2E4))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            if (granted) "ĐÃ CẤP" else "CHƯA CẤP",
            color = if (granted) Color(0xFF347A68) else Color(0xFF9A6A35),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun Modifier.scaleCompat(scale: Float): Modifier = this.then(
    Modifier.alpha(scale)
)
