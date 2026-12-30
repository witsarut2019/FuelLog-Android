package com.fuellog.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// iOS Human Interface Minimalist Palette (Apple System Grouped Light & OLED Dark)
val MinimalTealPrimary = Color(0xFF007AFF)      // iOS System Blue
val MinimalOnPrimary = Color(0xFFFFFFFF)
val MinimalTealContainer = Color(0xFFE5F1FF)
val MinimalOnTealContainer = Color(0xFF003B7A)

val MinimalAmberSecondary = Color(0xFFFF9500)   // iOS System Orange
val MinimalOnSecondary = Color(0xFFFFFFFF)
val MinimalAmberContainer = Color(0xFFFFF3E0)
val MinimalOnAmberContainer = Color(0xFF5C3200)

val MinimalSlateTertiary = Color(0xFF34C759)    // iOS System Green
val MinimalSlateContainer = Color(0xFFE5F9EC)

private val LightColorScheme = lightColorScheme(
    primary = MinimalTealPrimary,
    onPrimary = MinimalOnPrimary,
    primaryContainer = MinimalTealContainer,
    onPrimaryContainer = MinimalOnTealContainer,
    secondary = MinimalAmberSecondary,
    onSecondary = MinimalOnSecondary,
    secondaryContainer = MinimalAmberContainer,
    onSecondaryContainer = MinimalOnAmberContainer,
    tertiary = MinimalSlateTertiary,
    tertiaryContainer = MinimalSlateContainer,
    background = Color(0xFFEEF4FC),        // iOS Liquid Glass airy pearl-sky canvas
    surface = Color(0xCCFFFFFF),           // Frosted translucent white glass surface
    surfaceVariant = Color(0x99DCE7F7),    // Frosted glass segmented track / chip
    outlineVariant = Color(0xB3FFFFFF),    // Luminous white glass hairline rim
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF64748B),
    error = Color(0xFFFF3B30),
    errorContainer = Color(0xFFFFE5E5),
    onErrorContainer = Color(0xFF991B1B)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF0A84FF),           // iOS Dark System Blue
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF0A2E5C),
    onPrimaryContainer = Color(0xFFD0E7FF),
    secondary = Color(0xFFFF9F0A),         // iOS Dark System Orange
    onSecondary = Color(0xFF2B1800),
    secondaryContainer = Color(0xFF4D2E00),
    onSecondaryContainer = Color(0xFFFFE5B8),
    tertiary = Color(0xFF30D158),          // iOS Dark System Green
    background = Color(0xFF060B17),        // Deep obsidian midnight glass canvas
    surface = Color(0xA8182236),           // Frosted dark sapphire glass surface
    surfaceVariant = Color(0x8A24314A),    // Frosted dark glass track
    outlineVariant = Color(0x38FFFFFF),    // Specular dark glass rim
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF94A3B8),
    error = Color(0xFFFF453A),
    errorContainer = Color(0xFF4D1412),
    onErrorContainer = Color(0xFFFFD0CE)
)

@Composable
fun FuelLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FuelLogTypography,
        content = content
    )
}
