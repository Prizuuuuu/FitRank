package com.fitrank.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitrank.app.data.Muscle
import com.fitrank.app.logic.MuscleLoad
import com.fitrank.app.ui.theme.*

// ---------- Geometría (viewport de 100 × 200 por figura) ----------

private sealed interface Part {
    fun path(s: Float): Path
    fun contains(x: Float, y: Float): Boolean
}

private data class Oval(val cx: Float, val cy: Float, val rx: Float, val ry: Float) : Part {
    override fun path(s: Float) = Path().apply { addOval(Rect((cx - rx) * s, (cy - ry) * s, (cx + rx) * s, (cy + ry) * s)) }
    override fun contains(x: Float, y: Float): Boolean {
        val dx = (x - cx) / rx; val dy = (y - cy) / ry
        return dx * dx + dy * dy <= 1f
    }
}

private data class RBox(val l: Float, val t: Float, val r: Float, val b: Float, val rad: Float = 2f) : Part {
    override fun path(s: Float) = Path().apply { addRoundRect(RoundRect(l * s, t * s, r * s, b * s, CornerRadius(rad * s))) }
    override fun contains(x: Float, y: Float) = x in l..r && y in t..b
}

private class Poly(vararg val pts: Pair<Float, Float>) : Part {
    override fun path(s: Float) = Path().apply {
        moveTo(pts[0].first * s, pts[0].second * s)
        pts.drop(1).forEach { lineTo(it.first * s, it.second * s) }
        close()
    }
    override fun contains(x: Float, y: Float): Boolean {
        var inside = false
        var j = pts.size - 1
        for (i in pts.indices) {
            val (xi, yi) = pts[i]; val (xj, yj) = pts[j]
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
            j = i
        }
        return inside
    }
}

/** Refleja una parte respecto al eje central (x = 50). */
private fun Part.mirror(): Part = when (this) {
    is Oval -> copy(cx = 100f - cx)
    is RBox -> RBox(100f - r, t, 100f - l, b, rad)
    is Poly -> Poly(*pts.map { (x, y) -> (100f - x) to y }.toTypedArray())
}

private fun both(p: Part) = listOf(p, p.mirror())

private class Figure(val neutral: List<Part>, val muscles: List<Pair<Muscle, Part>>)

/** Silueta base (se dibuja debajo de los músculos para que la figura se lea como un cuerpo). */
private val silhouette = listOf<Part>(
    Oval(50f, 14f, 8.5f, 10.5f),
    RBox(44.5f, 22f, 55.5f, 31f),
    Poly(37f to 29.5f, 63f to 29.5f, 67f to 37f, 65.5f to 47f, 62.5f to 60f, 63.5f to 85f, 36.5f to 85f, 37.5f to 60f, 34.5f to 47f, 33f to 37f),
    Poly(36.5f to 83f, 63.5f to 83f, 62f to 98f, 50f to 102f, 38f to 98f),
) + both(Oval(26.3f, 51f, 6.3f, 15.5f)) +
    both(Poly(36f to 95f, 50f to 98f, 49.4f to 141f, 40.6f to 142f, 35.6f to 118f)) +
    both(Poly(38.2f to 145f, 47.8f to 145f, 47f to 187f, 40.6f to 187f, 37.6f to 162f))

private val commonNeutral = silhouette + both(Poly(19f to 65f, 27f to 65f, 25f to 95f, 18.5f to 95f)) +   // antebrazos
    both(Oval(20.5f, 100.5f, 3.6f, 5.5f)) +                          // manos
    both(Oval(43f, 143f, 4.6f, 3.6f)) +                              // rodillas
    both(Oval(43f, 192f, 5f, 3f))                                    // pies

private val front = Figure(
    neutral = commonNeutral,
    muscles = buildList {
        both(Oval(29f, 37f, 7.5f, 7.5f)).forEach { add(Muscle.HOMBROS to it) }
        both(Poly(49.3f to 31f, 37f to 33.5f, 34.5f to 43f, 38f to 51f, 49.3f to 52f)).forEach { add(Muscle.PECHO to it) }
        both(Oval(26f, 53f, 4.8f, 11f)).forEach { add(Muscle.BICEPS to it) }
        listOf(54f to 62f, 63f to 71f, 72f to 81f).forEach { (t, b) ->
            both(RBox(42f, t, 49.4f, b)).forEach { add(Muscle.ABDOMEN to it) }
        }
        both(Poly(36f to 54f, 41f to 55f, 41f to 80f, 38.5f to 82f, 36f to 70f)).forEach { add(Muscle.ABDOMEN to it) }
        both(Poly(37.5f to 99f, 49.2f to 101f, 48f to 137f, 42f to 139f, 37f to 120f)).forEach { add(Muscle.CUADRICEPS to it) }
        both(Poly(39f to 148f, 47f to 148f, 46f to 181f, 41.5f to 181f, 38.5f to 162f)).forEach { add(Muscle.GEMELOS to it) }
    },
)

private val back = Figure(
    neutral = commonNeutral,
    muscles = buildList {
        add(Muscle.ESPALDA to Poly(44f to 26f, 56f to 26f, 66f to 33.5f, 50f to 50f, 34f to 33.5f))
        both(Oval(29f, 37f, 7.5f, 7.5f)).forEach { add(Muscle.HOMBROS to it) }
        both(Poly(35.5f to 41f, 48.6f to 52.5f, 48.6f to 72f, 40f to 69f, 35.5f to 53f)).forEach { add(Muscle.ESPALDA to it) }
        add(Muscle.ESPALDA to RBox(44f, 73f, 56f, 84f))
        both(Oval(26f, 53f, 4.8f, 11f)).forEach { add(Muscle.TRICEPS to it) }
        both(Oval(43.6f, 94f, 6.8f, 9f)).forEach { add(Muscle.GLUTEOS to it) }
        both(Poly(37.5f to 104f, 49.2f to 105f, 48f to 137f, 42f to 139f, 38f to 120f)).forEach { add(Muscle.ISQUIOS to it) }
        both(Oval(42.8f, 160f, 4.8f, 12f)).forEach { add(Muscle.GEMELOS to it) }
    },
)

// ---------- Colores ----------

private val NeutralFill = Color(0xFF0E1B35)
private val NoneFill = Color(0xFF1A2C52)

fun MuscleLoad.Level.color(): Color = when (this) {
    MuscleLoad.Level.NONE -> NoneFill
    MuscleLoad.Level.LOW -> SystemBlue
    MuscleLoad.Level.GOOD -> Cyan
    MuscleLoad.Level.OPTIMAL -> Online
}

// ---------- Composable ----------

/**
 * Mapa corporal (frente y espalda) coloreado según la carga de cada músculo.
 * Tocar un músculo llama a [onSelect].
 */
@Composable
fun BodyMap(
    levels: Map<Muscle, MuscleLoad.Level>,
    selected: Muscle?,
    onSelect: (Muscle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "a",
    )
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("FRENTE" to front, "ESPALDA" to back).forEach { (label, fig) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.5f)
                        .pointerInput(fig) {
                            detectTapGestures { o ->
                                val s = size.width / 100f
                                val x = o.x / s; val y = o.y / s
                                fig.muscles.lastOrNull { it.second.contains(x, y) }?.let { onSelect(it.first) }
                            }
                        }
                ) { drawFigure(fig, levels, selected, pulse) }
                Text(label, fontFamily = Display, fontSize = 10.sp, letterSpacing = 2.sp, color = Muted)
            }
        }
    }
}

private fun DrawScope.drawFigure(fig: Figure, levels: Map<Muscle, MuscleLoad.Level>, selected: Muscle?, pulse: Float) {
    val s = size.width / 100f
    val outline = Cyan.copy(alpha = 0.22f)
    fig.neutral.forEach { p ->
        val path = p.path(s)
        drawPath(path, NeutralFill, style = Fill)
        drawPath(path, outline, style = Stroke(width = 0.8f * s, join = StrokeJoin.Round))
    }
    fig.muscles.forEach { (m, p) ->
        val level = levels[m] ?: MuscleLoad.Level.NONE
        val c = level.color()
        val path = p.path(s)
        // Halo de "holograma" para los músculos trabajados.
        if (level != MuscleLoad.Level.NONE) drawPath(path, c.copy(alpha = 0.18f), style = Stroke(width = 3.2f * s, join = StrokeJoin.Round))
        drawPath(path, if (level == MuscleLoad.Level.NONE) c else c.copy(alpha = 0.78f), style = Fill)
        // Separación entre músculos, como las líneas de un holograma.
        drawPath(path, NeutralFill, style = Stroke(width = 1.1f * s, join = StrokeJoin.Round))
        drawPath(path, c.copy(alpha = if (level == MuscleLoad.Level.NONE) 0.5f else 0.95f).let { if (level == MuscleLoad.Level.NONE) outline else it },
            style = Stroke(width = 0.8f * s, join = StrokeJoin.Round))
        if (m == selected) drawPath(path, Color.White.copy(alpha = pulse), style = Stroke(width = 1.4f * s, join = StrokeJoin.Round))
    }
}

/** Leyenda de colores del mapa. */
@Composable
fun BodyMapLegend(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        MuscleLoad.Level.entries.forEach { l ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(l.color(), RoundedCornerShape(3.dp)))
                Spacer(Modifier.width(5.dp))
                Text(l.label, fontSize = 11.sp, color = Muted)
            }
        }
    }
}
