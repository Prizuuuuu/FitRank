package com.fitrank.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitrank.app.logic.Rank
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Paleta metálica de cada rango: luz, base, sombra y gema. */
private data class EmblemPalette(val light: Color, val base: Color, val dark: Color, val gem: Color)

private val palettes = mapOf(
    Rank.HIERRO to EmblemPalette(Color(0xFFC9D0D8), Color(0xFF6B7480), Color(0xFF262B31), Color(0xFF8FA6C0)),
    Rank.BRONCE to EmblemPalette(Color(0xFFFFC48E), Color(0xFFB8672C), Color(0xFF3F1C08), Color(0xFFFF7A2E)),
    Rank.PLATA to EmblemPalette(Color(0xFFFFFFFF), Color(0xFFA9B7C7), Color(0xFF3E4957), Color(0xFF8ED8FF)),
    Rank.ORO to EmblemPalette(Color(0xFFFFF4B0), Color(0xFFE8A91E), Color(0xFF5E3A00), Color(0xFF39E5C5)),
    Rank.PLATINO to EmblemPalette(Color(0xFFDCFFF7), Color(0xFF3FC7B0), Color(0xFF0A3F3A), Color(0xFF8AF6FF)),
    Rank.DIAMANTE to EmblemPalette(Color(0xFFE6ECFF), Color(0xFF6A86FF), Color(0xFF151C66), Color(0xFFC08BFF)),
    Rank.MAESTRO to EmblemPalette(Color(0xFFF6DEFF), Color(0xFFB15CFF), Color(0xFF320C5E), Color(0xFFFF6BE0)),
    Rank.LEYENDA to EmblemPalette(Color(0xFFFFE9A6), Color(0xFFFF4848), Color(0xFF4E0610), Color(0xFFFFD84A)),
)

/**
 * Emblema de rango dibujado con vectores. Cuanto más alto el rango, más elaborado:
 * picos traseros (Bronce+), alas (Plata+, crecen con el rango), gema tallada (Platino+),
 * corona (Diamante+) y llamas (Leyenda).
 */
@Composable
fun RankEmblem(rank: Rank, size: Dp = 64.dp, modifier: Modifier = Modifier, locked: Boolean = false) {
    val p = palettes.getValue(rank)
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 100f
        withTransform({ scale(s, s, pivot = Offset.Zero) }) {
            drawEmblem(rank.ordinal, if (locked) p.desaturated() else p, glow = !locked)
        }
    }
}

/** Dibuja el emblema en un DrawScope cualquiera (p. ej. para generar imágenes para compartir). */
fun DrawScope.drawRankEmblem(rank: Rank, sizePx: Float, topLeft: Offset = Offset.Zero) {
    val s = sizePx / 100f
    withTransform({
        translate(topLeft.x, topLeft.y)
        scale(s, s, pivot = Offset.Zero)
    }) { drawEmblem(rank.ordinal, palettes.getValue(rank), glow = true) }
}

private fun EmblemPalette.desaturated() = EmblemPalette(
    Color(0xFF6E7785), Color(0xFF3A4250), Color(0xFF181D25), Color(0xFF4A5566),
)

private fun DrawScope.drawEmblem(tier: Int, p: EmblemPalette, glow: Boolean) {
    val center = Offset(50f, 52f)

    // 1) Halo de luz
    if (glow) drawCircle(
        Brush.radialGradient(listOf(p.base.copy(alpha = 0.25f + tier * 0.06f), Color.Transparent), center = center, radius = 50f),
        radius = 50f, center = center,
    )

    // 2) Llamas (Leyenda)
    if (tier >= 7) {
        val flame = Brush.verticalGradient(listOf(Color(0xFFFFE27A), Color(0xFFFF6A2B), Color(0x00FF2B2B)), startY = 2f, endY = 60f)
        for (k in -3..3) {
            val x = 50f + k * 8f
            val h = 30f - kotlin.math.abs(k) * 5f
            drawPath(Path().apply {
                moveTo(x - 7f, 34f); quadraticTo(x - 6f, 22f - h * 0.3f, x, 22f - h); quadraticTo(x + 6f, 22f - h * 0.3f, x + 7f, 34f); close()
            }, flame)
        }
    }

    // 3) Picos traseros
    if (tier >= 1) {
        val n = 6 + tier * 2
        val outer = 29f + tier * 1.3f
        val star = Path()
        for (i in 0 until n * 2) {
            val r = if (i % 2 == 0) outer else 26f
            val a = -PI / 2 + i * PI / n
            val pt = Offset(center.x + (r * cos(a)).toFloat(), center.y + (r * sin(a)).toFloat())
            if (i == 0) star.moveTo(pt.x, pt.y) else star.lineTo(pt.x, pt.y)
        }
        star.close()
        drawPath(star, Brush.radialGradient(listOf(p.base, p.dark), center = center, radius = outer))
        drawPath(star, p.light.copy(alpha = 0.5f), style = Stroke(0.8f, join = StrokeJoin.Round))
    }

    // 4) Alas
    if (tier >= 2) {
        val feathers = (tier - 1).coerceAtMost(6) + 1
        val length = 19f + tier * 1.7f
        for (side in listOf(-1f, 1f)) {
            val anchor = Offset(50f + side * 20f, 48f)
            for (k in 0 until feathers) {
                // Abanico de -65º a +25º respecto a la horizontal
                val ang = Math.toRadians(-65.0 + k * (90.0 / (feathers - 1).coerceAtLeast(1)))
                val len = length - k * 2.2f
                val tip = Offset(anchor.x + side * (len * cos(ang)).toFloat(), anchor.y + (len * sin(ang)).toFloat())
                val nx = -(tip.y - anchor.y) / len * 4.5f
                val ny = (tip.x - anchor.x) / len * 4.5f
                val mid = Offset((anchor.x + tip.x) / 2, (anchor.y + tip.y) / 2)
                val feather = Path().apply {
                    moveTo(anchor.x, anchor.y)
                    quadraticTo(mid.x + nx, mid.y + ny, tip.x, tip.y)
                    quadraticTo(mid.x - nx, mid.y - ny, anchor.x, anchor.y)
                    close()
                }
                drawPath(feather, Brush.linearGradient(listOf(p.light, p.base, p.dark), start = tip, end = anchor))
                drawPath(feather, p.dark.copy(alpha = 0.8f), style = Stroke(0.6f))
            }
        }
    }

    // 5) Escudo
    val shield = Path().apply {
        moveTo(28f, 26f); lineTo(50f, 18f); lineTo(72f, 26f); lineTo(72f, 50f)
        cubicTo(72f, 66f, 61f, 77f, 50f, 86f)
        cubicTo(39f, 77f, 28f, 66f, 28f, 50f); close()
    }
    drawPath(shield, Brush.linearGradient(listOf(p.light, p.base, p.dark), start = Offset(32f, 18f), end = Offset(62f, 86f)))
    drawPath(shield, p.dark, style = Stroke(2.2f, join = StrokeJoin.Round))
    drawPath(shield, p.light.copy(alpha = 0.9f), style = Stroke(0.9f, join = StrokeJoin.Round))
    // Borde interior
    val inner = Path().apply {
        moveTo(33f, 29f); lineTo(50f, 23f); lineTo(67f, 29f); lineTo(67f, 50f)
        cubicTo(67f, 63f, 58f, 72f, 50f, 79f)
        cubicTo(42f, 72f, 33f, 63f, 33f, 50f); close()
    }
    drawPath(inner, Brush.verticalGradient(listOf(p.dark.copy(alpha = 0.55f), p.dark.copy(alpha = 0.85f)), startY = 23f, endY = 79f))
    drawPath(inner, p.light.copy(alpha = 0.55f), style = Stroke(0.8f, join = StrokeJoin.Round))
    // Brillo diagonal
    drawPath(Path().apply { moveTo(33f, 29f); lineTo(50f, 23f); lineTo(45f, 44f); lineTo(33f, 50f); close() }, Color.White.copy(alpha = 0.12f))

    // 6) Gema central (tallada en los rangos altos)
    val gemTop = Offset(50f, 33f); val gemRight = Offset(60f, 50f); val gemBottom = Offset(50f, 68f); val gemLeft = Offset(40f, 50f)
    if (glow) drawCircle(Brush.radialGradient(listOf(p.gem.copy(alpha = 0.7f), Color.Transparent), center = Offset(50f, 50f), radius = 18f), 18f, Offset(50f, 50f))
    val gem = Path().apply { moveTo(gemTop.x, gemTop.y); lineTo(gemRight.x, gemRight.y); lineTo(gemBottom.x, gemBottom.y); lineTo(gemLeft.x, gemLeft.y); close() }
    drawPath(gem, Brush.linearGradient(listOf(Color.White, p.gem, p.gem.darken()), start = gemTop, end = gemBottom))
    if (tier >= 4) {
        // Facetas
        val c = Offset(50f, 48f)
        drawPath(Path().apply { moveTo(gemTop.x, gemTop.y); lineTo(c.x, c.y); lineTo(gemLeft.x, gemLeft.y); close() }, Color.White.copy(alpha = 0.45f))
        drawPath(Path().apply { moveTo(gemRight.x, gemRight.y); lineTo(c.x, c.y); lineTo(gemBottom.x, gemBottom.y); close() }, Color.Black.copy(alpha = 0.25f))
    } else {
        drawPath(Path().apply { moveTo(gemTop.x, gemTop.y); lineTo(gemLeft.x, gemLeft.y); lineTo(50f, 50f); close() }, Color.White.copy(alpha = 0.35f))
    }
    drawPath(gem, p.dark, style = Stroke(1.2f, join = StrokeJoin.Round))

    // 7) Corona
    if (tier >= 5) {
        val crown = Path().apply {
            moveTo(36f, 22f); lineTo(38f, 9f); lineTo(44f, 16f); lineTo(50f, 4f); lineTo(56f, 16f); lineTo(62f, 9f); lineTo(64f, 22f)
            lineTo(50f, 17f); close()
        }
        drawPath(crown, Brush.verticalGradient(listOf(p.light, p.base, p.dark), startY = 4f, endY = 22f))
        drawPath(crown, p.dark, style = Stroke(1f, join = StrokeJoin.Round))
        listOf(Offset(38f, 9f), Offset(50f, 4f), Offset(62f, 9f)).forEach { drawCircle(p.gem, 2.2f, it); drawCircle(Color.White.copy(alpha = 0.7f), 0.9f, it) }
    }

    // 8) Pequeñas gemas laterales en el escudo según el rango
    val studs = (tier / 2).coerceAtMost(3)
    for (i in 0 until studs) {
        val y = 58f + i * 6f
        val dx = 12f - i * 3f
        listOf(50f - dx, 50f + dx).forEach { x -> drawCircle(p.gem, 1.6f, Offset(x, y)); drawCircle(Color.White.copy(alpha = 0.6f), 0.6f, Offset(x - 0.4f, y - 0.4f)) }
    }
}

private fun Color.darken(f: Float = 0.45f) = Color(red * f, green * f, blue * f, alpha)
