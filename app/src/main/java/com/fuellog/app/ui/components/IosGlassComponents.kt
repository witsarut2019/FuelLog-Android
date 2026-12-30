package com.fuellog.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Apple iOS 26 "Liquid Glass" Design System Primitives:
 * - Ambient mesh-gradient backdrop so frosted translucent surfaces refract subtle depth
 * - Specular rim-lit glass cards, pills, and floating dock surfaces
 */
@Composable
fun isGlassDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun iosGlassFillBrush(isDark: Boolean = isGlassDarkTheme()): Brush {
    return if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF23304A).copy(alpha = 0.68f),
                Color(0xFF141C2E).copy(alpha = 0.56f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.82f),
                Color(0xFFF4F8FF).copy(alpha = 0.62f)
            )
        )
    }
}

@Composable
fun iosGlassRimBrush(isDark: Boolean = isGlassDarkTheme()): Brush {
    return if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.08f),
                Color(0xFF60A5FA).copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.45f),
                Color(0xFF93C5FD).copy(alpha = 0.35f)
            )
        )
    }
}

@Composable
fun iosGlassBorderStroke(isDark: Boolean = isGlassDarkTheme()): BorderStroke {
    return BorderStroke(
        width = 1.dp,
        brush = iosGlassRimBrush(isDark)
    )
}

/**
 * Full-screen iOS Liquid Glass ambient light-orb mesh backdrop.
 * Renders soft pastel radial glows in Light Mode and deep aurora glows in Dark Mode.
 */
@Composable
fun IosGlassBackdrop(
    modifier: Modifier = Modifier,
    isDark: Boolean = isGlassDarkTheme(),
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Base vertical canvas
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF060B17), Color(0xFF0B1325), Color(0xFF060913))
                    } else {
                        listOf(Color(0xFFEAF2FF), Color(0xFFF3F6FC), Color(0xFFEDF3FA))
                    }
                )
            )

            // Top-left sapphire / sky ambient orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF0A84FF).copy(alpha = 0.28f), Color.Transparent)
                    } else {
                        listOf(Color(0xFF60A5FA).copy(alpha = 0.32f), Color.Transparent)
                    },
                    center = Offset(w * 0.12f, h * 0.08f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.12f, h * 0.08f)
            )

            // Mid-right mint/cyan ambient orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF30D158).copy(alpha = 0.18f), Color.Transparent)
                    } else {
                        listOf(Color(0xFF38BDF8).copy(alpha = 0.24f), Color.Transparent)
                    },
                    center = Offset(w * 0.92f, h * 0.34f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.92f, h * 0.34f)
            )

            // Bottom-left indigo/violet ambient orb (shines through the floating glass dock!)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF5E5CE6).copy(alpha = 0.24f), Color.Transparent)
                    } else {
                        listOf(Color(0xFFA78BFA).copy(alpha = 0.24f), Color.Transparent)
                    },
                    center = Offset(w * 0.25f, h * 0.90f),
                    radius = w * 0.80f
                ),
                radius = w * 0.80f,
                center = Offset(w * 0.25f, h * 0.90f)
            )
        }
        content()
    }
}

/**
 * Translucent iOS Liquid Glass card with specular gradient fill and luminous rim border.
 */
@Composable
fun IosGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    shadowElevation: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isGlassDarkTheme()
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF1E3A8A).copy(alpha = 0.10f)
    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(iosGlassFillBrush(isDark))
            .border(width = 1.dp, brush = iosGlassRimBrush(isDark), shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

/**
 * Compact frosted glass pill for quick actions, tool chips, and header controls.
 */
@Composable
fun IosGlassPill(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isGlassDarkTheme()
    val fillBrush = if (accentTint != null) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    accentTint.copy(alpha = 0.24f),
                    Color(0xFF1B2438).copy(alpha = 0.72f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.88f),
                    accentTint.copy(alpha = 0.10f)
                )
            }
        )
    } else {
        iosGlassFillBrush(isDark)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = iosGlassRimBrush(isDark), shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}
