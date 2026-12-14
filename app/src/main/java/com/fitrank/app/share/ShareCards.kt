package com.fitrank.app.share

import android.content.Context
import android.graphics.*
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.res.ResourcesCompat
import com.fitrank.app.R
import com.fitrank.app.data.AppData
import com.fitrank.app.data.ES
import com.fitrank.app.data.WorkoutLog
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.LevelInfo
import com.fitrank.app.logic.PlayerSystem
import com.fitrank.app.logic.Rank
import com.fitrank.app.ui.components.drawRankEmblem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.toArgb

/** Tarjetas que se pueden compartir como imagen. */
sealed interface ShareCard {
    val fileName: String

    data class Workout(val log: WorkoutLog) : ShareCard { override val fileName = "fitrank_entreno.png" }
    data class LevelUp(val level: Int, val rank: Rank, val rankChanged: Boolean) : ShareCard { override val fileName = "fitrank_nivel.png" }
    data class Record(val exerciseName: String, val weight: Double, val reps: Int, val oneRm: Double) : ShareCard { override val fileName = "fitrank_record.png" }
    data object Profile : ShareCard { override val fileName = "fitrank_jugador.png" }
}

/**
 * Dibuja las tarjetas (1080 × 1350, formato 4:5 para redes) con el estilo "ventana del sistema".
 * Se usa android.graphics directamente: funciona sin pantalla y da el mismo resultado en todos los móviles.
 */
class ShareCardRenderer(private val ctx: Context) {

    companion object {
        const val W = 1080
        const val H = 1350
        private val ABYSS = 0xFF040A16.toInt()
        private val NAVY = 0xFF0A1630.toInt()
        private val BLUE = 0xFF3D7BFF.toInt()
        private val CYAN = 0xFF7FD4FF.toInt()
        private val ICE = 0xFFDCEBFF.toInt()
        private val MUTED = 0xFF8FA6C8.toInt()
        private val ONLINE = 0xFF4CFF9A.toInt()
        private val GOLD = 0xFFFFC94D.toInt()
    }

    private val orbitron: Typeface = runCatching { ResourcesCompat.getFont(ctx, R.font.orbitron) }.getOrNull() ?: Typeface.DEFAULT
    private fun display(weight: Int): Typeface =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Typeface.create(orbitron, weight, false)
        else Typeface.create(orbitron, if (weight >= 700) Typeface.BOLD else Typeface.NORMAL)

    private fun paint(color: Int, size: Float, tf: Typeface = Typeface.DEFAULT, align: Paint.Align = Paint.Align.LEFT, spacing: Float = 0f) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size; typeface = tf; textAlign = align; letterSpacing = spacing
        }

    private fun withAlpha(c: Int, a: Float) = Color.argb((a * 255).roundToInt(), Color.red(c), Color.green(c), Color.blue(c))

    /** Recorta el texto con "…" si no cabe. */
    private fun fit(text: String, p: Paint, maxW: Float): String {
        if (p.measureText(text) <= maxW) return text
        var t = text
        while (t.isNotEmpty() && p.measureText("$t…") > maxW) t = t.dropLast(1)
        return "$t…"
    }

    private fun Canvas.glowText(text: String, x: Float, y: Float, p: Paint, glow: Int) {
        val g = Paint(p).apply { maskFilter = BlurMaskFilter(22f, BlurMaskFilter.Blur.NORMAL); color = withAlpha(glow, 0.85f) }
        drawText(text, x, y, g)
        drawText(text, x, y, p)
    }

    private fun Canvas.emblem(rank: Rank, size: Float, left: Float, top: Float) {
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, ComposeCanvas(this), Size(W.toFloat(), H.toFloat())) {
            drawRankEmblem(rank, size, Offset(left, top))
        }
    }

    // ---------- Marco común ----------

    private fun Canvas.frame(accent: Int) {
        // Fondo con degradado y rejilla
        drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, H.toFloat(), intArrayOf(NAVY, ABYSS, ABYSS), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        })
        val grid = Paint().apply { color = withAlpha(CYAN, 0.05f); strokeWidth = 2f }
        var g = 0f
        while (g <= W) { drawLine(g, 0f, g, H.toFloat(), grid); g += 54f }
        g = 0f
        while (g <= H) { drawLine(0f, g, W.toFloat(), g, grid); g += 54f }
        drawCircle(W / 2f, 330f, 520f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(W / 2f, 330f, 520f, withAlpha(accent, 0.30f), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        })

        // Panel con esquinas tipo "ventana del sistema"
        val panel = RectF(54f, 54f, W - 54f, H - 54f)
        drawRoundRect(panel, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(NAVY, 0.55f) })
        drawRoundRect(panel, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = withAlpha(CYAN, 0.55f)
            maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.SOLID)
        })
        val corner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CYAN; strokeWidth = 7f; strokeCap = Paint.Cap.SQUARE }
        val c = 80f
        listOf(panel.left + 22 to panel.top + 22, panel.right - 22 to panel.top + 22, panel.left + 22 to panel.bottom - 22, panel.right - 22 to panel.bottom - 22)
            .forEachIndexed { i, (x, y) ->
                val dx = if (i % 2 == 0) c else -c
                val dy = if (i < 2) c else -c
                drawLine(x, y, x + dx, y, corner); drawLine(x, y, x, y + dy, corner)
            }

        // Cabecera y pie
        drawText("◈ FITRANK · SYSTEM", 120f, 150f, paint(CYAN, 30f, display(700), spacing = 0.18f))
        val date = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", ES)).uppercase(ES)
        drawText(date, W - 120f, 150f, paint(MUTED, 28f, display(500), Paint.Align.RIGHT, 0.1f))
        drawLine(120f, 180f, W - 120f, 180f, Paint().apply { color = withAlpha(CYAN, 0.25f); strokeWidth = 2f })
        drawText("Entrena · Sube de nivel · Compite", W / 2f, H - 86f, paint(MUTED, 26f, display(500), Paint.Align.CENTER, 0.08f))
    }

    private fun Canvas.segmentedBar(left: Float, top: Float, width: Float, height: Float, progress: Float, color: Int) {
        val n = 20
        val gap = 6f
        val w = (width - gap * (n - 1)) / n
        repeat(n) { i ->
            val on = i < (progress * n).roundToInt()
            val x = left + i * (w + gap)
            drawRoundRect(RectF(x, top, x + w, top + height), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = if (on) color else withAlpha(CYAN, 0.12f)
            })
        }
    }

    /** Bloque inferior con emblema, nivel, rango, barra de XP y nombre. */
    private fun Canvas.playerBlock(data: AppData, top: Float, info: LevelInfo = Gamification.levelInfo(data.xp)) {
        emblem(info.rank, 190f, 110f, top - 10f)
        val x = 330f
        drawText(fit(data.profile.name.ifBlank { "Jugador" }.uppercase(ES), paint(ICE, 44f, display(700)), W - x - 120f), x, top + 50f, paint(ICE, 44f, display(700), spacing = 0.06f))
        drawText("NIVEL ${info.level} · ${info.rank.label.uppercase(ES)}", x, top + 100f, paint(info.rank.color.toArgb(), 32f, display(700), spacing = 0.1f))
        segmentedBar(x, top + 125f, W - x - 120f, 22f, info.progress, BLUE)
        drawText("${info.xpInLevel} / ${info.xpForNext} XP", x, top + 185f, paint(MUTED, 26f, display(500)))
    }

    private fun Canvas.statBox(left: Float, top: Float, w: Float, value: String, label: String, color: Int = ICE) {
        drawRoundRect(RectF(left, top, left + w, top + 170f), 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = withAlpha(BLUE, 0.12f) })
        drawRoundRect(RectF(left, top, left + w, top + 170f), 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 2f; this.color = withAlpha(CYAN, 0.35f)
        })
        val vp = paint(color, 58f, display(800), Paint.Align.CENTER)
        drawText(fit(value, vp, w - 24f), left + w / 2, top + 92f, vp)
        drawText(label.uppercase(ES), left + w / 2, top + 140f, paint(MUTED, 24f, display(600), Paint.Align.CENTER, 0.12f))
    }

    private fun kg(w: Double) = if (w % 1.0 == 0.0) "${w.toInt()} kg" else "%.1f kg".format(ES, w)

    // ---------- Tarjetas ----------

    fun render(card: ShareCard, data: AppData): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        when (card) {
            is ShareCard.Workout -> c.workout(card.log, data)
            is ShareCard.LevelUp -> c.levelUp(card, data)
            is ShareCard.Record -> c.record(card, data)
            ShareCard.Profile -> c.profile(data)
        }
        return bmp
    }

    private fun Canvas.workout(log: WorkoutLog, data: AppData) {
        frame(BLUE)
        glowText("ENTRENO", W / 2f, 300f, paint(ICE, 92f, display(900), Paint.Align.CENTER, 0.08f), BLUE)
        glowText("COMPLETADO", W / 2f, 400f, paint(ICE, 92f, display(900), Paint.Align.CENTER, 0.08f), BLUE)
        val sub = paint(CYAN, 36f, Typeface.DEFAULT_BOLD, Paint.Align.CENTER)
        drawText(fit(log.routineName, sub, W - 260f), W / 2f, 462f, sub)

        val volume = log.sets.sumOf { it.reps * it.weight }
        val w = (W - 240f - 40f) / 3
        statBox(120f, 490f, w, "${(log.durationSec / 60).coerceAtLeast(1)}′", "minutos")
        statBox(140f + w, 490f, w, "${log.sets.size}", "series")
        statBox(160f + 2 * w, 490f, w, if (volume >= 1000) "%.1f t".format(ES, volume / 1000) else "${volume.roundToInt()} kg", "volumen")

        glowText("+${log.xpEarned} XP", W / 2f, 755f, paint(ONLINE, 84f, display(900), Paint.Align.CENTER), ONLINE)

        // Logros del día: récords y sobrecargas
        val lines = log.newRecords.map { "📈 Récord · $it" } + log.overloads.map { "⏫ Sobrecarga · $it" }
        val lp = paint(ICE, 34f)
        var y = 835f
        if (lines.isEmpty()) {
            drawText("“${Gamification.levelInfo(data.xp).rank.motto}”", W / 2f, y + 10f, paint(MUTED, 34f, Typeface.create(Typeface.DEFAULT, Typeface.ITALIC), Paint.Align.CENTER))
        } else {
            lines.take(3).forEach { drawText(fit(it, lp, W - 280f), 140f, y, lp); y += 52f }
            if (lines.size > 3) drawText("y ${lines.size - 3} más…", 140f, y, paint(MUTED, 30f))
        }
        playerBlock(data, 1000f)
    }

    private fun Canvas.levelUp(card: ShareCard.LevelUp, data: AppData) {
        val accent = card.rank.color.toArgb()
        frame(accent)
        glowText(if (card.rankChanged) "¡NUEVO RANGO!" else "¡SUBIDA DE NIVEL!", W / 2f, 290f, paint(ICE, 72f, display(900), Paint.Align.CENTER, 0.06f), accent)
        emblem(card.rank, 460f, (W - 460f) / 2, 330f)
        glowText("NIVEL ${card.level}", W / 2f, 880f, paint(ICE, 110f, display(900), Paint.Align.CENTER, 0.04f), BLUE)
        drawText("${card.rank.label.uppercase(ES)} · ${card.rank.title.uppercase(ES)}", W / 2f, 960f, paint(accent, 40f, display(700), Paint.Align.CENTER, 0.1f))
        drawText("“${card.rank.motto}”", W / 2f, 1030f, paint(MUTED, 36f, Typeface.create(Typeface.DEFAULT, Typeface.ITALIC), Paint.Align.CENTER))
        val name = data.profile.name.ifBlank { "Jugador" }
        drawText(fit(name, paint(ICE, 40f, display(700), Paint.Align.CENTER), W - 300f), W / 2f, 1140f, paint(ICE, 40f, display(700), Paint.Align.CENTER, 0.06f))
        drawText("Clase: ${data.profile.goal.playerClass}", W / 2f, 1190f, paint(CYAN, 30f, display(500), Paint.Align.CENTER, 0.06f))
    }

    private fun Canvas.record(card: ShareCard.Record, data: AppData) {
        frame(GOLD)
        glowText("RÉCORD PERSONAL", W / 2f, 300f, paint(ICE, 70f, display(900), Paint.Align.CENTER, 0.06f), GOLD)
        drawText("📈", W / 2f, 450f, paint(ICE, 110f, align = Paint.Align.CENTER))
        val ep = paint(CYAN, 52f, Typeface.DEFAULT_BOLD, Paint.Align.CENTER)
        drawText(fit(card.exerciseName, ep, W - 260f), W / 2f, 560f, ep)
        val main = if (card.weight > 0) "${kg(card.weight)} × ${card.reps}" else "${card.reps} reps"
        glowText(main, W / 2f, 700f, paint(GOLD, 110f, display(900), Paint.Align.CENTER), GOLD)
        if (card.weight > 0) drawText("1RM estimado: ${kg(Math.round(card.oneRm * 10) / 10.0)}", W / 2f, 790f, paint(ICE, 40f, display(600), Paint.Align.CENTER, 0.04f))
        drawText("Sin límites. Solo progreso.", W / 2f, 880f, paint(MUTED, 34f, Typeface.create(Typeface.DEFAULT, Typeface.ITALIC), Paint.Align.CENTER))
        playerBlock(data, 1000f)
    }

    private fun Canvas.profile(data: AppData) {
        val info = Gamification.levelInfo(data.xp)
        frame(info.rank.color.toArgb())
        glowText("FICHA DEL JUGADOR", W / 2f, 270f, paint(ICE, 60f, display(900), Paint.Align.CENTER, 0.08f), BLUE)
        playerBlock(data, 310f, info)
        drawText("CLASE: ${data.profile.goal.playerClass.uppercase(ES)}  ·  ${com.fitrank.app.logic.Titles.active(data).uppercase(ES)}", 120f, 565f, paint(CYAN, 28f, display(600), spacing = 0.08f))

        // Atributos
        var y = 590f
        PlayerSystem.attributes(data, LocalDate.now()).forEach { a ->
            drawText("${a.icon}  ${a.name}", 120f, y + 40f, paint(ICE, 36f, Typeface.DEFAULT_BOLD))
            drawText("LV ${a.level}", W - 120f, y + 40f, paint(CYAN, 34f, display(800), Paint.Align.RIGHT))
            segmentedBar(120f, y + 60f, W - 240f, 16f, a.progress, BLUE)
            y += 100f
        }
        val streak = Gamification.weeklyStreak(data.logs, data.profile.trainingDays.size, LocalDate.now())
        val w = (W - 240f - 40f) / 3
        statBox(120f, 1010f, w, "${data.logs.size}", "entrenos")
        statBox(140f + w, 1010f, w, "$streak sem", "racha", ONLINE)
        statBox(160f + 2 * w, 1010f, w, "${data.logs.sumOf { it.newRecords.size }}", "récords", GOLD)
    }
}
