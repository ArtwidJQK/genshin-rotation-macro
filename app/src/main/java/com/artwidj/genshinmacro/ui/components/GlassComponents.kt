package com.artwidj.genshinmacro.ui.components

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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF101A2A), AppPalette.Background, Color(0xFF0B111D))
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
            .shadow(18.dp, RoundedCornerShape(27.dp), ambientColor = AppPalette.Accent.copy(alpha = 0.045f))
            .clip(RoundedCornerShape(27.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xD91F2D3D), Color(0xCC141F2D), Color(0xD91C2938))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(27.dp))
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
                    .size(40.dp)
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
    val gradient = when {
        !enabled -> listOf(Color(0xFF1D2733), Color(0xFF23303E))
        danger -> listOf(Color(0xFF7A2D37), Color(0xFF963844))
        highlighted -> listOf(Color(0xFF155F59), Color(0xFF1C796F))
        else -> listOf(Color(0xFF263747), Color(0xFF34495B))
    }
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(CircleShape)
            .background(Brush.horizontalGradient(gradient))
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.16f else 0.08f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) Color.White else AppPalette.SecondaryText.copy(alpha = 0.6f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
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
