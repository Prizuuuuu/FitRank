package com.fitrank.app.logic

import androidx.compose.ui.graphics.Color
import com.fitrank.app.data.AppData
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.SetLog
import com.fitrank.app.data.WorkoutLog
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/** Rangos (ligas) que se desbloquean subiendo de nivel. */
enum class Rank(val label: String, val minLevel: Int, val color: Color, val emoji: String, val title: String, val motto: String) {
    HIERRO("Hierro", 1, Color(0xFF8D99A6), "⚙️", "El Iniciado", "Tu camino comienza."),
    BRONCE("Bronce", 5, Color(0xFFCD7F32), "🥉", "El Persistente", "La constancia ya es tu arma."),
    PLATA("Plata", 10, Color(0xFFC0C7D0), "🥈", "El Forjado", "El hierro te ha dado forma."),
    ORO("Oro", 15, Color(0xFFFFC94D), "🥇", "El Imparable", "Nada frena tu progreso."),
    PLATINO("Platino", 20, Color(0xFF5ED6C8), "💠", "El Titán", "Tu fuerza inspira a otros."),
    DIAMANTE("Diamante", 30, Color(0xFF7AB8FF), "💎", "El Inquebrantable", "Disciplina pura."),
    MAESTRO("Maestro", 40, Color(0xFFC77DFF), "🔮", "El Arquitecto", "Diseñas tu propio cuerpo."),
    LEYENDA("Leyenda", 50, Color(0xFFFF5A5A), "👑", "La Leyenda", "Tu nombre queda en el muro.");

    val next: Rank? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun forLevel(level: Int): Rank = entries.last { level >= it.minLevel }
    }
}

data class LevelInfo(val level: Int, val xpInLevel: Int, val xpForNext: Int, val rank: Rank) {
    val progress: Float get() = if (xpForNext == 0) 1f else xpInLevel.toFloat() / xpForNext
}

data class Achievement(val id: String, val title: String, val description: String, val emoji: String)

data class LeagueEntry(val name: String, val xp: Int, val isUser: Boolean)

data class XpBreakdown(val total: Int, val lines: List<Pair<String, Int>>, val newRecords: List<String>)

object Gamification {

    /** XP necesaria para pasar del nivel [level] al siguiente. Crece suavemente. */
    fun xpToNext(level: Int): Int = (100 * level.toDouble().pow(1.35)).roundToInt()

    fun levelInfo(totalXp: Int): LevelInfo {
        var level = 1
        var remaining = totalXp
        while (remaining >= xpToNext(level)) {
            remaining -= xpToNext(level)
            level++
        }
        return LevelInfo(level, remaining, xpToNext(level), Rank.forLevel(level))
    }

    /** 1RM estimado (fórmula de Epley). Para ejercicios sin peso se usan las repeticiones. */
    fun estimated1RM(set: SetLog): Double =
        if (set.weight <= 0.0) set.reps.toDouble() else set.weight * (1 + set.reps / 30.0)

    /** Mejor marca histórica por ejercicio. */
    fun personalBests(logs: List<WorkoutLog>): Map<String, Double> {
        val best = mutableMapOf<String, Double>()
        logs.flatMap { it.sets }.forEach { s ->
            val v = estimated1RM(s)
            if (v > (best[s.exerciseId] ?: 0.0)) best[s.exerciseId] = v
        }
        return best
    }

    /** Calcula la XP ganada por un entreno, incluidos récords y bonus de racha. */
    fun xpForWorkout(sets: List<SetLog>, previousLogs: List<WorkoutLog>, weeklyTarget: Int, today: LocalDate): XpBreakdown {
        val lines = mutableListOf<Pair<String, Int>>()
        if (sets.isEmpty()) return XpBreakdown(0, emptyList(), emptyList())

        lines += "Entreno completado" to 50
        lines += "${sets.size} series × 10" to sets.size * 10
        val volume = sets.sumOf { it.reps * it.weight }
        val volumeXp = (volume / 100).roundToInt().coerceAtMost(150)
        if (volumeXp > 0) lines += "Volumen (${volume.roundToInt()} kg)" to volumeXp

        val bests = personalBests(previousLogs)
        val records = sets.groupBy { it.exerciseId }.mapNotNull { (id, s) ->
            val top = s.maxOf { estimated1RM(it) }
            val prev = bests[id]
            if (prev != null && top > prev + 0.01) id else null
        }
        if (records.isNotEmpty()) lines += "Récords personales × ${records.size}" to records.size * 100

        val streak = weeklyStreak(previousLogs, weeklyTarget, today)
        if (streak > 0) lines += "Racha de $streak semanas" to (streak * 10).coerceAtMost(100)

        val alreadyToday = previousLogs.any { it.localDate() == today }
        if (alreadyToday) {
            // Evita farmear XP repitiendo entrenos el mismo día.
            lines.replaceAll { it.first to it.second / 2 }
            lines += "Segundo entreno del día (½ XP)" to 0
        }
        return XpBreakdown(lines.sumOf { it.second }, lines, records.mapNotNull { ExerciseCatalog.get(it)?.name })
    }

    /** Semanas consecutivas (hasta la anterior) en las que se cumplió el objetivo de días. */
    fun weeklyStreak(logs: List<WorkoutLog>, weeklyTarget: Int, today: LocalDate): Int {
        val target = weeklyTarget.coerceAtLeast(1)
        val perWeek = logs.groupBy { weekKey(it.localDate()) }.mapValues { (_, l) -> l.map { it.localDate() }.distinct().size }
        var week = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        // Si esta semana ya se cumplió cuenta; si no, empezamos por la anterior.
        var streak = 0
        if ((perWeek[weekKey(week)] ?: 0) >= target) streak++
        week = week.minusWeeks(1)
        while ((perWeek[weekKey(week)] ?: 0) >= target) {
            streak++
            week = week.minusWeeks(1)
        }
        return streak
    }

    fun workoutsThisWeek(logs: List<WorkoutLog>, today: LocalDate): Int =
        logs.filter { weekKey(it.localDate()) == weekKey(today) }.map { it.localDate() }.distinct().size

    fun weekKey(date: LocalDate): Int = date.get(IsoFields.WEEK_BASED_YEAR) * 100 + date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

    // ---------------- Liga semanal ----------------

    private val rivalNames = listOf(
        "Laura_Squat", "Dani Press", "Marta Fit", "Hulk_Javi", "Sofía Power", "Carlos 100kg",
        "Lucía Run", "Pablo Iron", "Andrea Glute", "Raúl Deadlift", "Elena Core", "Iván Pump",
    )

    /**
     * Liga semanal: compites por XP de la semana contra rivales virtuales de tu mismo rango.
     * Su XP se genera de forma determinista (misma semana = mismos rivales) y avanza con los días.
     */
    fun weeklyLeague(data: AppData, today: LocalDate, userName: String): List<LeagueEntry> {
        val rank = levelInfo(data.xp).rank
        val key = weekKey(today)
        val rnd = Random(key * 31 + rank.ordinal)
        val dayFraction = today.dayOfWeek.value / 7.0
        val base = 250 + rank.ordinal * 90
        val rivals = rivalNames.shuffled(rnd).take(9).map { name ->
            val weeklyTotal = (base * (0.3 + rnd.nextDouble() * 1.7)).roundToInt()
            LeagueEntry(name, (weeklyTotal * dayFraction).roundToInt(), false)
        }
        val userXp = data.logs.filter { weekKey(it.localDate()) == key }.sumOf { it.xpEarned }
        return (rivals + LeagueEntry(userName.ifBlank { "Tú" }, userXp, true)).sortedByDescending { it.xp }
    }

    // ---------------- Logros ----------------

    val achievements = listOf(
        Achievement("first", "Primer paso", "Completa tu primer entreno", "🎯"),
        Achievement("w10", "Constante", "Completa 10 entrenos", "🔥"),
        Achievement("w50", "Imparable", "Completa 50 entrenos", "🚀"),
        Achievement("w100", "Centurión", "Completa 100 entrenos", "🏛️"),
        Achievement("pr1", "Récord", "Bate tu primer récord personal", "📈"),
        Achievement("pr25", "Rompe-récords", "Bate 25 récords personales", "💥"),
        Achievement("streak4", "Un mes sin fallar", "Racha de 4 semanas cumpliendo tu objetivo", "📅"),
        Achievement("streak12", "Trimestre de hierro", "Racha de 12 semanas", "🗓️"),
        Achievement("vol10", "10 toneladas", "Levanta 10.000 kg en total", "🏋️"),
        Achievement("vol100", "100 toneladas", "Levanta 100.000 kg en total", "🦍"),
        Achievement("lvl10", "Plata", "Alcanza el nivel 10", "🥈"),
        Achievement("lvl20", "Platino", "Alcanza el nivel 20", "💠"),
        Achievement("allmuscles", "Cuerpo completo", "Entrena los 10 grupos musculares", "🧍"),
        Achievement("over10", "Siempre a más", "Cumple 10 sobrecargas progresivas", "⏫"),
        Achievement("over50", "Progresión infinita", "Cumple 50 sobrecargas progresivas", "♾️"),
    )

    fun computeUnlocked(data: AppData, today: LocalDate): Set<String> {
        val logs = data.logs
        val totalVolume = logs.flatMap { it.sets }.sumOf { it.reps * it.weight }
        val prs = logs.sumOf { it.newRecords.size }
        val streak = weeklyStreak(logs, data.profile.trainingDays.size, today)
        val level = levelInfo(data.xp).level
        val muscles = logs.flatMap { it.sets }.mapNotNull { ExerciseCatalog.get(it.exerciseId)?.muscle }.toSet()
        return buildSet {
            if (logs.isNotEmpty()) add("first")
            if (logs.size >= 10) add("w10")
            if (logs.size >= 50) add("w50")
            if (logs.size >= 100) add("w100")
            if (prs >= 1) add("pr1")
            if (prs >= 25) add("pr25")
            if (streak >= 4) add("streak4")
            if (streak >= 12) add("streak12")
            if (totalVolume >= 10_000) add("vol10")
            if (totalVolume >= 100_000) add("vol100")
            if (level >= 10) add("lvl10")
            if (level >= 20) add("lvl20")
            if (muscles.size >= 10) add("allmuscles")
            val overloads = logs.sumOf { it.overloads.size }
            if (overloads >= 10) add("over10")
            if (overloads >= 50) add("over50")
        }
    }
}

fun WorkoutLog.localDate(): LocalDate = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()

fun daysBetween(a: LocalDate, b: LocalDate) = ChronoUnit.DAYS.between(a, b)
