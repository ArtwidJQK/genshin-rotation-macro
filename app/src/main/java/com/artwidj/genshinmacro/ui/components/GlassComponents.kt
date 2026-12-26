package com.artwidj.genshinmacro.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.sin
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artwidj.genshinmacro.ui.theme.AppPalette

@Composable
fun AmbientBackground(
    glowAlpha: Float = 0.11f,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = AppPalette.dark
    val accent = AppPalette.Accent
    val animated = AppPalette.style.duration > 0
    val phase = if (animated) {
        rememberInfiniteTransition(label = "Ocean current").animateFloat(
            0f, (2 * Math.PI).toFloat(),
            infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "Tide"
        )
    } else null
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
        if (dark) listOf(Color(0xFF07182B), Color(0xFF133E5B), Color(0xFF061729))
        else listOf(Color(0xFFF5FCFF), Color(0xFFCDE7F7), Color(0xFFEAF6FD))
    ))) {
        Canvas(Modifier.fillMaxSize()) {
            val t = phase?.value ?: 0f
            val w = size.width
            val h = size.height
            val glow = Offset(w * (.67f + .12f * sin(t)), h * (.18f + .06f * sin(t + 1f)))
            drawCircle(Brush.radialGradient(listOf(accent.copy(glowAlpha * 2.2f), Color.Transparent),
                center = glow, radius = w * .72f), w * .72f, glow)
            val lower = Offset(w * (.24f + .10f * sin(t + 2f)), h * .80f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF2A9CB6).copy(if (dark) .20f else .12f), Color.Transparent),
                center = lower, radius = w * .72f), w * .72f, lower)
            // Atmospheric horizon: three translucent, offset mountain silhouettes and sea-light layers.
            // Their minute differential movement creates depth without a 3D renderer or screen blur.
            repeat(3) { layer ->
                val peak = Path()
                val horizon = h * (.62f + layer * .035f)
                peak.moveTo(0f, h)
                for (i in 0..48) {
                    val u = i / 48f
                    val ridge = sin(u * (6.5f + layer * 1.7f) + layer * 2f + .08f * sin(t)) *
                        (.033f + layer * .015f) + sin(u * 15f + layer) * .012f
                    peak.lineTo(u * w, horizon + ridge * h)
                }
                peak.lineTo(w, h)
                peak.close()
                val near = if (dark) Color(0xFF071C32) else Color(0xFF4786A8)
                drawPath(peak, Brush.verticalGradient(
                    listOf(near.copy(.07f + layer * .045f), Color.Transparent),
                    startY = horizon - h * .10f, endY = h
                ))
            }
            val tideY = h * .76f
            drawLine(accent.copy(.10f), Offset(0f, tideY), Offset(w, tideY), strokeWidth = 1.dp.toPx())
            // Soft virtual drizzle/ripples. Less visible in light mode, never layered over game content.
            repeat(15) { i ->
                val u = ((i * 29) % 97) / 97f
                val v = if (animated) (((i * 13) % 89) / 89f + t / (2 * Math.PI).toFloat()) % 1f
                    else ((i * 13) % 89) / 89f
                val at = Offset(w * u, h * v)
                val fade = sin(v * Math.PI.toFloat()).coerceIn(0f, 1f)
                drawLine(accent.copy(fade * if (dark) .065f else .045f), at,
                    at + Offset(-4.dp.toPx(), 14.dp.toPx()), strokeWidth = .8.dp.toPx())
            }
            // Thin, offset caustic curves suggest light refracted across water, without expensive blur.
            repeat(5) { i ->
                val path = Path()
                for (x in 0..40) {
                    val u = x / 40f
                    val y = h * (.23f + i * .145f) + sin(u * 6.2f + t + i * .65f) * h * .034f
                    if (x == 0) path.moveTo(0f, y) else path.lineTo(w * u, y)
                }
                drawPath(path, accent.copy(if (dark) .055f else .10f), style = Stroke(1.2.dp.toPx()))
            }
            // Atmospheric drifting mist droplets. Fixed seed positions, motion can be disabled.
            repeat(24) { i ->
                val x = w * (((i * 73) % 101) / 101f + .012f * sin(t + i))
                val y = h * (((i * 41) % 97) / 97f + .016f * sin(t * 2f + i))
                drawCircle(accent.copy(if (dark) .12f else .18f), (1f + (i % 3) * .45f).dp.toPx(), Offset(x, y))
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    contentPadding: Int = 18,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .shadow(AppPalette.elevation, RoundedCornerShape(AppPalette.radius), ambientColor = AppPalette.Accent.copy(alpha = 0.045f))
            .clip(RoundedCornerShape(AppPalette.radius))
            .background(
                Brush.linearGradient(
                    listOf(androidx.compose.ui.graphics.lerp(AppPalette.SurfaceGlass, AppPalette.Accent, .10f), AppPalette.SurfaceGlass.copy(alpha = AppPalette.style.opacity / 115f), AppPalette.SurfaceGlass)
                )
            )
            .border(1.dp, Brush.linearGradient(listOf(AppPalette.Accent.copy(.48f), AppPalette.BorderGlass, AppPalette.Accent.copy(.08f))), RoundedCornerShape(AppPalette.radius))
            .padding(contentPadding.dp),
        content = content
    )
}

@Composable
fun GlassPill(
    text: String,
    tint: Color,
    horizontalPadding: Int = 12,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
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

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(48.dp).semantics { contentDescription = "Trở lại" }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, AppPalette.BorderGlass, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Text("‹", color = AppPalette.PrimaryText, fontSize = 24.sp, lineHeight = 24.sp)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AppPalette.PrimaryText,
                fontSize = if (onBack == null) 26.sp else 20.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = AppPalette.SecondaryText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true
) {
    val color = when {
        danger -> AppPalette.Danger
        highlighted -> AppPalette.Accent
        else -> AppPalette.SurfaceGlass
    }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && AppPalette.style.duration > 0) .97f else 1f,
        tween(AppPalette.style.duration), label = "Glass press")
    androidx.compose.material3.Button(onClick, modifier.heightIn(min = 50.dp).graphicsLayer { scaleX = scale; scaleY = scale }, enabled,
        interactionSource = interactions,
        shape = RoundedCornerShape(15.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = color,
            contentColor = if (danger || highlighted) AppPalette.Background else AppPalette.PrimaryText)) {
        Text(text)
    }
}

@Composable
fun GlassRowButton(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    badgeTint: Color = AppPalette.Accent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, AppPalette.BorderGlass, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = AppPalette.PrimaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = AppPalette.SecondaryText,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (badge != null) {
            GlassPill(text = badge, tint = badgeTint, horizontalPadding = 10)
        }
        Text("›", color = AppPalette.SecondaryText, fontSize = 23.sp, lineHeight = 23.sp)
    }
}
