package com.example.notebook.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1F6FEB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E7FF),
    onPrimaryContainer = Color(0xFF10233F),
    secondary = Color(0xFF3F6C51),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC7EED3),
    onSecondaryContainer = Color(0xFF102A19),
    background = Color(0xFFFBFBFD),
    onBackground = Color(0xFF1A1C1E),
    surface = Color.White,
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFF0F1F3),
    onSurfaceVariant = Color(0xFF565C64),
    outline = Color(0xFF74777F)
)

@Composable
fun NotebookTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
