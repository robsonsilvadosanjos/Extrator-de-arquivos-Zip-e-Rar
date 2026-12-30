package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = compositionLocalOf { false }

/**
 * Adaptive frosted-glass backdrop that renders an airy pearl-mint/amber mesh in light mode
 * and a deep obsidian emerald/amber aurora mesh in dark mode, so every translucent glass
 * surface across the app visibly refracts soft ambient color.
 */
@Composable
fun FrostedGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val baseBrush = if (isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF091015),
                        Color(0xFF0F1821),
                        Color(0xFF151412)
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFEAF4EC),
                        Color(0xFFF3F6FA),
                        Color(0xFFFFF1E5)
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            }
            drawRect(brush = baseBrush)

            // Top-left Leaf Green ambient orb
            val greenCenter = Offset(w * 0.14f, h * 0.10f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0xFF7CB82A).copy(alpha = 0.28f)
                        else Color(0xFF7CC421).copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = greenCenter,
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = greenCenter
            )

            // Mid-right Tangerine Orange ambient orb
            val orangeCenter = Offset(w * 0.90f, h * 0.36f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0xFFFF8F2B).copy(alpha = 0.24f)
                        else Color(0xFFFF8E24).copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    center = orangeCenter,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = orangeCenter
            )

            // Lower-left cool teal depth orb
            val tealCenter = Offset(w * 0.18f, h * 0.74f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0xFF0EA5E9).copy(alpha = 0.16f)
                        else Color(0xFF38BDF8).copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = tealCenter,
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = tealCenter
            )

            // Bottom-right soft green-gold glow
            val bottomCenter = Offset(w * 0.80f, h * 0.92f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0xFF669E18).copy(alpha = 0.20f)
                        else Color(0xFF9CD43A).copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = bottomCenter,
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = bottomCenter
            )
        }
        content()
    }
}

@Composable
fun glassFillBrush(
    accent: Color? = null,
    emphasized: Boolean = false
): Brush {
    val isDark = LocalIsDarkTheme.current
    val baseStart = if (isDark) {
        if (emphasized) Color(0xFF283342).copy(alpha = 0.72f) else Color(0xFF1F2834).copy(alpha = 0.60f)
    } else {
        if (emphasized) Color.White.copy(alpha = 0.76f) else Color.White.copy(alpha = 0.66f)
    }
    val baseEnd = if (isDark) {
        if (emphasized) Color(0xFF181F29).copy(alpha = 0.56f) else Color(0xFF141A22).copy(alpha = 0.44f)
    } else {
        if (emphasized) Color.White.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.40f)
    }

    val startColor = if (accent != null) {
        val ratio = if (isDark) {
            if (emphasized) 0.24f else 0.14f
        } else {
            if (emphasized) 0.16f else 0.09f
        }
        lerp(baseStart, accent.copy(alpha = baseStart.alpha), ratio)
    } else {
        baseStart
    }

    val endColor = if (accent != null) {
        val ratio = if (isDark) {
            if (emphasized) 0.14f else 0.07f
        } else {
            if (emphasized) 0.08f else 0.04f
        }
        lerp(baseEnd, accent.copy(alpha = baseEnd.alpha), ratio)
    } else {
        baseEnd
    }

    return Brush.linearGradient(colors = listOf(startColor, endColor))
}

@Composable
fun glassBorderBrush(
    accent: Color? = null,
    emphasized: Boolean = false
): Brush {
    val isDark = LocalIsDarkTheme.current
    val topLeft = when {
        accent != null && emphasized -> accent.copy(alpha = if (isDark) 0.72f else 0.62f)
        accent != null -> accent.copy(alpha = if (isDark) 0.45f else 0.42f)
        isDark -> Color.White.copy(alpha = 0.26f)
        else -> Color.White.copy(alpha = 0.92f)
    }
    val bottomRight = when {
        accent != null && emphasized -> accent.copy(alpha = if (isDark) 0.30f else 0.24f)
        accent != null -> accent.copy(alpha = if (isDark) 0.16f else 0.16f)
        isDark -> Color.White.copy(alpha = 0.07f)
        else -> Color(0xFF94A3B8).copy(alpha = 0.28f)
    }
    return Brush.linearGradient(colors = listOf(topLeft, bottomRight))
}

@Composable
fun glassDialogColor(): Color {
    val isDark = LocalIsDarkTheme.current
    return if (isDark) Color(0xFF1A222D).copy(alpha = 0.90f) else Color(0xFFFDFEFE).copy(alpha = 0.88f)
}

@Composable
fun glassBarBrush(): Brush {
    val isDark = LocalIsDarkTheme.current
    return Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color(0xFF161E28).copy(alpha = 0.72f),
                Color(0xFF121821).copy(alpha = 0.56f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.72f),
                Color.White.copy(alpha = 0.52f)
            )
        }
    )
}

@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(16.dp),
    accent: Color? = null,
    emphasized: Boolean = false,
    borderWidth: Dp = if (emphasized) 1.35.dp else 1.dp
): Modifier {
    val isDark = LocalIsDarkTheme.current
    val fill = glassFillBrush(accent = accent, emphasized = emphasized)
    val rim = glassBorderBrush(accent = accent, emphasized = emphasized)
    val sheenColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.55f)
    return this
        .clip(shape)
        .background(brush = fill, shape = shape)
        .drawWithContent {
            drawContent()
            // Subtle specular top glass sheen
            val sheenHeight = (size.height * 0.36f).coerceAtMost(26.dp.toPx())
            if (sheenHeight > 1f && size.width > 4f) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(sheenColor, Color.Transparent),
                        startY = 0f,
                        endY = sheenHeight
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, sheenHeight),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
            }
        }
        .border(width = borderWidth, brush = rim, shape = shape)
}
