package com.starchik.explorer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Mint,
    onPrimary = Night,
    secondary = Gold,
    onSecondary = Night,
    tertiary = Terracotta,
    background = Night,
    onBackground = Cloud,
    surface = DeepSea,
    onSurface = Cloud,
    surfaceVariant = Ink,
    onSurfaceVariant = Mist,
    outline = Slate
)

private val LightColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Linen,
    secondary = Gold,
    onSecondary = Ink,
    tertiary = Terracotta,
    background = Linen,
    onBackground = Ink,
    surface = Sand,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE8DED0),
    onSurfaceVariant = Slate,
    outline = Color(0xFFB6AAA0)
)

@Composable
fun ExplorerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
