package com.fitrank.app.data

import kotlinx.serialization.Serializable

@Serializable
data class SessionSet(val reps: Int, val weight: Double, val done: Boolean = false)

@Serializable
data class SessionExercise(
    val exerciseId: String,
    val restSec: Int,
    val sets: List<SessionSet>,
    /** Sugerencia de sobrecarga progresiva con la que se precargaron las series. */
    val target: ProgressTarget? = null,
)

/**
 * Entreno en curso. Se guarda en disco para no perderlo si Android cierra la app
 * mientras el usuario está en otra (p. ej. durante el descanso).
 */
@Serializable
data class WorkoutSession(
    val routineName: String,
    val startMillis: Long,
    val exercises: List<SessionExercise>,
    /** Hora (epoch ms) en la que termina el descanso actual; 0 si no hay descanso. */
    val restEndAt: Long = 0,
    val restTotalSec: Int = 0,
) {
    /** Texto de la siguiente serie pendiente, p. ej. "Press de banca · serie 3/4". */
    fun nextSetLabel(): String? {
        val ex = exercises.firstOrNull { e -> e.sets.any { !it.done } } ?: return null
        val name = ExerciseCatalog.get(ex.exerciseId)?.name ?: "Siguiente ejercicio"
        val idx = ex.sets.indexOfFirst { !it.done } + 1
        return "$name · serie $idx/${ex.sets.size}"
    }
}

@Serializable
data class NotificationSettings(
    /** Recordatorio en los días de entreno a la hora elegida. */
    val trainingReminder: Boolean = true,
    val reminderHour: Int = 18,
    val reminderMinute: Int = 0,
    /** Segundo aviso por la noche si aún no se ha entrenado. */
    val lateReminder: Boolean = true,
    /** Cuenta atrás y aviso de fin de descanso con la app en segundo plano. */
    val restAlert: Boolean = true,
    /** Ya se pidió el permiso de notificaciones una vez (Android 13+). */
    val permissionAsked: Boolean = false,
)

/** Tipo de sugerencia de sobrecarga progresiva para un ejercicio. */
@Serializable
enum class ProgressKind(val icon: String, val label: String) {
    FIRST("✦", "Primera vez"),
    UP_WEIGHT("▲", "Sube el peso"),
    UP_REPS("▲", "Suma repeticiones"),
    REPEAT("↻", "Consolida"),
    DELOAD("▼", "Descarga"),
}

/** Objetivo sugerido para hoy en un ejercicio (se guarda con el entreno en curso). */
@Serializable
data class ProgressTarget(
    val kind: ProgressKind,
    val weight: Double,
    val reps: Int,
    val headline: String,
    val detail: String,
)

/** Estado de la conexión con Health Connect. */
@Serializable
data class HealthSettings(
    val enabled: Boolean = false,
    val lastSyncMillis: Long? = null,
    /** Entrenos y pesos de FitRank ya enviados (por fecha, epoch ms). */
    val exportedLogsUntil: Long = 0,
    val exportedWeightsUntil: Long = 0,
    /** Hasta dónde se han leído pesos de otras apps. */
    val importedWeightsUntil: Long = 0,
    /** Pasos de hoy leídos de Health Connect (fecha ISO + total). */
    val stepsDate: String? = null,
    val steps: Long = 0,
)
