package com.fitrank.app

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.*
import com.fitrank.app.logic.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EventsTest {
    private val ONE_PER_MUSCLE = listOf("press_banca", "remo_barra", "press_militar", "curl_barra", "press_frances",
        "sentadilla", "peso_muerto_rumano", "hip_thrust", "elevacion_gemelos", "plancha")

    private fun millis(d: LocalDate) = d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Datos que cumplen cualquier combinación de desafíos de la semana de [today]. */
    private fun completeWeek(today: LocalDate): AppData {
        val monday = Events.monday(today)
        val profile = UserProfile(name = "T", trainingDays = setOf(1, 2), onboarded = true)
        val bigLog = WorkoutLog("a", millis(monday), "R", 3600, ONE_PER_MUSCLE.flatMap { id -> List(40) { SetLog(id, 10, 50.0) } }, 0,
            newRecords = listOf("x", "y"), overloads = listOf("a", "b", "c"))
        val second = bigLog.copy(id = "b", dateMillis = millis(monday.plusDays(1)))
        return AppData(profile, emptyList(), listOf(bigLog, second),
            questClaimed = (0..3).map { monday.plusDays(it.toLong()).toString() }.toSet(),
            weightLog = listOf(WeightEntry(millis(monday), 80.0)), xp = 1000)
    }

    @Test fun eventRotatesWeeklyAndCoversAll() {
        val monday = LocalDate.of(2026, 12, 14)
        assertEquals(java.time.DayOfWeek.MONDAY, monday.dayOfWeek)
        assertEquals(Events.eventFor(monday), Events.eventFor(monday.plusDays(6)))
        assertNotEquals(Events.eventFor(monday), Events.eventFor(monday.plusDays(7)))
        assertEquals(WeeklyEvent.entries.toSet(), (0 until 7).map { Events.eventFor(monday.plusWeeks(it.toLong())) }.toSet())
        assertEquals("2026-W51", Events.weekId(monday))
        assertEquals(7, Events.daysLeft(monday)); assertEquals(1, Events.daysLeft(monday.plusDays(6)))
    }

    @Test fun everyWeekHasThreeDistinctChallengesThatCanBeCompleted() {
        val start = LocalDate.of(2026, 12, 14)
        (0 until 28).forEach { w ->
            val day = start.plusWeeks(w.toLong()).plusDays((w % 7).toLong())
            val empty = Events.challenges(AppData(UserProfile(trainingDays = setOf(1, 3, 5))), day)
            assertEquals(3, empty.size)
            assertEquals(3, empty.map { it.id }.distinct().size)
            assertTrue(empty.none { it.done })
            val full = Events.challenges(completeWeek(day), day)
            assertTrue("semana $day ${Events.eventFor(day)}: ${full.filterNot { it.done }}", full.all { it.done })
        }
        println(Events.challenges(AppData(UserProfile(trainingDays = setOf(1, 3, 5))), start))
    }

    @Test fun eventBonusXp() {
        val squats = List(5) { SetLog("sentadilla", 5, 100.0) } + List(3) { SetLog("press_banca", 8, 60.0) }
        val b = XpBreakdown(100, listOf("Volumen (4000 kg)" to 40, "Récords personales × 1" to 100), emptyList())
        assertEquals(50, Events.workoutBonus(WeeklyEvent.PIERNAS, squats, b)!!.second)
        assertEquals(15, Events.workoutBonus(WeeklyEvent.EMPUJE, squats, b)!!.second)
        assertEquals(40, Events.workoutBonus(WeeklyEvent.VOLUMEN, squats, b)!!.second)
        assertEquals(100, Events.workoutBonus(WeeklyEvent.RECORDS, squats, b)!!.second)
        assertEquals(40, Events.workoutBonus(WeeklyEvent.DISCIPLINA, squats, b)!!.second)
        assertNull(Events.workoutBonus(WeeklyEvent.NUCLEO, squats, b))
    }

    @Test fun titles() {
        val d = AppData(xp = 0)
        assertEquals(Rank.HIERRO.title, Titles.active(d))
        assertEquals(Rank.HIERRO.title, Titles.active(d.copy(activeTitle = "Piernas de Acero")))  // aún no ganado
        val won = d.copy(eventTitles = setOf("Piernas de Acero"), activeTitle = "Piernas de Acero")
        assertEquals("Piernas de Acero", Titles.active(won))
        assertTrue(Titles.available(won).any { it.name == "Piernas de Acero" })
    }

    @Test fun claimingAllChallengesGivesBonusAndTitle() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val today = LocalDate.now()
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), completeWeek(today)))
        val v = AppViewModel(app)
        val cs = Events.challenges(v.data.value, today)
        assertTrue(cs.all { it.done && !it.claimed })
        val xp0 = v.data.value.xp
        fun idle(cond: () -> Boolean) {
            val end = System.currentTimeMillis() + 5000
            while (!cond() && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }
            assertTrue(cond())
        }
        cs.forEach { c -> v.claimChallenge(c.id); idle { Events.challenges(v.data.value, today).first { it.id == c.id }.claimed } }
        val event = Events.eventFor(today)
        idle { event.title in v.data.value.eventTitles }
        assertEquals(xp0 + cs.sumOf { it.xp } + Events.WEEK_BONUS_XP, v.data.value.xp)
        idle { v.events.value.any { it is SystemEvent.Toast && it.title == "Título desbloqueado: ${event.title}" } }
        // Reclamar dos veces no da XP extra.
        v.claimChallenge(cs.first().id); shadowOf(Looper.getMainLooper()).idle()
        assertEquals(xp0 + cs.sumOf { it.xp } + Events.WEEK_BONUS_XP, v.data.value.xp)
        v.setActiveTitle(event.title); idle { v.data.value.activeTitle == event.title }
        assertEquals(event.title, Titles.active(v.data.value))
    }

    @Test fun fastTapsDoNotGiveTheBonusTwice() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val today = LocalDate.now()
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), completeWeek(today)))
        val v = AppViewModel(app)
        val cs = Events.challenges(v.data.value, today)
        val xp0 = v.data.value.xp
        // Los 3 desafíos (y uno repetido) reclamados sin esperar entre toques.
        (cs + cs.first()).forEach { v.claimChallenge(it.id) }
        val end = System.currentTimeMillis() + 5000
        while (Events.eventFor(today).title !in v.data.value.eventTitles && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }
        repeat(20) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }
        assertEquals(xp0 + cs.sumOf { it.xp } + Events.WEEK_BONUS_XP, v.data.value.xp)
        assertEquals(1, v.events.value.count { it is SystemEvent.Toast && it.kind == SystemEvent.ToastKind.LOGRO })
    }
}
