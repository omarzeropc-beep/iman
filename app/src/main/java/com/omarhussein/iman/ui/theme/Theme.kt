package com.omarhussein.iman.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF403052),
    secondary = Color(0xFFD6BD91),
    background = Color(0xFFF8F5FA),
    surface = Color(0xFFFDFBFE),
    onPrimary = Color.White,
    onSecondary = Color(0xFF30243B),
    onBackground = Color(0xFF2B2232),
    onSurface = Color(0xFF2B2232)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD6BD91),
    secondary = Color(0xFFB9A0D0),
    background = Color(0xFF17131D),
    surface = Color(0xFF251E2D),
    onPrimary = Color(0xFF241A2D),
    onSecondary = Color(0xFF241A2D),
    onBackground = Color(0xFFF5EFF8),
    onSurface = Color(0xFFF5EFF8)
)

@Composable
fun ImanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
