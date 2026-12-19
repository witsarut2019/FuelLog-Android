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
    background = Color(0xFFF2F2F7),        // iOS systemGroupedBackground
    surface = Color(0xFFFFFFFF),           // iOS secondarySystemGroupedBackground
    surfaceVariant = Color(0xFFE5E5EA),    // iOS systemGray5 (segmented tracks / pills)
    outlineVariant = Color(0xFFD1D1D6),    // iOS systemGray4 hairline separator
    onBackground = Color(0xFF000000),
    onSurface = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF8E8E93),  // iOS secondaryLabel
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
    background = Color(0xFF000000),        // iOS OLED Black
    surface = Color(0xFF1C1C1E),           // iOS Dark Elevated Card
    surfaceVariant = Color(0xFF2C2C2E),    // iOS Dark Segmented Track
    outlineVariant = Color(0xFF38383A),    // iOS Dark Hairline Separator
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF98989D),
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
