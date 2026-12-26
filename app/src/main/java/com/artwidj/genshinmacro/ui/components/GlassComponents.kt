package com.artwidj.genshinmacro.ui.components

import androidx.compose.foundation.layout.heightIn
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(AppPalette.Background, AppPalette.Background)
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
                        listOf(AppPalette.Accent, AppPalette.Accent.copy(0f))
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
            .shadow(AppPalette.elevation, RoundedCornerShape(AppPalette.radius), ambientColor = AppPalette.Accent.copy(alpha = 0.045f))
            .clip(RoundedCornerShape(AppPalette.radius))
            .background(
                Brush.linearGradient(
                    listOf(AppPalette.SurfaceGlass, AppPalette.SurfaceGlass.copy(alpha = AppPalette.style.opacity / 110f))
                )
            )
            .border(1.dp, AppPalette.BorderGlass, RoundedCornerShape(AppPalette.radius))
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
    androidx.compose.material3.Button(onClick, modifier.heightIn(min = 50.dp), enabled,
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
