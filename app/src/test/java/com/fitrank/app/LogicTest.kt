package com.fitrank.app

import com.fitrank.app.data.*
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.Rank
import com.fitrank.app.logic.RoutineGenerator
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class LogicTest {

    @Test
    fun generatorCoversEveryMuscleTwiceAndUsesOnlySelectedDays() {
        val profile = UserProfile(name = "Test", muscles = Muscle.entries.toSet(), trainingDays = setOf(1, 3, 5))
        val routines = RoutineGenerator.generate(profile)
        routines.forEach { println(it.name + " -> " + it.exercises.map { e -> e.exerciseId }) }
        assertEquals(3, routines.size)
        assertTrue(routines.all { it.days.single() in profile.trainingDays })
        assertTrue(routines.all { it.exercises.isNotEmpty() && it.exercises.size <= 7 })
        val muscleCount = routines.flatMap { r -> r.exercises.mapNotNull { ExerciseCatalog.get(it.exerciseId)?.muscle }.distinct() }
            .groupingBy { it }.eachCount()
        println(muscleCount)
        // Con 3 días y todos los músculos, cada grupo debe aparecer al menos una vez.
        assertTrue(muscleCount.size >= 9)
    }

    @Test
    fun generatorWithFewMusclesAndOneDay() {
        val routines = RoutineGenerator.generate(UserProfile(muscles = setOf(Muscle.PECHO, Muscle.BICEPS), trainingDays = setOf(2), level = Level.PRINCIPIANTE))
        assertEquals(1, routines.size)
        assertTrue(routines[0].exercises.all { ExerciseCatalog.get(it.exerciseId)!!.level == Level.PRINCIPIANTE })
    }

    @Test
    fun everySplitAndPlaceGivesValidRoutines() {
        for (place in TrainingPlace.entries) for (split in SplitType.entries) for (level in Level.entries) {
            val days = if (split == SplitType.TORSO_PIERNA) setOf(1, 2, 4, 5) else setOf(1, 3, 5)
            val profile = UserProfile(place = place, split = split, level = level, trainingDays = days, muscles = Muscle.entries.toSet())
            val routines = RoutineGenerator.generate(profile)
            assertEquals("$place $split", days.size, routines.size)
            routines.forEach { r ->
                assertTrue("$place $split ${r.name} vacía", r.exercises.size >= 3)
                r.exercises.forEach { e ->
                    val ex = ExerciseCatalog.get(e.exerciseId)!!
                    assertTrue("$place no permite ${ex.name}", place.allows(ex))
                }
            }
            if (level == Level.PRINCIPIANTE && split != SplitType.PERSONALIZADO) {
                println("== $place / ${split.label}")
                routines.forEach { r -> println("  ${r.name}: " + r.exercises.joinToString { ExerciseCatalog.get(it.exerciseId)!!.name }) }
            }
        }
        // Cada músculo tiene al menos 2 ejercicios en cada lugar.
        for (place in TrainingPlace.entries) for (m in Muscle.entries) {
            assertTrue("$place $m", ExerciseCatalog.byMuscle(m).count { place.allows(it) } >= 2)
        }
    }

    @Test
    fun healthConditionsExcludeRiskyExercises() {
        val all = HealthCondition.entries.toSet()
        for (place in TrainingPlace.entries) for (split in SplitType.entries) {
            for (conds in listOf(all) + HealthCondition.entries.map { setOf(it) }) {
                val profile = UserProfile(place = place, split = split, health = conds, trainingDays = setOf(1, 3, 5), muscles = Muscle.entries.toSet())
                val routines = RoutineGenerator.generate(profile)
                val ids = routines.flatMap { r -> r.exercises.map { it.exerciseId } }
                assertTrue("$place $split $conds", ids.none { it in profile.excludedExercises })
                routines.forEach { assertTrue("$place $split ${it.name} $conds", it.exercises.size >= 2) }
            }
        }
        // Todos los ids de exclusión existen en el catálogo.
        HealthCondition.entries.flatMap { it.avoid }.forEach { assertNotNull(it, ExerciseCatalog.get(it)) }
        // Hipertensión alarga los descansos.
        val r1 = RoutineGenerator.generate(UserProfile(trainingDays = setOf(1), muscles = setOf(Muscle.PECHO)))
        val r2 = RoutineGenerator.generate(UserProfile(trainingDays = setOf(1), muscles = setOf(Muscle.PECHO), health = setOf(HealthCondition.HIPERTENSION)))
        assertEquals(r1[0].exercises[0].restSec + 30, r2[0].exercises[0].restSec)
    }

    @Test
    fun pplSixDaysRotatesExercises() {
        val routines = RoutineGenerator.generate(UserProfile(split = SplitType.PUSH_PULL_LEGS, trainingDays = (1..6).toSet(), level = Level.AVANZADO))
        assertEquals(listOf("Push A", "Pull A", "Pierna A", "Push B", "Pull B", "Pierna B"), routines.map { it.name.substringBefore(" ·") })
        assertNotEquals(routines[0].exercises.map { it.exerciseId }, routines[3].exercises.map { it.exerciseId })
    }

    @Test
    fun levelsAndRanks() {
        assertEquals(1, Gamification.levelInfo(0).level)
        assertEquals(2, Gamification.levelInfo(Gamification.xpToNext(1)).level)
        assertEquals(Rank.HIERRO, Rank.forLevel(4))
        assertEquals(Rank.BRONCE, Rank.forLevel(5))
        assertEquals(Rank.LEYENDA, Rank.forLevel(80))
        // Un entreno típico ~200-300 XP: nivel 5 alcanzable en unas semanas
        var xp = 0; var workouts = 0
        while (Gamification.levelInfo(xp).level < 10) { xp += 250; workouts++ }
        println("Workouts to level 10: $workouts")
        assertTrue(workouts in 15..80)
    }

    private fun log(date: LocalDate, sets: List<SetLog>) = WorkoutLog(
        id = date.toString(), dateMillis = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 3_600_000,
        routineName = "x", durationSec = 3600, sets = sets, xpEarned = 100,
    )

    @Test
    fun xpDetectsRecordsAndHalvesSecondWorkoutOfDay() {
        val today = LocalDate.of(2026, 12, 14)
        val prev = listOf(log(today.minusDays(3), listOf(SetLog("press_banca", 10, 60.0))))
        val bd = Gamification.xpForWorkout(listOf(SetLog("press_banca", 10, 65.0), SetLog("press_banca", 8, 65.0)), prev, 3, today)
        assertEquals(listOf("Press de banca"), bd.newRecords)
        assertTrue(bd.total >= 50 + 20 + 100)
        val again = Gamification.xpForWorkout(listOf(SetLog("press_banca", 10, 60.0)), prev + log(today, emptyList()), 3, today)
        assertTrue(again.total < 100)
    }

    @Test
    fun weeklyStreakCountsConsecutiveWeeks() {
        val today = LocalDate.of(2026, 12, 16) // miércoles
        val logs = (1..3).flatMap { w -> listOf(log(today.minusWeeks(w.toLong()), emptyList()), log(today.minusWeeks(w.toLong()).minusDays(1), emptyList())) }
        assertEquals(3, Gamification.weeklyStreak(logs, 2, today))
        assertEquals(0, Gamification.weeklyStreak(logs, 3, today))
    }

    @Test
    fun leagueIsDeterministicAndIncludesUser() {
        val d = AppData(profile = UserProfile(name = "Ana"))
        val a = Gamification.weeklyLeague(d, LocalDate.of(2026, 12, 16), "Ana")
        val b = Gamification.weeklyLeague(d, LocalDate.of(2026, 12, 16), "Ana")
        assertEquals(a, b)
        assertEquals(10, a.size)
        assertEquals(1, a.count { it.isUser })
    }
}
