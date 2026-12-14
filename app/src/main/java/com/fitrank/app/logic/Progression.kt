package com.fitrank.app.logic

import com.fitrank.app.data.Equipment
import com.fitrank.app.data.Exercise
import com.fitrank.app.data.HealthCondition
import com.fitrank.app.data.Muscle
import com.fitrank.app.data.ProgressKind
import com.fitrank.app.data.ProgressTarget
import com.fitrank.app.data.SessionExercise
import com.fitrank.app.data.SetLog
import com.fitrank.app.data.UserProfile
import com.fitrank.app.data.WorkoutLog
import kotlin.math.roundToInt

/**
 * Sobrecarga progresiva ("doble progresión"):
 *  - Si completaste todas las series con las repeticiones objetivo → sube el peso.
 *  - Si te faltaron repeticiones → repite el peso hasta completarlas.
 *  - Si llevas 3 sesiones seguidas atascado con el mismo peso → descarga del 10 % y vuelve a subir.
 *  - Ejercicios con peso corporal o por tiempo → suma repeticiones o segundos.
 */
object Progression {

    /** Sesiones atascadas seguidas antes de sugerir una descarga. */
    const val STALL_SESSIONS = 3

    private val LOWER_BODY = setOf(Muscle.CUADRICEPS, Muscle.ISQUIOS, Muscle.GLUTEOS)
    private val CAUTIOUS = setOf(HealthCondition.HIPERTENSION, HealthCondition.CORAZON, HealthCondition.EMBARAZO)

    /** Progresión más suave si hay condiciones de salud que lo aconsejan. */
    fun isConservative(profile: UserProfile): Boolean = profile.health.any { it in CAUTIOUS }

    /** Cuánto peso añadir cuando toca subir. */
    fun increment(ex: Exercise, conservative: Boolean = false): Double {
        val lower = ex.muscle in LOWER_BODY
        val base = when (ex.equipment) {
            Equipment.BARRA, Equipment.MAQUINA -> if (lower) 5.0 else 2.5
            Equipment.POLEA -> if (lower) 5.0 else 2.5
            Equipment.MANCUERNAS -> if (ex.compound) 2.0 else 1.0
            Equipment.PESO_CORPORAL -> 2.5
        }
        return if (conservative) maxOf(1.0, base / 2) else base
    }

    /** Series de ese ejercicio en cada entreno, del más reciente al más antiguo. */
    fun sessions(exerciseId: String, logs: List<WorkoutLog>): List<List<SetLog>> =
        logs.sortedByDescending { it.dateMillis }
            .map { log -> log.sets.filter { it.exerciseId == exerciseId } }
            .filter { it.isNotEmpty() }

    private fun round05(x: Double) = (x * 2).roundToInt() / 2.0

    private fun fmt(w: Double) = if (w % 1.0 == 0.0) "${w.toInt()} kg" else "%.1f kg".format(w).replace('.', ',')

    /** ¿Se completaron todas las series de trabajo (las del peso máximo) con las repeticiones objetivo? */
    private fun hit(session: List<SetLog>, targetReps: Int): Boolean {
        val top = session.maxOf { it.weight }
        return session.filter { it.weight == top }.all { it.reps >= targetReps }
    }

    fun suggest(ex: Exercise, targetReps: Int, targetSets: Int, logs: List<WorkoutLog>, profile: UserProfile): ProgressTarget {
        val unit = if (ex.isTimed) "s" else " reps"
        val history = sessions(ex.id, logs)
        val conservative = isConservative(profile)

        if (history.isEmpty()) {
            return if (ex.equipment == Equipment.PESO_CORPORAL || ex.isTimed) ProgressTarget(
                ProgressKind.FIRST, 0.0, targetReps, "Primera vez",
                "Haz $targetSets series de $targetReps$unit con buena técnica. Desde aquí iremos subiendo.",
            ) else ProgressTarget(
                ProgressKind.FIRST, 0.0, targetReps, "Primera vez",
                "Elige un peso con el que llegues a $targetReps reps dejando 2 en reserva. Apúntalo y la próxima vez te diré cuánto subir.",
            )
        }

        val last = history.first()
        val top = last.maxOf { it.weight }
        val lastText = last.joinToString(", ") { if (it.weight > 0) "${fmt(it.weight)}×${it.reps}" else "${it.reps}" }

        // Sin peso registrado (peso corporal, por tiempo o no se anotó el peso): progresión por repeticiones.
        if (top <= 0.0) {
            val step = if (ex.isTimed) 5 else 1
            val weakest = last.minOf { it.reps }
            val reps = weakest + step
            val harder = !ex.isTimed && reps >= targetReps * 2
            return ProgressTarget(
                ProgressKind.UP_REPS, 0.0, reps, if (ex.isTimed) "+${step}s" else "+1 rep",
                "La última vez: $lastText. Supera tu serie más floja: $reps$unit por serie." +
                    if (harder) " Ya dominas este ejercicio: prueba una variante más difícil o añade peso." else "",
            )
        }

        if (hit(last, targetReps)) {
            val inc = increment(ex, conservative)
            val w = round05(top + inc)
            return ProgressTarget(
                ProgressKind.UP_WEIGHT, w, targetReps, "+${fmt(inc)}",
                "Completaste todo con ${fmt(top)} ($lastText). Hoy: ${fmt(w)} × $targetReps." +
                    if (conservative) " Subida suave por tu salud." else "",
            )
        }

        // Sesiones seguidas con el mismo peso sin completar el objetivo.
        val stalled = history.takeWhile { s -> s.maxOf { it.weight } == top && !hit(s, targetReps) }.size
        if (stalled >= STALL_SESSIONS) {
            val w = round05(top * 0.9)
            return ProgressTarget(
                ProgressKind.DELOAD, w, targetReps, "−10 %",
                "Llevas $stalled sesiones atascado en ${fmt(top)}. Baja a ${fmt(w)}, cuida la técnica y vuelve a subir con fuerza.",
            )
        }

        val missing = last.filter { it.weight == top }.sumOf { (targetReps - it.reps).coerceAtLeast(0) }
        return ProgressTarget(
            ProgressKind.REPEAT, top, targetReps, "Repite ${fmt(top)}",
            "Te faltaron $missing reps ($lastText). Objetivo: $targetSets × $targetReps con ${fmt(top)}; cuando lo logres, subimos.",
        )
    }

    /** ¿Se cumplió la sugerencia? Todas las series hechas, con al menos el peso y las repeticiones objetivo. */
    fun achieved(ex: SessionExercise): Boolean {
        val t = ex.target ?: return false
        if (t.kind == ProgressKind.FIRST) return false
        val done = ex.sets.filter { it.done }
        if (done.isEmpty() || done.size < ex.sets.size) return false
        return done.all { it.weight >= t.weight && it.reps >= t.reps }
    }

    /** XP extra por cumplir la sugerencia. */
    fun bonusXp(kind: ProgressKind): Int = when (kind) {
        ProgressKind.UP_WEIGHT -> 30
        ProgressKind.UP_REPS -> 20
        ProgressKind.REPEAT, ProgressKind.DELOAD -> 15
        ProgressKind.FIRST -> 0
    }
}
