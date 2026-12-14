package com.fitrank.app

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.*
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.Progression
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProgressionTest {

    private val profile = UserProfile(name = "Test", onboarded = true)
    private fun ex(id: String) = ExerciseCatalog.get(id)!!
    private var day = 0L
    /** Entrenos en orden cronológico: el último de la lista es el más reciente. */
    private fun logs(vararg sessions: List<SetLog>) = sessions.mapIndexed { i, s ->
        WorkoutLog("l$i", 1_700_000_000_000 + (i + day) * 86_400_000, "R", 3600, s, 100)
    }
    private fun sets(id: String, w: Double, vararg reps: Int) = reps.map { SetLog(id, it, w) }

    @Test fun firstTime() {
        val t = Progression.suggest(ex("press_banca"), 10, 4, emptyList(), profile)
        assertEquals(ProgressKind.FIRST, t.kind); assertEquals(0.0, t.weight, 0.0); assertEquals(10, t.reps)
        assertTrue(t.detail.contains("2 en reserva"))
        assertEquals(ProgressKind.FIRST, Progression.suggest(ex("flexiones"), 10, 3, emptyList(), profile).kind)
    }

    @Test fun completedAllSetsRaisesWeightByEquipment() {
        val bench = Progression.suggest(ex("press_banca"), 10, 4, logs(sets("press_banca", 60.0, 10, 10, 10, 10)), profile)
        assertEquals(ProgressKind.UP_WEIGHT, bench.kind); assertEquals(62.5, bench.weight, 0.0); assertEquals(10, bench.reps)
        println(bench)
        val squat = Progression.suggest(ex("sentadilla"), 5, 5, logs(sets("sentadilla", 100.0, 5, 5, 6, 5, 5)), profile)
        assertEquals(105.0, squat.weight, 0.0)
        val lateral = Progression.suggest(ex("elevaciones_laterales"), 12, 3, logs(sets("elevaciones_laterales", 8.0, 12, 12, 13)), profile)
        assertEquals(9.0, lateral.weight, 0.0)
        val incline = Progression.suggest(ex("press_inclinado_mancuernas"), 10, 3, logs(sets("press_inclinado_mancuernas", 20.0, 10, 10, 10)), profile)
        assertEquals(22.0, incline.weight, 0.0)
        // Sets de calentamiento más ligeros no cuentan: solo las series al peso máximo.
        val warm = Progression.suggest(ex("press_banca"), 10, 3, logs(sets("press_banca", 40.0, 6) + sets("press_banca", 60.0, 10, 10, 10)), profile)
        assertEquals(62.5, warm.weight, 0.0)
    }

    @Test fun conservativeProfileUsesSmallerSteps() {
        val p = profile.copy(health = setOf(HealthCondition.HIPERTENSION))
        val t = Progression.suggest(ex("sentadilla"), 5, 5, logs(sets("sentadilla", 100.0, 5, 5, 5, 5, 5)), p)
        assertEquals(102.5, t.weight, 0.0)
        assertTrue(t.detail.contains("suave"))
    }

    @Test fun missedRepsRepeatsThenDeloadsAfterThreeStalls() {
        val miss = sets("press_banca", 60.0, 10, 9, 8, 7)
        val r = Progression.suggest(ex("press_banca"), 10, 4, logs(miss), profile)
        assertEquals(ProgressKind.REPEAT, r.kind); assertEquals(60.0, r.weight, 0.0)
        assertTrue(r.detail, r.detail.contains("faltaron 6 reps"))
        assertEquals(ProgressKind.REPEAT, Progression.suggest(ex("press_banca"), 10, 4, logs(miss, miss), profile).kind)
        val d = Progression.suggest(ex("press_banca"), 10, 4, logs(miss, miss, miss), profile)
        assertEquals(ProgressKind.DELOAD, d.kind); assertEquals(54.0, d.weight, 0.0)
        // Si antes de atascarse subió de peso, solo cuentan las sesiones con el peso actual.
        val older = sets("press_banca", 57.5, 10, 10, 10, 10)
        assertEquals(ProgressKind.REPEAT, Progression.suggest(ex("press_banca"), 10, 4, logs(older, miss, miss), profile).kind)
        // Tras la descarga, completar el objetivo vuelve a subir.
        val afterDeload = sets("press_banca", 54.0, 10, 10, 10, 10)
        assertEquals(56.5, Progression.suggest(ex("press_banca"), 10, 4, logs(miss, miss, miss, afterDeload), profile).weight, 0.0)
    }

    @Test fun bodyweightAndTimedAddReps() {
        val push = Progression.suggest(ex("flexiones"), 10, 3, logs(sets("flexiones", 0.0, 12, 11, 9)), profile)
        assertEquals(ProgressKind.UP_REPS, push.kind); assertEquals(10, push.reps); assertEquals("+1 rep", push.headline)
        val plank = Progression.suggest(ex("plancha"), 30, 3, logs(sets("plancha", 0.0, 30, 30, 30)), profile)
        assertEquals(35, plank.reps); assertEquals("+5s", plank.headline)
        val master = Progression.suggest(ex("flexiones"), 10, 3, logs(sets("flexiones", 0.0, 25, 22, 20)), profile)
        assertTrue(master.detail.contains("variante más difícil"))
    }

    @Test fun achievedRequiresAllSetsAtTarget() {
        val t = ProgressTarget(ProgressKind.UP_WEIGHT, 62.5, 10, "", "")
        val ok = SessionExercise("press_banca", 90, List(3) { SessionSet(10, 62.5, true) }, t)
        assertTrue(Progression.achieved(ok))
        assertFalse(Progression.achieved(ok.copy(sets = ok.sets.dropLast(1) + SessionSet(9, 62.5, true))))
        assertFalse(Progression.achieved(ok.copy(sets = ok.sets.dropLast(1) + SessionSet(10, 62.5, false))))
        assertFalse(Progression.achieved(ok.copy(sets = ok.sets.dropLast(1) + SessionSet(10, 60.0, true))))
        assertFalse(Progression.achieved(ok.copy(target = t.copy(kind = ProgressKind.FIRST))))
        assertFalse(Progression.achieved(ok.copy(target = null)))
    }

    @Test fun workoutPrefillsSuggestionAndRewardsOverload() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val routine = Routine("r1", "Push", (1..7).toSet(), listOf(RoutineExercise("press_banca", 3, 10, 90)))
        val history = WorkoutLog("old", System.currentTimeMillis() - 3 * 86_400_000L, "Push", 3600, sets("press_banca", 60.0, 10, 10, 10), 100)
        val data = AppData(profile.copy(trainingDays = (1..7).toSet()), listOf(routine), listOf(history), xp = 500)
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), data))
        val v = AppViewModel(app)
        v.startWorkout(routine)
        val ex = v.session.value!!.exercises.single()
        assertEquals(ProgressKind.UP_WEIGHT, ex.target!!.kind)
        assertTrue(ex.sets.all { it.weight == 62.5 && it.reps == 10 })
        repeat(3) { v.toggleSetDone(0, it) }
        v.finishWorkout()
        val end = System.currentTimeMillis() + 5000
        while (v.result.value == null && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
        val r = v.result.value!!
        assertTrue(r.breakdown.lines.any { it.first.startsWith("Sobrecarga progresiva") && it.second == 30 })
        assertEquals(listOf("Press de banca"), v.data.value.logs.last().overloads)
        assertTrue(v.events.value.any { it is SystemEvent.Toast && it.title == "¡Sobrecarga lograda!" })
        // La próxima vez sugiere otra subida.
        v.startWorkout(routine)
        assertEquals(65.0, v.session.value!!.exercises.single().target!!.weight, 0.0)
    }

    @Test fun overloadAchievements() {
        val many = (0 until 10).map { WorkoutLog("o$it", 1_700_000_000_000 + it * 86_400_000L, "R", 60, emptyList(), 0, overloads = listOf("x")) }
        assertTrue("over10" in Gamification.computeUnlocked(AppData(logs = many), java.time.LocalDate.now()))
    }
}
