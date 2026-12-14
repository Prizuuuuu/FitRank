package com.fitrank.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Orange = Color(0xFFFF7A1A)
val Gold = Color(0xFFFFC94D)
val Success = Color(0xFF4CD787)

private val colors = darkColorScheme(
    primary = Orange,
    onPrimary = Color(0xFF1A0E05),
    primaryContainer = Color(0xFF4A2408),
    onPrimaryContainer = Color(0xFFFFDBC8),
    secondary = Gold,
    onSecondary = Color(0xFF241A00),
    secondaryContainer = Color(0xFF3D3214),
    onSecondaryContainer = Color(0xFFFFE9B0),
    tertiary = Success,
    background = Color(0xFF101418),
    onBackground = Color(0xFFE6E8EB),
    surface = Color(0xFF101418),
    onSurface = Color(0xFFE6E8EB),
    surfaceVariant = Color(0xFF232A31),
    onSurfaceVariant = Color(0xFFB4BCC5),
    surfaceContainer = Color(0xFF1A1F25),
    surfaceContainerHigh = Color(0xFF222830),
    surfaceContainerHighest = Color(0xFF2A313A),
    outline = Color(0xFF4A535D),
    outlineVariant = Color(0xFF333B44),
)

@Composable
fun FitRankTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors) {
        // Surface asegura que el color de texto por defecto sea claro sobre el fondo oscuro.
        Surface(color = colors.background, contentColor = colors.onBackground, content = content)
    }
}
