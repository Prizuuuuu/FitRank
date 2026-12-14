package com.fitrank.app.logic

import com.fitrank.app.data.AppData
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Routine
import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.sqrt

/** Atributo del jugador calculado a partir del historial. */
data class Attribute(val name: String, val icon: String, val level: Int, val progress: Float, val description: String)

/** Objetivo de la misión diaria. */
data class QuestObjective(
    val id: String,
    val title: String,
    val detail: String,
    val xp: Int,
    val done: Boolean,
    /** Se completa automáticamente (al registrar un entreno), no a mano. */
    val automatic: Boolean = false,
)

data class DailyQuest(val number: Int, val isTrainingDay: Boolean, val routine: Routine?, val objectives: List<QuestObjective>) {
    val completed: Int get() = objectives.count { it.done }
    val totalXp: Int get() = objectives.sumOf { it.xp }
    val allDone: Boolean get() = objectives.all { it.done }
}

object PlayerSystem {

    const val HABIT_XP = 10
    /** XP extra al reclamar la misión diaria completa. */
    const val QUEST_BONUS_XP = 50

    /** Nivel de atributo: cada nivel cuesta 25·n XP más que el anterior. */
    private fun attrLevel(xp: Double): Pair<Int, Float> {
        val n = floor((-1 + sqrt(1 + 8 * xp / 25.0)) / 2).toInt()   // 25·n(n+1)/2 <= xp
        val base = 25.0 * n * (n + 1) / 2
        val next = 25.0 * (n + 1)
        return (n + 1) to ((xp - base) / next).toFloat().coerceIn(0f, 1f)
    }

    fun attributes(data: AppData, today: LocalDate): List<Attribute> {
        val sets = data.logs.flatMap { it.sets }
        val compoundVolume = sets.filter { ExerciseCatalog.get(it.exerciseId)?.compound == true }.sumOf { it.reps * it.weight }
        val reps = sets.sumOf { it.reps }
        val streak = Gamification.weeklyStreak(data.logs, data.profile.trainingDays.size, today)
        val records = data.logs.sumOf { it.newRecords.size }
        val habits = data.questChecks.values.sumOf { it.size }

        fun attr(name: String, icon: String, xp: Double, desc: String): Attribute {
            val (lvl, prog) = attrLevel(xp)
            return Attribute(name, icon, lvl, prog, desc)
        }
        return listOf(
            attr("Fuerza", "⚔️", compoundVolume / 150, "Sube con el volumen en ejercicios compuestos"),
            attr("Resistencia", "🛡️", reps / 6.0, "Sube con cada repetición"),
            attr("Constancia", "🔥", data.logs.size * 20.0 + streak * 40.0, "Sube con entrenos y rachas"),
            attr("Voluntad", "🧠", records * 30.0 + habits * 6.0, "Sube con récords y misiones diarias"),
        )
    }

    private val restDayHabits = listOf(
        Triple("walk", "Camina 20 minutos", "Descanso activo para recuperar"),
        Triple("stretch", "Estira 10 minutos", "Movilidad de cadera, hombros y espalda"),
        Triple("water", "Bebe 2 litros de agua", "Hidratación para recuperar"),
        Triple("sleep", "Duerme 7 horas o más", "El músculo crece mientras descansas"),
    )
    private val trainingDayHabits = listOf(
        Triple("water", "Bebe 2 litros de agua", "Sobre todo alrededor del entreno"),
        Triple("protein", "Alcanza tu proteína", "1,6-2,2 g por kg de peso"),
        Triple("sleep", "Duerme 7 horas o más", "Para rendir mañana"),
    )

    fun dailyQuest(data: AppData, today: LocalDate): DailyQuest {
        val key = today.toString()
        val checks = data.questChecks[key].orEmpty()
        val routine = data.routines.firstOrNull { today.dayOfWeek.value in it.days }
        val todayLogs = data.logs.filter { it.localDate() == today }
        val objectives = mutableListOf<QuestObjective>()
        if (routine != null) {
            val planned = routine.exercises.sumOf { it.sets }
            val doneSets = todayLogs.sumOf { it.sets.size }
            objectives += QuestObjective(
                "workout", "Completa el entreno · ${routine.name.substringBefore(" ·")}",
                "Series: ${doneSets.coerceAtMost(planned)} / $planned", 50 + planned * 10,
                done = doneSets >= planned || (todayLogs.isNotEmpty() && doneSets >= planned * 0.8), automatic = true,
            )
        } else if (todayLogs.isNotEmpty()) {
            objectives += QuestObjective("workout", "Entreno extra", "¡Hoy no tocaba y entrenaste!", 0, done = true, automatic = true)
        }
        val habits = if (routine != null) trainingDayHabits else restDayHabits
        val steps = data.health.steps.takeIf { data.health.enabled && data.health.stepsDate == key }
        habits.forEach { (id, title, detail) ->
            // Con Health Connect, el paseo muestra los pasos de hoy (y se completa solo al llegar a la meta).
            val d = if (id == "walk" && steps != null) "👣 ${"%,d".format(java.util.Locale("es", "ES"), steps)} / ${"%,d".format(java.util.Locale("es", "ES"), HealthSync.STEP_GOAL)} pasos" else detail
            objectives += QuestObjective(id, title, d, HABIT_XP, id in checks)
        }

        val activeDays = (data.questChecks.filterValues { it.isNotEmpty() }.keys + data.logs.map { it.localDate().toString() }).toSet()
        val number = activeDays.count { it < key } + 1
        return DailyQuest(number, routine != null, routine, objectives)
    }
}
