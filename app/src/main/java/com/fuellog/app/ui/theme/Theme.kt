package com.fuellog.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EmeraldPrimary = Color(0xFF0D6E5B)
val EmeraldOnPrimary = Color(0xFFFFFFFF)
val EmeraldContainer = Color(0xFFA7F3DF)
val EmeraldOnContainer = Color(0xFF00201A)

val AmberSecondary = Color(0xFFD97706)
val AmberOnSecondary = Color(0xFFFFFFFF)
val AmberContainer = Color(0xFFFFE4B5)
val AmberOnContainer = Color(0xFF2B1700)

val SlateTertiary = Color(0xFF335C67)
val SlateContainer = Color(0xFFCDE7F0)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = AmberSecondary,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = SlateTertiary,
    tertiaryContainer = SlateContainer,
    background = Color(0xFFF6F8F7),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEAF0EE),
    onBackground = Color(0xFF141D1A),
    onSurface = Color(0xFF141D1A),
    onSurfaceVariant = Color(0xFF42524D)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF00382E),
    primaryContainer = Color(0xFF005144),
    onPrimaryContainer = Color(0xFFA7F3DF),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF452400),
    secondaryContainer = Color(0xFF633700),
    onSecondaryContainer = Color(0xFFFFE4B5),
    tertiary = Color(0xFF93C5FD),
    background = Color(0xFF0F1513),
    surface = Color(0xFF17201D),
    surfaceVariant = Color(0xFF23302C),
    onBackground = Color(0xFFE3ECE8),
    onSurface = Color(0xFFE3ECE8),
    onSurfaceVariant = Color(0xFFB5C4BF)
)

@Composable
fun FuelLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
