package com.fitrank.app.logic

import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Muscle
import com.fitrank.app.data.Routine
import com.fitrank.app.data.RoutineExercise
import com.fitrank.app.data.SplitType
import com.fitrank.app.data.UserProfile
import com.fitrank.app.data.excludedExercises
import com.fitrank.app.data.extraRestSec
import java.util.UUID

/**
 * Genera el plan semanal según la división elegida y el lugar de entrenamiento:
 * - Personalizado: reparte los músculos elegidos ~2 veces por semana en días no consecutivos.
 * - Push/Pull/Pierna, Superior/Brazos/Inferior, Torso/Pierna, Cuerpo completo:
 *   asigna las sesiones de la división a los días elegidos en orden y las repite si hay más días.
 * Los ejercicios se eligen entre los disponibles en el lugar (gimnasio o casa) y el nivel de la persona,
 * y varían cuando una sesión o un músculo se repite en la semana.
 */
object RoutineGenerator {

    private val bigMuscles = setOf(Muscle.PECHO, Muscle.ESPALDA, Muscle.CUADRICEPS, Muscle.ISQUIOS, Muscle.GLUTEOS)
    private const val MAX_EXERCISES_PER_DAY = 7

    fun generate(profile: UserProfile): List<Routine> {
        val days = profile.trainingDays.sorted()
        if (days.isEmpty()) return emptyList()
        return if (profile.split == SplitType.PERSONALIZADO) generateCustom(profile, days) else generateSplit(profile, days)
    }

    private fun generateSplit(profile: UserProfile, days: List<Int>): List<Routine> {
        val sessions = profile.split.days
        val occurrence = mutableMapOf<Muscle, Int>()
        val sessionCount = mutableMapOf<String, Int>()
        return days.mapIndexed { i, day ->
            val session = sessions[i % sessions.size]
            val n = sessionCount.getOrDefault(session.name, 0)
            sessionCount[session.name] = n + 1
            val letter = if (days.size > sessions.size) " ${"ABC"[n.coerceAtMost(2)]}" else ""
            Routine(
                id = UUID.randomUUID().toString(),
                name = "${session.name}$letter · " + session.muscles.joinToString(", ") { it.label },
                days = setOf(day),
                exercises = buildExercises(profile, session.muscles, occurrence),
            )
        }
    }

    private fun generateCustom(profile: UserProfile, days: List<Int>): List<Routine> {
        val muscles = profile.muscles.sortedBy { it.ordinal }
        if (muscles.isEmpty()) return emptyList()
        val frequency = if (days.size >= 2) 2 else 1
        val plan = days.associateWith { mutableListOf<Muscle>() }

        // Los músculos grandes primero, para que se repartan mejor.
        for (muscle in muscles.sortedByDescending { it in bigMuscles }) {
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
            Routine(
                id = UUID.randomUUID().toString(),
                name = "Día ${letters[index]} · " + dayMuscles.joinToString(", ") { it.label },
                days = setOf(day),
                exercises = buildExercises(profile, dayMuscles, occurrence),
            )
        }
    }

    private fun buildExercises(profile: UserProfile, dayMuscles: List<Muscle>, occurrence: MutableMap<Muscle, Int>): List<RoutineExercise> {
        val perBigMuscle = when {
            dayMuscles.size <= 4 -> 2
            else -> 1
        }
        val exercises = mutableListOf<RoutineExercise>()
        // Grandes primero dentro de la sesión.
        for (m in dayMuscles.sortedByDescending { it in bigMuscles }) {
            val options = ExerciseCatalog.recommended(m, profile.level, profile.place, profile.excludedExercises)
            if (options.isEmpty()) continue
            val occ = occurrence.getOrDefault(m, 0)
            occurrence[m] = occ + 1
            // En sesiones con pocos músculos (p. ej. "Brazos"), también 2 ejercicios para los pequeños.
            val count = if (m in bigMuscles || dayMuscles.size <= 3) perBigMuscle else 1
            for (i in 0 until count) {
                val ex = options[(occ * count + i) % options.size]
                if (exercises.none { it.exerciseId == ex.id }) {
                    exercises += RoutineExercise(
                        exerciseId = ex.id,
                        sets = if (ex.compound) profile.goal.sets else (profile.goal.sets - 1).coerceAtLeast(3),
                        reps = when {
                            ex.isTimed -> 30
                            ex.compound -> profile.goal.reps
                            else -> profile.goal.reps + 2
                        },
                        restSec = (if (ex.compound) profile.goal.restSec else (profile.goal.restSec * 0.7).toInt()) + profile.extraRestSec,
                    )
                }
            }
        }
        return exercises.take(MAX_EXERCISES_PER_DAY)
    }

    private fun circularDistance(a: Int, b: Int): Int {
        val d = kotlin.math.abs(a - b)
        return minOf(d, 7 - d)
    }

    private fun isAdjacent(a: Int, b: Int) = circularDistance(a, b) <= 1
}
