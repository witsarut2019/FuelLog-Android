package com.fuellog.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EmeraldPrimary = Color(0xFF0A6857)
val EmeraldOnPrimary = Color(0xFFFFFFFF)
val EmeraldContainer = Color(0xFFD1F5EB)
val EmeraldOnContainer = Color(0xFF00201A)

val AmberSecondary = Color(0xFFD97706)
val AmberOnSecondary = Color(0xFFFFFFFF)
val AmberContainer = Color(0xFFFEF0D1)
val AmberOnContainer = Color(0xFF3A1E00)

val SlateTertiary = Color(0xFF1D4ED8)
val SlateContainer = Color(0xFFDBEAFE)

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
    background = Color(0xFFF2F5F4),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE7EEEC),
    outlineVariant = Color(0xFFD7E2DF),
    onBackground = Color(0xFF101917),
    onSurface = Color(0xFF101917),
    onSurfaceVariant = Color(0xFF52635E)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4FD8BE),
    onPrimary = Color(0xFF00382E),
    primaryContainer = Color(0xFF064E40),
    onPrimaryContainer = Color(0xFFA7F3DF),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF452400),
    secondaryContainer = Color(0xFF5C3400),
    onSecondaryContainer = Color(0xFFFFE4B5),
    tertiary = Color(0xFF93C5FD),
    background = Color(0xFF0C1210),
    surface = Color(0xFF151E1B),
    surfaceVariant = Color(0xFF212E2A),
    outlineVariant = Color(0xFF2B3A35),
    onBackground = Color(0xFFE6EFEA),
    onSurface = Color(0xFFE6EFEA),
    onSurfaceVariant = Color(0xFFAABBB5)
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
