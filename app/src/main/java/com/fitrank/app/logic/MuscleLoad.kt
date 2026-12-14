package com.fitrank.app.logic

import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Muscle
import com.fitrank.app.data.UserProfile
import com.fitrank.app.data.WorkoutLog
import java.time.LocalDate

/**
 * Carga de entrenamiento por músculo: cuenta series efectivas (1 por serie para el músculo
 * principal y ½ para los secundarios) en una ventana de días, y las compara con un objetivo.
 */
object MuscleLoad {

    enum class Level(val label: String) {
        NONE("Sin entrenar"), LOW("Poco"), GOOD("Bien"), OPTIMAL("Óptimo")
    }

    /** Series semanales recomendadas: ~10 para los músculos elegidos, ~6 para el resto. */
    fun weeklyTarget(muscle: Muscle, profile: UserProfile): Double =
        if (profile.muscles.isEmpty() || muscle in profile.muscles) 10.0 else 6.0

    fun target(muscle: Muscle, profile: UserProfile, days: Int): Double = weeklyTarget(muscle, profile) * days / 7.0

    /** Series efectivas por músculo en los últimos [days] días (incluido hoy). */
    fun sets(logs: List<WorkoutLog>, today: LocalDate, days: Int): Map<Muscle, Double> {
        val from = today.minusDays(days - 1L)
        val out = Muscle.entries.associateWith { 0.0 }.toMutableMap()
        logs.filter { val d = it.localDate(); !d.isBefore(from) && !d.isAfter(today) }
            .flatMap { it.sets }
            .forEach { s ->
                val ex = ExerciseCatalog.get(s.exerciseId) ?: return@forEach
                out[ex.muscle] = out.getValue(ex.muscle) + 1.0
                ex.secondary.forEach { m -> out[m] = out.getValue(m) + 0.5 }
            }
        return out
    }

    fun level(sets: Double, target: Double): Level = when {
        sets <= 0.0 -> Level.NONE
        sets < target * 0.5 -> Level.LOW
        sets < target -> Level.GOOD
        else -> Level.OPTIMAL
    }

    /** Días desde la última vez que se trabajó cada músculo como principal (null = nunca). */
    fun daysSinceTrained(logs: List<WorkoutLog>, today: LocalDate): Map<Muscle, Int?> {
        val last = mutableMapOf<Muscle, LocalDate>()
        logs.forEach { l ->
            val d = l.localDate()
            l.sets.mapNotNull { ExerciseCatalog.get(it.exerciseId)?.muscle }.distinct().forEach { m ->
                if (last[m]?.isBefore(d) != false) last[m] = d
            }
        }
        return Muscle.entries.associateWith { m -> last[m]?.let { (today.toEpochDay() - it.toEpochDay()).toInt() } }
    }

    /** Músculos que la persona quiere trabajar y no ha entrenado en la ventana, los más olvidados primero. */
    fun neglected(load: Map<Muscle, Double>, profile: UserProfile): List<Muscle> {
        val wanted = profile.muscles.ifEmpty { Muscle.entries.toSet() }
        return Muscle.entries.filter { it in wanted && (load[it] ?: 0.0) <= 0.0 }
    }
}
