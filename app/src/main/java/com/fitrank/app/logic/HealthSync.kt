package com.fitrank.app.logic

import com.fitrank.app.data.HealthSettings
import com.fitrank.app.data.WeightEntry
import com.fitrank.app.data.WorkoutLog
import com.fitrank.app.health.HealthWorkout
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Reglas de sincronización con Health Connect (sin dependencias de Android, para poder probarlas). */
object HealthSync {
    /** Pasos con los que se da por cumplido el hábito "Camina 20 minutos". */
    const val STEP_GOAL = 5000L
    /** Sincronización automática como mucho cada 15 minutos. */
    const val THROTTLE_MS = 15 * 60_000L
    /** Health Connect solo deja leer 30 días hacia atrás al conectar. */
    const val IMPORT_WINDOW_MS = 30L * 24 * 60 * 60_000L

    fun shouldSync(h: HealthSettings, now: Long, force: Boolean): Boolean =
        h.enabled && (force || h.lastSyncMillis == null || now - h.lastSyncMillis >= THROTTLE_MS || now < h.lastSyncMillis)

    fun toHealthWorkout(log: WorkoutLog): HealthWorkout {
        val duration = log.durationSec.coerceAtLeast(60) * 1000L
        val volume = log.sets.sumOf { it.reps * it.weight }
        val parts = buildList {
            add("${log.sets.size} series")
            if (volume > 0) add("${NumberFormat.getIntegerInstance(Locale("es", "ES")).format(volume.roundToLong())} kg levantados")
            add("+${log.xpEarned} XP")
            if (log.newRecords.isNotEmpty()) add("${log.newRecords.size} récord" + if (log.newRecords.size > 1) "s" else "")
        }
        return HealthWorkout(
            id = log.id,
            title = log.routineName.ifBlank { "Entreno FitRank" },
            startMillis = log.dateMillis - duration,
            endMillis = log.dateMillis,
            notes = "FitRank · " + parts.joinToString(" · "),
        )
    }

    fun workoutsToExport(logs: List<WorkoutLog>, since: Long): List<HealthWorkout> =
        logs.filter { it.dateMillis > since }.map(::toHealthWorkout)

    /** Solo se envían los pesos registrados en FitRank (los importados ya están en Health Connect). */
    fun weightsToExport(weights: List<WeightEntry>, since: Long): List<WeightEntry> =
        weights.filter { it.source == null && it.dateMillis > since }

    fun importSince(h: HealthSettings, now: Long): Long = maxOf(h.importedWeightsUntil, now - IMPORT_WINDOW_MS)

    /**
     * Añade los pesos de otras apps que no estén ya en el registro. Se considera el mismo
     * pesaje si está a menos de 10 minutos y con el mismo valor (p. ej. el que FitRank envió).
     */
    fun mergeWeights(existing: List<WeightEntry>, incoming: List<WeightEntry>): List<WeightEntry> {
        val added = mutableListOf<WeightEntry>()
        incoming.sortedBy { it.dateMillis }.forEach { w ->
            val dup = (existing + added).any { abs(it.dateMillis - w.dateMillis) < 10 * 60_000 && abs(it.kg - w.kg) < 0.05 }
            if (!dup && w.kg in 20.0..400.0) added += w.copy(kg = (w.kg * 10).roundToLong() / 10.0)
        }
        return if (added.isEmpty()) existing else (existing + added).sortedBy { it.dateMillis }
    }
}
