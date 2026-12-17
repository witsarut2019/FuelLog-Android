package com.fuellog.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Nordic / Japanese Minimal Automotive Palette
val MinimalTealPrimary = Color(0xFF0F766E)
val MinimalOnPrimary = Color(0xFFFFFFFF)
val MinimalTealContainer = Color(0xFFE0F2F1)
val MinimalOnTealContainer = Color(0xFF063B36)

val MinimalAmberSecondary = Color(0xFFD97706)
val MinimalOnSecondary = Color(0xFFFFFFFF)
val MinimalAmberContainer = Color(0xFFFEF3C7)
val MinimalOnAmberContainer = Color(0xFF451A03)

val MinimalSlateTertiary = Color(0xFF334155)
val MinimalSlateContainer = Color(0xFFE2E8F0)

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
    background = Color(0xFFF7F8FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1F3F5),
    outlineVariant = Color(0xFFE5E7EB),
    onBackground = Color(0xFF111827),
    onSurface = Color(0xFF111827),
    onSurfaceVariant = Color(0xFF6B7280)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF94A3B8),
    background = Color(0xFF0B0F14),
    surface = Color(0xFF121821),
    surfaceVariant = Color(0xFF1E2733),
    outlineVariant = Color(0xFF263241),
    onBackground = Color(0xFFF3F4F6),
    onSurface = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFF9CA3AF)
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
