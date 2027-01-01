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
                Color(0xFF172133).copy(alpha = 0.86f),
                Color(0xFF0F1726).copy(alpha = 0.78f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                Color(0xFFF8FAFC).copy(alpha = 0.82f)
            )
        )
    }
}

@Composable
fun iosGlassRimBrush(isDark: Boolean = isGlassDarkTheme()): Brush {
    return if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.06f),
                Color(0xFF94A3B8).copy(alpha = 0.10f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color(0xFFCBD5E1).copy(alpha = 0.65f),
                Color(0xFFE2E8F0).copy(alpha = 0.75f)
            )
        )
    }
}

@Composable
fun iosGlassBorderStroke(isDark: Boolean = isGlassDarkTheme()): BorderStroke {
    return BorderStroke(
        width = 0.85.dp,
        brush = iosGlassRimBrush(isDark)
    )
}

/**
 * Architectural Enterprise Liquid Glass backdrop:
 * Ultra-subtle cool-slate mist in Light Mode and obsidian-titanium depth in Dark Mode (zero neon clutter).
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

            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF070B12), Color(0xFF0B111D), Color(0xFF070A10))
                    } else {
                        listOf(Color(0xFFF2F5F9), Color(0xFFF6F8FB), Color(0xFFF0F4F8))
                    }
                )
            )

            // Subtle architectural top-left cobalt-slate light wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF1E3A5F).copy(alpha = 0.24f), Color.Transparent)
                    } else {
                        listOf(Color(0xFF94B4D8).copy(alpha = 0.16f), Color.Transparent)
                    },
                    center = Offset(w * 0.15f, h * 0.06f),
                    radius = w * 0.90f
                ),
                radius = w * 0.90f,
                center = Offset(w * 0.15f, h * 0.06f)
            )

            // Subtle bottom-right titanium sheen behind floating dock
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF1E293B).copy(alpha = 0.28f), Color.Transparent)
                    } else {
                        listOf(Color(0xFFCBD5E1).copy(alpha = 0.22f), Color.Transparent)
                    },
                    center = Offset(w * 0.85f, h * 0.92f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.85f, h * 0.92f)
            )
        }
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onBackground
        ) {
            content()
        }
    }
}

/**
 * Enterprise Liquid Glass card with crisp specular rim and restrained architectural shadow.
 */
@Composable
fun IosGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    shadowElevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isGlassDarkTheme()
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.50f) else Color(0xFF0F172A).copy(alpha = 0.07f)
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
            .border(width = 0.85.dp, brush = iosGlassRimBrush(isDark), shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
        }
    }
}

/**
 * Restrained Enterprise frosted glass pill for header controls & navigation chips.
 */
@Composable
fun IosGlassPill(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isGlassDarkTheme()
    val fillBrush = if (accentTint != null) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color(0xFF172133).copy(alpha = 0.90f),
                    Color(0xFF111927).copy(alpha = 0.82f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color(0xFFF8FAFC).copy(alpha = 0.86f)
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
            .border(width = 0.85.dp, brush = iosGlassRimBrush(isDark), shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
        }
    }
}

/**
 * High-opacity (98%) Enterprise Liquid Glass Modal surface for Dialogs & Popups.
 * Eliminates background text bleed-through while preserving specular glass rim & elevation.
 */
@Composable
fun IosGlassModalCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    shadowElevation: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isGlassDarkTheme()
    val modalFill = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF131C2B).copy(alpha = 0.98f),
                Color(0xFF0D1420).copy(alpha = 0.98f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF).copy(alpha = 0.98f),
                Color(0xFFF6F9FC).copy(alpha = 0.98f)
            )
        )
    }
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.65f) else Color(0xFF0F172A).copy(alpha = 0.16f)

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(modalFill)
            .border(width = 0.9.dp, brush = iosGlassRimBrush(isDark), shape = shape)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
        }
    }
}
