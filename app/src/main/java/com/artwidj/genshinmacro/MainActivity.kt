package com.artwidj.genshinmacro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF080D16)
private val SurfaceGlass = Color(0xCC172231)
private val Accent = Color(0xFF65E6D0)
private val PrimaryText = Color(0xFFF2F7FA)
private val SecondaryText = Color(0xFFADB9C8)
private val BorderGlass = Color(0x2EFFFFFF)

private val AppColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF06201D),
    secondary = Color(0xFF8CBFC5),
    onSecondary = Color(0xFF0A1C22),
    background = Background,
    onBackground = PrimaryText,
    surface = SurfaceGlass,
    onSurface = PrimaryText,
    surfaceVariant = Color(0xFF202C3B),
    onSurfaceVariant = SecondaryText,
    outline = Color(0xFF465464)
)

class MainActivity : ComponentActivity() {
    private var overlayPermissionGranted by mutableStateOf(false)
    private var overlayRunning by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overlayPermissionGranted = Settings.canDrawOverlays(this)
        overlayRunning = OverlayService.isRunning

        setContent {
            MaterialTheme(
                colorScheme = AppColors,
                typography = MaterialTheme.typography.copy(
                    headlineLarge = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.45).sp
                    ),
                    headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                    titleLarge = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    titleMedium = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    bodyLarge = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 23.sp
                    ),
                    bodyMedium = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 20.sp
                    )
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Background) {
                    DashboardScreen(
                        overlayPermissionGranted = overlayPermissionGranted,
                        overlayRunning = overlayRunning,
                        onPermissionClick = { openOverlaySettings() },
                        onToggleOverlay = { toggleOverlay() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        overlayPermissionGranted = Settings.canDrawOverlays(this)
        overlayRunning = OverlayService.isRunning
    }

    private fun openOverlaySettings() {
        startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
        )
    }

    private fun toggleOverlay() {
        if (overlayRunning || OverlayService.isRunning) {
            stopService(Intent(this, OverlayService::class.java))
            overlayRunning = false
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            overlayPermissionGranted = false
            openOverlaySettings()
            return
        }

        try {
            startForegroundService(Intent(this, OverlayService::class.java))
            overlayRunning = true
        } catch (_: Exception) {
            overlayRunning = OverlayService.isRunning
        }
    }
}

@Composable
private fun DashboardScreen(
    overlayPermissionGranted: Boolean,
    overlayRunning: Boolean,
    onPermissionClick: () -> Unit,
    onToggleOverlay: () -> Unit
) {
    val glowAlpha by animateFloatAsState(
        targetValue = if (overlayRunning) 0.20f else 0.09f,
        label = "ambient-glow"
    )
    val accent by animateColorAsState(
        targetValue = if (overlayRunning) Accent else Color(0xFF7E91A5),
        label = "status-accent"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF101A2A), Background, Color(0xFF0B111D))
                )
            )
    ) {
        Box(
            Modifier
                .size(300.dp)
                .align(Alignment.TopEnd)
                .alpha(glowAlpha)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF36B9C8), Color(0x0036B9C8))
                    ),
                    CircleShape
                )
        )
        Box(
            Modifier
                .size(260.dp)
                .align(Alignment.BottomStart)
                .alpha(0.08f)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF6A63C8), Color(0x006A63C8))
                    ),
                    CircleShape
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Rotation Macro",
                    color = PrimaryText,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.6).sp
                )
                GlassPill(text = "P1", tint = Accent, horizontalPadding = 14)
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 22
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(17.dp)) {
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
                            color = SecondaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.05.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        if (overlayRunning) "Đang hiển thị" else "Sẵn sàng",
                        color = PrimaryText,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.7).sp
                    )

                    Text(
                        if (overlayRunning) {
                            "Bảng điều khiển nổi đang nằm trên màn hình."
                        } else if (overlayPermissionGranted) {
                            "Bật bảng nổi khi bạn cần truy cập nhanh."
                        } else {
                            "Cấp quyền hiển thị để sử dụng bảng nổi."
                        },
                        color = SecondaryText,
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
                                ambientColor = Accent.copy(alpha = 0.22f),
                                spotColor = Accent.copy(alpha = 0.22f)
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

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 18
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Quyền hiển thị",
                            color = PrimaryText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        GlassPill(
                            text = if (overlayPermissionGranted) "ĐÃ CẤP" else "CHƯA CẤP",
                            tint = if (overlayPermissionGranted) Accent else Color(0xFFFFC17D),
                            horizontalPadding = 12
                        )
                    }

                    Text(
                        if (overlayPermissionGranted) {
                            "Ứng dụng được phép hiển thị bảng nổi."
                        } else {
                            "Cần cấp quyền trong Cài đặt Android để bật bảng nổi."
                        },
                        color = SecondaryText,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.045f))
                            .border(1.dp, BorderGlass, RoundedCornerShape(16.dp))
                            .clickable(onClick = onPermissionClick)
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (overlayPermissionGranted) "Mở cài đặt quyền" else "Cấp quyền hiển thị",
                            color = PrimaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.weight(1f))
                        Text("›", color = SecondaryText, fontSize = 25.sp, lineHeight = 25.sp)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color.White.copy(alpha = 0.035f))
                    .border(1.dp, BorderGlass, RoundedCornerShape(15.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Accent))
                Text(
                    "P1 · Giao diện & bảng nổi",
                    color = SecondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.weight(1f))
                Text("P2 tiếp theo", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
            }

            Text(
                "Bản thử nghiệm · Chưa có thao tác tự động trong trò chơi.",
                color = SecondaryText.copy(alpha = 0.78f),
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    contentPadding: Int,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .shadow(18.dp, RoundedCornerShape(27.dp), ambientColor = Accent.copy(alpha = 0.045f))
            .clip(RoundedCornerShape(27.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xD91F2D3D), Color(0xCC141F2D), Color(0xD91C2938))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(27.dp))
            .padding(contentPadding.dp),
        content = { content() }
    )
}

@Composable
private fun GlassPill(text: String, tint: Color, horizontalPadding: Int) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.34f), CircleShape)
            .padding(horizontal = horizontalPadding.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
        Text(
            text = text,
            color = tint,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}
