package com.fitrank.app.logic

import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Muscle
import com.fitrank.app.data.Routine
import com.fitrank.app.data.RoutineExercise
import com.fitrank.app.data.UserProfile
import java.util.UUID

/**
 * Genera un plan semanal a partir de los músculos y días elegidos:
 * reparte cada músculo ~2 veces por semana en días no consecutivos
 * y elige los ejercicios recomendados según nivel y objetivo.
 */
object RoutineGenerator {

    private val bigMuscles = setOf(Muscle.PECHO, Muscle.ESPALDA, Muscle.CUADRICEPS, Muscle.ISQUIOS, Muscle.GLUTEOS)
    private const val MAX_EXERCISES_PER_DAY = 7

    fun generate(profile: UserProfile): List<Routine> {
        val days = profile.trainingDays.sorted()
        val muscles = profile.muscles.sortedBy { it.ordinal }
        if (days.isEmpty() || muscles.isEmpty()) return emptyList()

        val frequency = if (days.size >= 2) 2 else 1
        val plan = days.associateWith { mutableListOf<Muscle>() }

        // Los músculos grandes primero, para que se repartan mejor.
        val order = muscles.sortedByDescending { it in bigMuscles }
        for (muscle in order) {
            val used = mutableListOf<Int>()
            repeat(frequency) {
                val candidate = days
                    .filter { it !in used }
                    .minWithOrNull(
                        compareBy<Int> { d -> if (used.any { u -> isAdjacent(u, d) }) 1 else 0 }
                            .thenBy { d -> plan.getValue(d).size }
                            .thenBy { d -> used.minOfOrNull { u -> -circularDistance(u, d) } ?: 0 }
                    )
                if (candidate != null) {
                    plan.getValue(candidate) += muscle
                    used += candidate
                }
            }
        }

        val occurrence = mutableMapOf<Muscle, Int>()
        val letters = "ABCDEFG"
        return days.filter { plan.getValue(it).isNotEmpty() }.mapIndexed { index, day ->
            val dayMuscles = plan.getValue(day).sortedBy { it.ordinal }
            val perMuscle = if (dayMuscles.size <= 3) 2 else 1
            val exercises = mutableListOf<RoutineExercise>()
            // Grandes primero dentro de la sesión.
            for (m in dayMuscles.sortedByDescending { it in bigMuscles }) {
                val options = ExerciseCatalog.recommended(m, profile.level)
                val occ = occurrence.getOrDefault(m, 0)
                occurrence[m] = occ + 1
                val count = if (m in bigMuscles) perMuscle else 1
                for (i in 0 until count) {
                    if (options.isEmpty()) break
                    val ex = options[(occ * count + i) % options.size]
                    if (exercises.none { it.exerciseId == ex.id }) {
                        val compoundRest = if (ex.compound) profile.goal.restSec else (profile.goal.restSec * 0.7).toInt()
                        exercises += RoutineExercise(
                            exerciseId = ex.id,
                            sets = if (ex.compound) profile.goal.sets else (profile.goal.sets - 1).coerceAtLeast(3),
                            reps = if (ex.id == "plancha") 30 else if (ex.compound) profile.goal.reps else profile.goal.reps + 2,
                            restSec = compoundRest,
                        )
                    }
                }
            }
            Routine(
                id = UUID.randomUUID().toString(),
                name = "Día ${letters[index]} · " + dayMuscles.joinToString(", ") { it.label },
                days = setOf(day),
                exercises = exercises.take(MAX_EXERCISES_PER_DAY),
            )
        }
    }

    private fun circularDistance(a: Int, b: Int): Int {
        val d = kotlin.math.abs(a - b)
        return minOf(d, 7 - d)
    }

    private fun isAdjacent(a: Int, b: Int) = circularDistance(a, b) <= 1
}
