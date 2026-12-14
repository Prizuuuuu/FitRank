package com.fitrank.app.logic

import com.fitrank.app.data.AppData
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Muscle
import com.fitrank.app.data.SetLog
import com.fitrank.app.data.WorkoutLog
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** Evento de la semana: da XP extra en algo concreto y propone desafíos relacionados. */
enum class WeeklyEvent(
    val label: String,
    val emoji: String,
    val description: String,
    /** Título que se gana al completar todos los desafíos de la semana. */
    val title: String,
    val muscles: Set<Muscle> = emptySet(),
    val multiplier: Double = 1.0,
) {
    PIERNAS("Semana de piernas", "🦵", "Doble XP en cada serie de cuádriceps, isquios, glúteos y gemelos.", "Piernas de Acero",
        setOf(Muscle.CUADRICEPS, Muscle.ISQUIOS, Muscle.GLUTEOS, Muscle.GEMELOS), 2.0),
    EMPUJE("Semana del empuje", "🛡️", "XP ×1,5 en pecho, hombros y tríceps.", "Ariete",
        setOf(Muscle.PECHO, Muscle.HOMBROS, Muscle.TRICEPS), 1.5),
    VOLUMEN("Maratón de volumen", "🏋️", "XP de volumen ×2: cada kilo cuenta el doble.", "Titán del Volumen", multiplier = 2.0),
    TIRON("Semana del tirón", "🦅", "XP ×1,5 en espalda y bíceps.", "Garra de Hierro",
        setOf(Muscle.ESPALDA, Muscle.BICEPS), 1.5),
    RECORDS("Caza de récords", "📈", "Cada récord personal da el doble de XP.", "Cazador de Récords", multiplier = 2.0),
    NUCLEO("Núcleo de acero", "🧱", "Triple XP en las series de abdomen.", "Núcleo Indestructible", setOf(Muscle.ABDOMEN), 3.0),
    DISCIPLINA("Semana de la disciplina", "🔥", "+40 XP extra por cada entreno de la semana.", "Disciplina de Hierro"),
}

data class Challenge(
    val id: String,
    val emoji: String,
    val title: String,
    val progress: Int,
    val target: Int,
    val xp: Int,
    val claimed: Boolean,
) {
    val done: Boolean get() = progress >= target
    val fraction: Float get() = (progress.toFloat() / target).coerceIn(0f, 1f)
}

object Events {
    const val WEEK_BONUS_XP = 200

    fun monday(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Identificador de la semana ISO, p. ej. "2026-W50". */
    fun weekId(date: LocalDate): String =
        "%d-W%02d".format(date.get(IsoFields.WEEK_BASED_YEAR), date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))

    private fun weekIndex(date: LocalDate): Long = Math.floorDiv(monday(date).toEpochDay(), 7L)

    /** El evento rota cada lunes; es el mismo para todos los jugadores. */
    fun eventFor(date: LocalDate): WeeklyEvent {
        val all = WeeklyEvent.entries
        return all[Math.floorMod(weekIndex(date), all.size.toLong()).toInt()]
    }

    fun daysLeft(date: LocalDate): Int = 7 - date.dayOfWeek.value + 1

    private fun weekLogs(data: AppData, date: LocalDate): List<WorkoutLog> {
        val from = monday(date)
        val to = from.plusDays(6)
        return data.logs.filter { val d = it.localDate(); !d.isBefore(from) && !d.isAfter(to) }
    }

    private fun setsFor(logs: List<WorkoutLog>, muscles: Set<Muscle>) =
        logs.flatMap { it.sets }.count { ExerciseCatalog.get(it.exerciseId)?.muscle in muscles }

    private fun roundTo(x: Double, step: Int) = ((x / step).roundToInt() * step).coerceAtLeast(step)

    /** Los 3 desafíos de la semana: entrenos, uno del evento y uno rotativo. */
    fun challenges(data: AppData, date: LocalDate): List<Challenge> {
        val week = weekId(date)
        val logs = weekLogs(data, date)
        val event = eventFor(date)
        val days = data.profile.trainingDays.size.coerceIn(2, 6)
        fun c(id: String, emoji: String, title: String, progress: Int, target: Int, xp: Int) =
            Challenge(id, emoji, title, progress.coerceAtMost(target), target, xp, "$week:$id" in data.claimedChallenges)

        val workoutsDone = logs.map { it.localDate() }.distinct().size
        val list = mutableListOf(c("workouts", "⚔️", "Completa $days entrenos esta semana", workoutsDone, days, 40 * days))

        list += when (event) {
            WeeklyEvent.PIERNAS, WeeklyEvent.EMPUJE, WeeklyEvent.TIRON, WeeklyEvent.NUCLEO -> {
                val perDay = if (event == WeeklyEvent.NUCLEO) 4 else 7
                val target = (days * perDay).coerceAtLeast(10)
                val group = when (event) {
                    WeeklyEvent.PIERNAS -> "de pierna"; WeeklyEvent.EMPUJE -> "de empuje"
                    WeeklyEvent.TIRON -> "de tirón"; else -> "de abdomen"
                }
                c("event_sets", event.emoji, "Haz $target series $group", setsFor(logs, event.muscles), target, 150)
            }
            WeeklyEvent.VOLUMEN -> {
                // Objetivo: un 15 % más que tu media de las 4 semanas anteriores.
                val prev = (1..4).map { w ->
                    val d = date.minusWeeks(w.toLong())
                    weekLogs(data, d).flatMap { it.sets }.sumOf { it.reps * it.weight }
                }
                val avg = prev.average()
                if (avg < 500) {
                    val target = days * 15
                    c("event_sets", event.emoji, "Completa $target series", logs.sumOf { it.sets.size }, target, 150)
                } else {
                    val target = roundTo(avg * 1.15, 500)
                    val vol = logs.flatMap { it.sets }.sumOf { it.reps * it.weight }.roundToInt()
                    c("event_volume", event.emoji, "Levanta %,d kg de volumen".format(target).replace(',', '.'), vol, target, 150)
                }
            }
            WeeklyEvent.RECORDS -> c("event_records", event.emoji, "Bate 2 récords personales", logs.sumOf { it.newRecords.size }, 2, 150)
            WeeklyEvent.DISCIPLINA -> {
                val questDays = data.questClaimed.count { runCatching { LocalDate.parse(it) }.getOrNull()?.let { d -> monday(d) == monday(date) } == true }
                c("event_quests", event.emoji, "Completa la misión diaria 4 días", questDays, 4, 150)
            }
        }

        // Tercer desafío: rota cada semana entre varios tipos.
        val rotating = listOf("overloads", "muscles", "quests", "weight")
            .filterNot { event == WeeklyEvent.DISCIPLINA && it == "quests" }
        list += when (rotating[Math.floorMod(weekIndex(date), rotating.size.toLong()).toInt()]) {
            "overloads" -> c("overloads", "⏫", "Cumple 3 sobrecargas progresivas", logs.sumOf { it.overloads.size }, 3, 120)
            "muscles" -> {
                val muscles = logs.flatMap { it.sets }.mapNotNull { ExerciseCatalog.get(it.exerciseId)?.muscle }.distinct().size
                c("muscles", "🧍", "Trabaja 8 grupos musculares distintos", muscles, 8, 120)
            }
            "quests" -> {
                val questDays = data.questClaimed.count { runCatching { LocalDate.parse(it) }.getOrNull()?.let { d -> monday(d) == monday(date) } == true }
                c("quests", "✅", "Completa la misión diaria 3 días", questDays, 3, 120)
            }
            else -> {
                val from = monday(date)
                val weighed = data.weightLog.any {
                    val d = java.time.Instant.ofEpochMilli(it.dateMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                    !d.isBefore(from) && !d.isAfter(from.plusDays(6))
                }
                c("weight", "⚖️", "Registra tu peso esta semana", if (weighed) 1 else 0, 1, 60)
            }
        }
        return list
    }

    /** XP extra del evento para un entreno recién terminado (o null si no aplica). */
    fun workoutBonus(event: WeeklyEvent, sets: List<SetLog>, breakdown: XpBreakdown): Pair<String, Int>? {
        val xp = when (event) {
            WeeklyEvent.PIERNAS, WeeklyEvent.EMPUJE, WeeklyEvent.TIRON, WeeklyEvent.NUCLEO -> {
                val n = sets.count { ExerciseCatalog.get(it.exerciseId)?.muscle in event.muscles }
                (n * 10 * (event.multiplier - 1)).roundToInt()
            }
            WeeklyEvent.VOLUMEN -> breakdown.lines.firstOrNull { it.first.startsWith("Volumen") }?.second ?: 0
            WeeklyEvent.RECORDS -> breakdown.lines.filter { it.first.startsWith("Récord") }.sumOf { it.second }
            WeeklyEvent.DISCIPLINA -> 40
        }
        return if (xp > 0) "${event.emoji} ${event.label}" to xp else null
    }
}

/** Títulos que se pueden mostrar junto al nombre. */
object Titles {
    data class Title(val name: String, val source: String)

    fun available(data: AppData): List<Title> {
        val level = Gamification.levelInfo(data.xp).level
        val ranks = Rank.entries.filter { level >= it.minLevel }.map { Title(it.title, "Rango ${it.label}") }
        val events = WeeklyEvent.entries.filter { it.title in data.eventTitles }.map { Title(it.title, it.label) }
        val achievements = buildList {
            if ("w100" in data.unlockedAchievements) add(Title("Centurión", "Logro: 100 entrenos"))
            if ("streak12" in data.unlockedAchievements) add(Title("Inquebrantable", "Logro: 12 semanas de racha"))
            if ("pr25" in data.unlockedAchievements) add(Title("Rompe-récords", "Logro: 25 récords"))
            if ("over50" in data.unlockedAchievements) add(Title("Progresión Infinita", "Logro: 50 sobrecargas"))
        }
        return ranks + events + achievements
    }

    /** Título activo: el elegido si sigue disponible; si no, el del rango actual. */
    fun active(data: AppData): String {
        val chosen = data.activeTitle
        if (chosen != null && available(data).any { it.name == chosen }) return chosen
        return Gamification.levelInfo(data.xp).rank.title
    }
}
