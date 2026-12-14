package com.fitrank.app.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitrank.app.R

// ---- Paleta "ventana del sistema" ----
val Abyss = Color(0xFF040A16)        // fondo
val Navy = Color(0xFF0A1630)         // paneles
val NavyLight = Color(0xFF12254A)
val SystemBlue = Color(0xFF3D7BFF)   // acento principal
val Cyan = Color(0xFF7FD4FF)         // brillo / texto destacado
val Ice = Color(0xFFDCEBFF)          // texto principal
val Muted = Color(0xFF8FA6C8)        // texto secundario
val Online = Color(0xFF4CFF9A)       // "sistema en línea" / completado
val Danger = Color(0xFFFF5D73)

// Compatibilidad con nombres anteriores
val Orange = SystemBlue
val Gold = Cyan
val Success = Online

@OptIn(ExperimentalTextApi::class)
private fun orbitron(weight: Int) = Font(
    R.font.orbitron,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Fuente tecnológica para títulos, niveles y cifras. */
val Display = FontFamily(orbitron(500), orbitron(700), orbitron(900))

private val colors = darkColorScheme(
    primary = SystemBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF15306B),
    onPrimaryContainer = Ice,
    secondary = Cyan,
    onSecondary = Abyss,
    secondaryContainer = Color(0xFF173A66),
    onSecondaryContainer = Ice,
    tertiary = Online,
    background = Abyss,
    onBackground = Ice,
    // Superficies transparentes: barras y pestañas dejan ver el fondo con rejilla.
    surface = Color.Transparent,
    onSurface = Ice,
    surfaceVariant = Color(0xFF16284A),
    onSurfaceVariant = Muted,
    surfaceContainerLowest = Abyss,
    surfaceContainerLow = Navy,
    surfaceContainer = Color(0xF20A1630),
    surfaceContainerHigh = Color(0xFF0E1D3D),
    surfaceContainerHighest = NavyLight,
    outline = Color(0xFF2D4F8A),
    outlineVariant = Color(0xFF1B3260),
    error = Danger,
)

private val base = Typography()
private fun TextStyle.display(spacing: Float, weight: FontWeight = FontWeight.Bold) =
    copy(fontFamily = Display, fontWeight = weight, letterSpacing = spacing.sp)

private val typography = base.copy(
    displaySmall = base.displaySmall.display(2f, FontWeight.Black),
    headlineLarge = base.headlineLarge.display(2f, FontWeight.Black),
    headlineMedium = base.headlineMedium.display(1.5f, FontWeight.Black),
    headlineSmall = base.headlineSmall.display(1.5f, FontWeight.Black),
    titleLarge = base.titleLarge.display(2.5f, FontWeight.Black).copy(fontSize = 20.sp),
)

@Composable
fun FitRankTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography) {
        Box(Modifier.fillMaxSize().drawBehind { drawSystemBackground() }) {
            Surface(color = Color.Transparent, contentColor = Ice, content = content)
        }
    }
}

/** Fondo: degradado azul profundo + rejilla tenue + halos de luz. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSystemBackground() {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF061229), Abyss, Color(0xFF030814))))
    drawRect(Brush.radialGradient(listOf(SystemBlue.copy(alpha = 0.22f), Color.Transparent), center = Offset(size.width * 0.85f, 0f), radius = size.width * 0.9f))
    drawRect(Brush.radialGradient(listOf(Cyan.copy(alpha = 0.08f), Color.Transparent), center = Offset(0f, size.height * 0.75f), radius = size.width))
    val step = 28.dp.toPx()
    val grid = SystemBlue.copy(alpha = 0.05f)
    var x = 0f
    while (x < size.width) { drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
    var y = 0f
    while (y < size.height) { drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f); y += step }
}
