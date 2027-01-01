package com.fuellog.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Enterprise iOS Liquid Glass Palette (Executive Cobalt, Alabaster Light & Obsidian Carbon Dark)
val MinimalTealPrimary = Color(0xFF0F4C81)      // Executive Classic Cobalt
val MinimalOnPrimary = Color(0xFFFFFFFF)
val MinimalTealContainer = Color(0xFFE6EEF6)
val MinimalOnTealContainer = Color(0xFF0B2F52)

val MinimalAmberSecondary = Color(0xFFB45309)   // Restrained Semantic Amber
val MinimalOnSecondary = Color(0xFFFFFFFF)
val MinimalAmberContainer = Color(0xFFFEF3C7)
val MinimalOnAmberContainer = Color(0xFF78350F)

val MinimalSlateTertiary = Color(0xFF047857)    // Semantic Executive Emerald
val MinimalSlateContainer = Color(0xFFD1FAE5)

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
    background = Color(0xFFF4F6FA),        // Architectural Cool Alabaster
    surface = Color(0xE8FFFFFF),           // Crisp Frosted White Glass
    surfaceVariant = Color(0xFFE8EEF5),    // Neutral Slate Segmented Track
    outlineVariant = Color(0xFFD5DDE8),    // Crisp Hairline Slate Divider
    onBackground = Color(0xFF0B1220),      // Deep Charcoal Ink
    onSurface = Color(0xFF0B1220),
    onSurfaceVariant = Color(0xFF5B6779),  // Executive Muted Slate
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),           // Precision Sapphire Blue
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF132743),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFF59E0B),         // Semantic Dark Amber
    onSecondary = Color(0xFF2B1800),
    secondaryContainer = Color(0xFF422A06),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF10B981),          // Semantic Dark Emerald
    background = Color(0xFF080C14),        // Executive Carbon Obsidian
    surface = Color(0xD9121A29),           // Frosted Titanium Slate Glass
    surfaceVariant = Color(0xFF1A2334),    // Brushed Dark Slate Track
    outlineVariant = Color(0xFF283449),    // Metallic Hairline Divider
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF94A3B8),
    error = Color(0xFFEF4444),
    errorContainer = Color(0xFF451212),
    onErrorContainer = Color(0xFFFECACA)
)

@Composable
fun FuelLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FuelLogTypography
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides colorScheme.onBackground,
            content = content
        )
    }
}
