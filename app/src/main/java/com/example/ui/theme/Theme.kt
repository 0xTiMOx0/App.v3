package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Force beautiful, eye-friendly premium dark theme by default,
// fitting highly professional SaaS dashboard characteristics.
private val DarkColorScheme = darkColorScheme(
    primary = TealAccent,
    secondary = TealLight,
    tertiary = SoftGold,
    background = SpaceCharcoal,
    surface = DarkCard,
    onPrimary = SpaceCharcoal,
    onSecondary = SpaceCharcoal,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = CoralError
)

private val LightColorScheme = lightColorScheme(
    primary = TealAccent,
    secondary = TealLight,
    tertiary = SoftGold,
    background = SpaceCharcoal, // Even in light system, we keep dark theme for luxury SaaS experience
    surface = DarkCard,
    onPrimary = SpaceCharcoal,
    onSecondary = SpaceCharcoal,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = CoralError
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        content = content
    )
}
