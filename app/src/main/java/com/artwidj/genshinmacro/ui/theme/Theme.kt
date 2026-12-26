package com.artwidj.genshinmacro.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

data class Appearance(
    val theme: Int = 0,
    val accent: Int = 0,
    val opacity: Int = 92,
    val motion: Int = 1,
    val haptic: Boolean = true,
) {
    val duration
        get() = listOf(0, 160, 250)[motion]
}

object AppPalette {
    private lateinit var prefs: android.content.SharedPreferences
    var style by mutableStateOf(Appearance())
        private set

    private var night by mutableStateOf(true)

    fun init(c: Context) {
        prefs = c.getSharedPreferences("appearance", Context.MODE_PRIVATE)
        refresh(c.resources.configuration)
        style =
            Appearance(
                prefs.getInt("theme", 0).coerceIn(0, 2),
                prefs.getInt("accent", 0).coerceIn(0, 2),
                prefs.getInt("opacity", 92).coerceIn(84, 100),
                prefs.getInt("motion", 1).coerceIn(0, 2),
                prefs.getBoolean("haptic", true),
            )
    }

    fun refresh(config: Configuration) {
        night =
            config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    fun save(next: Appearance) {
        style = next
        prefs
            .edit()
            .putInt("theme", next.theme)
            .putInt("accent", next.accent)
            .putInt("opacity", next.opacity)
            .putInt("motion", next.motion)
            .putBoolean("haptic", next.haptic)
            .apply()
    }

    val dark
        get() = style.theme == 0 || (style.theme == 2 && night)

    val Background
        get() = if (dark) Color(0xFF0C111B) else Color(0xFFF0F4FA)

    val SurfaceGlass
        get() = (if (dark) Color(0xFF1B2636) else Color.White).copy(style.opacity / 100f)

    val Accent
        get() =
            if (dark) listOf(Color(0xFFA7D8F6), Color(0xFF9CDEDA), Color(0xFFCEC1F7))[style.accent]
            else listOf(Color(0xFF175979), Color(0xFF09645F), Color(0xFF60478D))[style.accent]

    val Warning
        get() = if (dark) Color(0xFFFFCB94) else Color(0xFF874708)

    val Danger
        get() = if (dark) Color(0xFFFFA3AB) else Color(0xFF982C44)

    val Info
        get() = Accent

    val PrimaryText
        get() = if (dark) Color(0xFFF1F5FC) else Color(0xFF152438)

    val SecondaryText
        get() = if (dark) Color(0xFFB2BED0) else Color(0xFF425570)

    val BorderGlass
        get() = PrimaryText.copy(.14f)

    val radius = 22.dp
    val spacing = 16.dp
    val elevation = 8.dp
}

@Composable
fun GenshinMacroTheme(content: @Composable () -> Unit) =
    with(AppPalette) {
        val base = if (dark) darkColorScheme() else lightColorScheme()
        val type = MaterialTheme.typography
        MaterialTheme(
            colorScheme =
                base.copy(
                    primary = Accent,
                    onPrimary = Background,
                    secondary = Accent,
                    secondaryContainer = Accent.copy(.18f),
                    onSecondaryContainer = Accent,
                    background = Background,
                    onBackground = PrimaryText,
                    surface = SurfaceGlass,
                    onSurface = PrimaryText,
                    onSurfaceVariant = SecondaryText,
                    outlineVariant = BorderGlass,
                    error = Danger,
                ),
            shapes = Shapes(large = RoundedCornerShape(radius), small = RoundedCornerShape(12.dp)),
            typography =
                type.copy(
                    headlineMedium =
                        type.headlineMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-.6).sp,
                        ),
                    titleLarge =
                        type.titleLarge.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-.3).sp,
                        ),
                    labelMedium = type.labelMedium.copy(letterSpacing = .5.sp),
                ),
            content = content,
        )
    }
