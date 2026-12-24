package com.artwidj.genshinmacro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AppPalette {
    val Background = Color(0xFF080D16)
    val SurfaceGlass = Color(0xCC172231)
    val Accent = Color(0xFF65E6D0)
    val Warning = Color(0xFFFFC17D)
    val Danger = Color(0xFFFF7D87)
    val Info = Color(0xFF8CBFC5)
    val PrimaryText = Color(0xFFF2F7FA)
    val SecondaryText = Color(0xFFADB9C8)
    val BorderGlass = Color(0x2EFFFFFF)
}

private val AppColors = darkColorScheme(
    primary = AppPalette.Accent,
    onPrimary = Color(0xFF06201D),
    secondary = AppPalette.Info,
    onSecondary = Color(0xFF0A1C22),
    background = AppPalette.Background,
    onBackground = AppPalette.PrimaryText,
    surface = AppPalette.SurfaceGlass,
    onSurface = AppPalette.PrimaryText,
    surfaceVariant = Color(0xFF202C3B),
    onSurfaceVariant = AppPalette.SecondaryText,
    error = AppPalette.Danger,
    outline = Color(0xFF465464)
)

@Composable
fun GenshinMacroTheme(content: @Composable () -> Unit) {
    val base = MaterialTheme.typography
    MaterialTheme(
        colorScheme = AppColors,
        typography = base.copy(
            headlineLarge = base.headlineLarge.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.45).sp
            ),
            headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Medium),
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Medium),
            titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Medium),
            bodyLarge = base.bodyLarge.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                lineHeight = 23.sp
            ),
            bodyMedium = base.bodyMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                lineHeight = 20.sp
            )
        ),
        content = content
    )
}
