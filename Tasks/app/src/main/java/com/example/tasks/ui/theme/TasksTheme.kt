package com.example.tasks.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TasksColors = lightColorScheme(
    primary = Color(0xFF2F4F9A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE4FF),
    onPrimaryContainer = Color(0xFF13254F),
    secondary = Color(0xFF8A5A00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDDB3),
    onSecondaryContainer = Color(0xFF2C1600),
    tertiary = Color(0xFF006B5F),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF1A1C22),
    surface = Color.White,
    onSurface = Color(0xFF1A1C22),
    surfaceVariant = Color(0xFFE5E8F1),
    onSurfaceVariant = Color(0xFF444A59),
    outline = Color(0xFF747B8C),
    outlineVariant = Color(0xFFC6CBD8),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

@Composable
fun TasksTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TasksColors, content = content)
}
