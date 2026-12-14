package com.fitrank.app.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Mass
import com.fitrank.app.data.WeightEntry
import com.fitrank.app.data.WorkoutLog
import java.time.Instant
import java.time.ZoneId

enum class HealthAvailability { AVAILABLE, NEEDS_UPDATE, UNAVAILABLE }

/** Entreno listo para guardar en Health Connect. */
data class HealthWorkout(
    val id: String,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val notes: String,
)

/**
 * Acceso a Health Connect. Es una interfaz para poder probar la sincronización sin el
 * servicio real (que solo existe en un teléfono).
 */
interface HealthGateway {
    fun availability(): HealthAvailability
    suspend fun grantedPermissions(): Set<String>
    suspend fun writeWorkouts(workouts: List<HealthWorkout>)
    suspend fun writeWeights(entries: List<WeightEntry>)
    /** Pesos registrados por OTRAS apps desde [sinceMillis]. */
    suspend fun readWeights(sinceMillis: Long): List<WeightEntry>
    /** Pasos totales entre dos instantes (Health Connect elimina duplicados entre apps). */
    suspend fun steps(startMillis: Long, endMillis: Long): Long
}

object HealthPermissions {
    val WRITE_EXERCISE = HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    val WRITE_WEIGHT = HealthPermission.getWritePermission(WeightRecord::class)
    val READ_WEIGHT = HealthPermission.getReadPermission(WeightRecord::class)
    val READ_STEPS = HealthPermission.getReadPermission(StepsRecord::class)
    val ALL = setOf(WRITE_EXERCISE, WRITE_WEIGHT, READ_WEIGHT, READ_STEPS)

    fun requestContract() = PermissionController.createRequestPermissionResultContract()
}

object HealthGateways {
    /** Se puede sustituir en las pruebas. */
    var factory: (Context) -> HealthGateway = { HealthConnectGateway(it.applicationContext) }

    const val PROVIDER = "com.google.android.apps.healthdata"

    /** Play Store: instalar o actualizar Health Connect. */
    fun installIntent(ctx: Context): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PROVIDER&url=healthconnect%3A%2F%2Fonboarding"))
            .setPackage("com.android.vending")
            .putExtra("overlay", true)
            .putExtra("callerId", ctx.packageName)

    fun installWebIntent(): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER"))

    /** Pantalla de Health Connect donde se gestionan los permisos y los datos. */
    fun manageIntent(ctx: Context): Intent =
        runCatching { HealthConnectClient.getHealthConnectManageDataIntent(ctx) }
            .getOrElse { Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS) }
}

class HealthConnectGateway(private val ctx: Context) : HealthGateway {

    private val client: HealthConnectClient by lazy { HealthConnectClient.getOrCreate(ctx) }

    override fun availability(): HealthAvailability = runCatching {
        when (HealthConnectClient.getSdkStatus(ctx)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthAvailability.NEEDS_UPDATE
            else -> HealthAvailability.UNAVAILABLE
        }
    }.getOrDefault(HealthAvailability.UNAVAILABLE)

    override suspend fun grantedPermissions(): Set<String> =
        client.permissionController.getGrantedPermissions()

    private fun offset(millis: Long) = ZoneId.systemDefault().rules.getOffset(Instant.ofEpochMilli(millis))

    override suspend fun writeWorkouts(workouts: List<HealthWorkout>) {
        if (workouts.isEmpty()) return
        val phone = Device(type = Device.TYPE_PHONE)
        val records = workouts.map { w ->
            ExerciseSessionRecord(
                startTime = Instant.ofEpochMilli(w.startMillis),
                startZoneOffset = offset(w.startMillis),
                endTime = Instant.ofEpochMilli(w.endMillis),
                endZoneOffset = offset(w.endMillis),
                // El id del entreno hace que reenviarlo actualice el registro en vez de duplicarlo.
                metadata = Metadata.activelyRecorded(phone, clientRecordId = "fitrank-workout-${w.id}", clientRecordVersion = 1),
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
                title = w.title,
                notes = w.notes,
            )
        }
        records.chunked(100).forEach { client.insertRecords(it) }
    }

    override suspend fun writeWeights(entries: List<WeightEntry>) {
        if (entries.isEmpty()) return
        val records = entries.map { e ->
            WeightRecord(
                time = Instant.ofEpochMilli(e.dateMillis),
                zoneOffset = offset(e.dateMillis),
                weight = Mass.kilograms(e.kg),
                metadata = Metadata.manualEntry(clientRecordId = "fitrank-weight-${e.dateMillis}", clientRecordVersion = 1),
            )
        }
        records.chunked(100).forEach { client.insertRecords(it) }
    }

    override suspend fun readWeights(sinceMillis: Long): List<WeightEntry> {
        val out = mutableListOf<WeightEntry>()
        var token: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    WeightRecord::class,
                    TimeRangeFilter.after(Instant.ofEpochMilli(sinceMillis)),
                    pageToken = token,
                )
            )
            response.records
                .filter { it.metadata.dataOrigin.packageName != ctx.packageName }
                .mapTo(out) { WeightEntry(it.time.toEpochMilli(), it.weight.inKilograms, appLabel(it.metadata.dataOrigin.packageName)) }
            token = response.pageToken
        } while (!token.isNullOrEmpty() && out.size < 2000)
        return out
    }

    override suspend fun steps(startMillis: Long, endMillis: Long): Long {
        val result = client.aggregate(
            AggregateRequest(
                setOf(StepsRecord.COUNT_TOTAL),
                TimeRangeFilter.between(Instant.ofEpochMilli(startMillis), Instant.ofEpochMilli(endMillis)),
            )
        )
        return result[StepsRecord.COUNT_TOTAL] ?: 0L
    }

    private fun appLabel(pkg: String): String = runCatching {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrElse { "Health Connect" }
}
