package com.omarhussein.iman.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF7546B8),
    secondary = Color(0xFFB18AD8),
    tertiary = Color(0xFFD9C3EF),
    background = Color(0xFFF7F2FC),
    surface = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onSecondary = Color(0xFF32136F),
    onBackground = Color(0xFF292033),
    onSurface = Color(0xFF292033)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC5A4EE),
    secondary = Color(0xFF9B79C7),
    tertiary = Color(0xFFD9C3EF),
    background = Color(0xFF171020),
    surface = Color(0xFF271D34),
    onPrimary = Color(0xFF241333),
    onSecondary = Color(0xFF241333),
    onBackground = Color(0xFFF7F0FC),
    onSurface = Color(0xFFF7F0FC)
)

@Composable
fun ImanTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
