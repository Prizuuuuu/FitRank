package com.fitrank.app

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.*
import com.fitrank.app.health.*
import com.fitrank.app.logic.HealthSync
import com.fitrank.app.logic.PlayerSystem
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** Health Connect simulado: guarda lo que se escribe y devuelve lo que se le prepare. */
class FakeHealth(
    var granted: Set<String> = HealthPermissions.ALL,
    var availability: HealthAvailability = HealthAvailability.AVAILABLE,
    var otherWeights: List<WeightEntry> = emptyList(),
    var stepCount: Long = 0,
    var failWrites: Boolean = false,
) : HealthGateway {
    val workouts = mutableListOf<HealthWorkout>()
    val weights = mutableListOf<WeightEntry>()
    var readSince: Long? = null
    override fun availability() = availability
    override suspend fun grantedPermissions() = granted
    override suspend fun writeWorkouts(workouts: List<HealthWorkout>) {
        if (failWrites) throw SecurityException("sin permiso")
        this.workouts += workouts
    }
    override suspend fun writeWeights(entries: List<WeightEntry>) { weights += entries }
    override suspend fun readWeights(sinceMillis: Long): List<WeightEntry> { readSince = sinceMillis; return otherWeights.filter { it.dateMillis > sinceMillis } }
    override suspend fun steps(startMillis: Long, endMillis: Long) = stepCount
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HealthTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val day = 86_400_000L
    private val now = System.currentTimeMillis()

    @After fun reset() { HealthGateways.factory = { HealthConnectGateway(it.applicationContext) } }

    private fun idle(cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 5000
        while (!cond() && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }
        assertTrue("condición no cumplida a tiempo", cond())
    }

    private fun log(id: String, at: Long) = WorkoutLog(id, at, "Empuje · Pecho", 2700, listOf(SetLog("press_banca", 8, 60.0), SetLog("press_banca", 8, 60.0)), 150)

    /** Hoy es día de descanso, así la misión diaria incluye «Camina 20 minutos». */
    private fun data(): AppData {
        val restDays = (1..7).filter { it != LocalDate.now().dayOfWeek.value }.take(3).toSet()
        val profile = UserProfile(name = "T", bodyWeightKg = 80.0, trainingDays = restDays, onboarded = true)
        return AppData(
            profile, emptyList(), listOf(log("a", now - 3 * day), log("b", now - day)), xp = 500,
            weightLog = listOf(WeightEntry(now - 10 * day, 81.0), WeightEntry(now - 2 * day, 80.0)),
        )
    }

    private fun vm(d: AppData, fake: FakeHealth): AppViewModel {
        HealthGateways.factory = { fake }
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), d))
        return AppViewModel(app)
    }

    @Test fun workoutBecomesStrengthSession() {
        val w = HealthSync.toHealthWorkout(log("x", 1_000_000_000L))
        assertEquals("x", w.id)
        assertEquals("Empuje · Pecho", w.title)
        assertEquals(1_000_000_000L - 2_700_000L, w.startMillis)
        assertEquals("FitRank · 2 series · 960 kg levantados · +150 XP", w.notes)
        // Un entreno de segundos dura al menos un minuto (Health Connect exige fin > inicio).
        assertEquals(60_000L, HealthSync.toHealthWorkout(log("y", 5_000_000L).copy(durationSec = 0)).let { it.endMillis - it.startMillis })
    }

    @Test fun mergeSkipsDuplicatesAndKeepsOrder() {
        val mine = listOf(WeightEntry(1_000_000, 80.0), WeightEntry(9_000_000, 79.0))
        val incoming = listOf(
            WeightEntry(1_000_000 + 60_000, 80.0, "Báscula"),   // el mismo pesaje que ya envió FitRank
            WeightEntry(5_000_000, 79.56, "Báscula"),           // nuevo (se redondea)
            WeightEntry(6_000_000, 5.0, "Báscula"),             // valor absurdo
        )
        val merged = HealthSync.mergeWeights(mine, incoming)
        assertEquals(listOf(1_000_000L, 5_000_000L, 9_000_000L), merged.map { it.dateMillis })
        assertEquals(79.6, merged[1].kg, 0.001)
        assertSame(mine, HealthSync.mergeWeights(mine, emptyList()))
        assertEquals(listOf(mine[1]), HealthSync.weightsToExport(mine + WeightEntry(9_500_000, 78.0, "Báscula"), 1_000_000))
    }

    @Test fun throttle() {
        val h = HealthSettings(enabled = true, lastSyncMillis = 1_000_000)
        assertFalse(HealthSync.shouldSync(h.copy(enabled = false), 9_999_999_999, force = true))
        assertFalse(HealthSync.shouldSync(h, 1_000_000 + 60_000, force = false))
        assertTrue(HealthSync.shouldSync(h, 1_000_000 + 60_000, force = true))
        assertTrue(HealthSync.shouldSync(h, 1_000_000 + HealthSync.THROTTLE_MS, force = false))
        assertTrue(HealthSync.shouldSync(h.copy(lastSyncMillis = null), 0, force = false))
    }

    @Test fun connectExportsImportsAndCountsSteps() {
        val fake = FakeHealth(otherWeights = listOf(WeightEntry(now - 3_600_000, 79.2, "Báscula Zepp")), stepCount = 6200)
        val v = vm(data(), fake)
        v.onHealthPermissionsResult(HealthPermissions.ALL)
        idle { v.data.value.health.lastSyncMillis != null && v.data.value.questChecks[LocalDate.now().toString()].orEmpty().contains("walk") }
        val d = v.data.value

        assertTrue(d.health.enabled)
        assertEquals(listOf("a", "b"), fake.workouts.map { it.id })
        assertEquals(listOf(81.0, 80.0), fake.weights.map { it.kg })          // solo los de FitRank
        assertEquals(3, d.weightLog.size)
        assertEquals("Báscula Zepp", d.weightLog.last().source)
        assertEquals(79.2, d.profile.bodyWeightKg!!, 0.001)                     // el peso más reciente
        assertEquals(6200, d.health.steps)
        // El hábito «Camina» se completó solo y dio su XP.
        assertEquals(500 + PlayerSystem.HABIT_XP, d.xp)
        assertTrue(PlayerSystem.dailyQuest(d, LocalDate.now()).objectives.first { it.id == "walk" }.detail.contains("6.200"))
        idle { v.events.value.any { it is SystemEvent.Toast && it.title == "Peso sincronizado" } }
        idle { v.events.value.any { it is SystemEvent.Toast && it.title == "Health Connect conectado" } }

        // Una segunda sincronización no reenvía nada ni vuelve a dar XP.
        v.syncHealth(force = true); idle { !v.healthState.value.syncing }
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(2, fake.workouts.size)
        assertEquals(2, fake.weights.size)
        assertEquals(3, v.data.value.weightLog.size)
        assertEquals(500 + PlayerSystem.HABIT_XP, v.data.value.xp)
    }

    @Test fun newWorkoutAndWeightAreSentRightAway() {
        val fake = FakeHealth()
        val v = vm(data().copy(health = HealthSettings(enabled = true, lastSyncMillis = now, exportedLogsUntil = now - day, exportedWeightsUntil = now - 2 * day)), fake)
        v.logWeight(78.5)
        idle { fake.weights.any { it.kg == 78.5 } }
        assertEquals(1, fake.weights.size)
        assertTrue(fake.workouts.isEmpty())
    }

    @Test fun onlyGrantedPermissionsAreUsed() {
        val fake = FakeHealth(granted = setOf(HealthPermissions.READ_STEPS), otherWeights = listOf(WeightEntry(now - 1000, 70.0, "X")), stepCount = 300)
        val v = vm(data(), fake)
        v.onHealthPermissionsResult(fake.granted)
        idle { v.data.value.health.lastSyncMillis != null }
        assertTrue(fake.workouts.isEmpty())
        assertTrue(fake.weights.isEmpty())
        assertNull(fake.readSince)
        assertEquals(2, v.data.value.weightLog.size)
        assertEquals(300, v.data.value.health.steps)
    }

    @Test fun failedWriteIsRetriedLater() {
        val fake = FakeHealth(failWrites = true)
        val v = vm(data(), fake)
        v.onHealthPermissionsResult(HealthPermissions.ALL)
        idle { v.data.value.health.lastSyncMillis != null && v.healthState.value.error != null && !v.healthState.value.syncing }
        assertEquals(0, v.data.value.health.exportedLogsUntil)
        fake.failWrites = false
        v.syncHealth(force = true)
        idle { fake.workouts.size == 2 }
        idle { v.healthState.value.error == null && !v.healthState.value.syncing }
    }

    @Test fun deniedOrUnavailableDoesNothing() {
        val fake = FakeHealth(availability = HealthAvailability.UNAVAILABLE)
        val v = vm(data(), fake)
        v.onHealthPermissionsResult(emptySet())
        idle { v.events.value.any { it is SystemEvent.Toast && it.title == "Health Connect" } }
        assertFalse(v.data.value.health.enabled)
        v.refreshHealth(); idle { v.healthState.value.availability == HealthAvailability.UNAVAILABLE }
        assertTrue(fake.workouts.isEmpty())
    }

    @Test fun oldBackupsStillLoad() {
        // Un archivo de antes de esta versión (sin «health» ni «source») se lee con los valores por defecto.
        val json = """{"weightLog":[{"dateMillis":1,"kg":80.0}]}"""
        val d = Json { ignoreUnknownKeys = true }.decodeFromString(AppData.serializer(), json)
        assertFalse(d.health.enabled)
        assertNull(d.weightLog[0].source)
    }
}
