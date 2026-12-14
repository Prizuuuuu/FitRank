package com.fitrank.app

import com.fitrank.app.data.*
import com.fitrank.app.logic.MuscleLoad
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MuscleLoadTest {
    private val today = LocalDate.of(2026, 12, 14)
    private fun log(daysAgo: Long, vararg sets: SetLog) = WorkoutLog(
        "l$daysAgo", today.minusDays(daysAgo).atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        "R", 3600, sets.toList(), 100,
    )

    @Test fun countsPrimaryAndHalfSecondary() {
        // Press de banca: pecho principal; tríceps y hombros secundarios.
        val logs = listOf(log(1, SetLog("press_banca", 8, 60.0), SetLog("press_banca", 8, 60.0), SetLog("press_banca", 8, 60.0)))
        val load = MuscleLoad.sets(logs, today, 7)
        assertEquals(3.0, load[Muscle.PECHO]!!, 0.0)
        assertEquals(1.5, load[Muscle.TRICEPS]!!, 0.0)
        assertEquals(1.5, load[Muscle.HOMBROS]!!, 0.0)
        assertEquals(0.0, load[Muscle.GEMELOS]!!, 0.0)
    }

    @Test fun windowExcludesOldWorkouts() {
        val logs = listOf(log(6, SetLog("sentadilla", 5, 100.0)), log(7, SetLog("sentadilla", 5, 100.0)), log(20, SetLog("sentadilla", 5, 100.0)))
        assertEquals(1.0, MuscleLoad.sets(logs, today, 7)[Muscle.CUADRICEPS]!!, 0.0)
        assertEquals(3.0, MuscleLoad.sets(logs, today, 30)[Muscle.CUADRICEPS]!!, 0.0)
    }

    @Test fun levelsAndTargets() {
        val p = UserProfile(muscles = setOf(Muscle.PECHO))
        assertEquals(10.0, MuscleLoad.weeklyTarget(Muscle.PECHO, p), 0.0)
        assertEquals(6.0, MuscleLoad.weeklyTarget(Muscle.GEMELOS, p), 0.0)
        assertEquals(10.0 * 30 / 7, MuscleLoad.target(Muscle.PECHO, p, 30), 1e-9)
        assertEquals(MuscleLoad.Level.NONE, MuscleLoad.level(0.0, 10.0))
        assertEquals(MuscleLoad.Level.LOW, MuscleLoad.level(4.5, 10.0))
        assertEquals(MuscleLoad.Level.GOOD, MuscleLoad.level(5.0, 10.0))
        assertEquals(MuscleLoad.Level.OPTIMAL, MuscleLoad.level(10.0, 10.0))
    }

    @Test fun neglectedAndDaysSince() {
        val p = UserProfile(muscles = setOf(Muscle.PECHO, Muscle.GEMELOS, Muscle.ISQUIOS))
        val logs = listOf(log(2, SetLog("press_banca", 8, 60.0)), log(12, SetLog("peso_muerto_rumano", 8, 60.0)))
        val load = MuscleLoad.sets(logs, today, 7)
        assertEquals(listOf(Muscle.ISQUIOS, Muscle.GEMELOS), MuscleLoad.neglected(load, p))
        val since = MuscleLoad.daysSinceTrained(logs, today)
        assertEquals(2, since[Muscle.PECHO]); assertEquals(null, since[Muscle.GEMELOS])
    }
}
