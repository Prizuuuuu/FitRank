package com.fitrank.app

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.*
import com.fitrank.app.logic.Reminders
import com.fitrank.app.logic.RoutineGenerator
import com.fitrank.app.notify.AppVisibility
import com.fitrank.app.notify.Notifier
import com.fitrank.app.notify.ReminderReceiver
import com.fitrank.app.notify.ReminderScheduler
import com.fitrank.app.notify.RestAlarm
import com.fitrank.app.notify.RestAlarmReceiver
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationTest {

    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.now()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun data(trainToday: Boolean, trainedToday: Boolean = false): AppData {
        val day = if (trainToday) today.dayOfWeek.value else (today.dayOfWeek.value % 7) + 1
        val profile = UserProfile(name = "Test", muscles = Muscle.entries.toSet(), trainingDays = setOf(day), split = SplitType.CUERPO_COMPLETO, onboarded = true)
        val logs = if (trainedToday) listOf(
            WorkoutLog("x", System.currentTimeMillis(), "Hoy", 1800, List(30) { SetLog("sentadilla", 8, 60.0) }, 100, emptyList())
        ) else emptyList()
        return AppData(profile, RoutineGenerator.generate(profile), logs)
    }

    private fun write(d: AppData) = File(app.filesDir, "fitrank.json").writeText(json.encodeToString(AppData.serializer(), d))

    private fun waitUntil(cond: () -> Boolean) {
        repeat(200) { if (cond()) return; ShadowLooper.idleMainLooper(); Thread.sleep(10) }
        assertTrue("condición no cumplida", cond())
    }

    private val nm get() = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val am get() = shadowOf(app.getSystemService(AlarmManager::class.java))

    /** Solo la alarma del descanso (las de recordatorios también están programadas). */
    private fun restAlarm() = am.scheduledAlarms.firstOrNull {
        shadowOf(it.operation).savedIntent.component?.className == RestAlarmReceiver::class.java.name
    }

    @Before fun grant() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        AppVisibility.foreground = false
    }

    // ---------- Lógica pura ----------

    @Test fun nextTriggerIsTodayOrTomorrow() {
        val now = LocalDateTime.of(2026, 12, 14, 17, 0)
        assertEquals(LocalDateTime.of(2026, 12, 14, 18, 0), Reminders.nextTrigger(now, LocalTime.of(18, 0)))
        assertEquals(LocalDateTime.of(2026, 12, 15, 9, 30), Reminders.nextTrigger(now, LocalTime.of(9, 30)))
        assertEquals(LocalDateTime.of(2026, 12, 15, 17, 0), Reminders.nextTrigger(now, LocalTime.of(17, 0)))
    }

    @Test fun lateReminderTime() {
        assertEquals(LocalTime.of(21, 0), Reminders.lateTime(NotificationSettings(reminderHour = 8)))
        assertEquals(LocalTime.of(22, 30), Reminders.lateTime(NotificationSettings(reminderHour = 20, reminderMinute = 30)))
        assertNull(Reminders.lateTime(NotificationSettings(reminderHour = 22)))
        assertNull(Reminders.lateTime(NotificationSettings(reminderHour = 23, reminderMinute = 30)))
    }

    @Test fun reminderOnlyOnTrainingDaysWithoutWorkout() {
        val msg = Reminders.message(data(trainToday = true), today, Reminders.Slot.MAIN)
        assertNotNull(msg); println(msg)
        assertTrue(msg!!.text.contains("XP"))
        assertNotNull(Reminders.message(data(trainToday = true), today, Reminders.Slot.LATE))
        assertNull(Reminders.message(data(trainToday = false), today, Reminders.Slot.MAIN))
        assertNull(Reminders.message(data(trainToday = true, trainedToday = true), today, Reminders.Slot.MAIN))
        assertNull(Reminders.message(AppData(), today, Reminders.Slot.MAIN))
    }

    @Test fun sessionSurvivesSerialization() {
        val s = WorkoutSession("Push", 123L, listOf(SessionExercise("press_banca", 90, listOf(SessionSet(8, 60.0, true), SessionSet(8, 60.0)))), restEndAt = 999L, restTotalSec = 90)
        val back = json.decodeFromString(AppData.serializer(), json.encodeToString(AppData.serializer(), AppData(activeSession = s)))
        assertEquals(s, back.activeSession)
        assertEquals("Press de banca · serie 2/2", s.nextSetLabel())
        // Los datos guardados por versiones anteriores (sin estos campos) siguen cargando.
        val old = json.decodeFromString(AppData.serializer(), """{"xp": 50}""")
        assertNull(old.activeSession)
        assertTrue(old.notifications.trainingReminder)
    }

    // ---------- Android (Robolectric) ----------

    @Test fun restSchedulesExactAlarmAndSkipCancelsIt() {
        write(data(trainToday = true))
        val v = AppViewModel(app)
        v.startWorkout(v.data.value.routines.first())
        val before = System.currentTimeMillis()
        v.toggleSetDone(0, 0)
        val alarm = restAlarm()
        assertNotNull("debe programar la alarma del descanso", alarm)
        val rest = v.session.value!!.exercises[0].restSec
        assertTrue(alarm!!.triggerAtTime in before + rest * 1000L - 50..System.currentTimeMillis() + rest * 1000L + 50)
        assertNotNull(v.rest.value)
        // En segundo plano aparece la cuenta atrás.
        v.onAppVisible(false)
        assertNotNull(nm.getNotification(Notifier.ID_REST_LIVE))
        v.addRestTime(30)
        assertEquals(alarm.triggerAtTime + 30_000, restAlarm()!!.triggerAtTime)
        v.onAppVisible(true)
        assertNull(nm.getNotification(Notifier.ID_REST_LIVE))
        v.skipRest()
        assertNull(restAlarm())
        assertNull(v.rest.value)
    }

    @Test fun restAlarmPostsNotificationOnlyInBackground() {
        AppVisibility.foreground = true
        RestAlarmReceiver().onReceive(app, Intent().putExtra(RestAlarm.EXTRA_NEXT, "Sentadilla · serie 2/4"))
        assertNull(nm.getNotification(Notifier.ID_REST_DONE))
        AppVisibility.foreground = false
        RestAlarmReceiver().onReceive(app, Intent().putExtra(RestAlarm.EXTRA_NEXT, "Sentadilla · serie 2/4"))
        val n = nm.getNotification(Notifier.ID_REST_DONE)
        assertNotNull(n)
        assertEquals(Notifier.CH_REST_DONE, n.channelId)
        assertTrue(n.extras.getString("android.text")!!.contains("Sentadilla"))
    }

    @Test fun noNotificationWithoutPermission() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        RestAlarmReceiver().onReceive(app, Intent())
        assertNull(nm.getNotification(Notifier.ID_REST_DONE))
    }

    @Test fun reminderReceiverPostsAndReschedules() {
        write(data(trainToday = true))
        val intent = Intent(app, ReminderReceiver::class.java).setAction(ReminderScheduler.ACTION_REMINDER).putExtra(ReminderScheduler.EXTRA_SLOT, "MAIN")
        ReminderReceiver().onReceive(app, intent)
        val n = nm.getNotification(Notifier.ID_REMINDER)
        assertNotNull(n)
        println(n.extras.getString("android.title") + " — " + n.extras.getString("android.text"))
        // Quedan programados el recordatorio principal y el nocturno.
        assertEquals(2, am.scheduledAlarms.size)
        val first = am.scheduledAlarms.minOf { it.triggerAtTime }
        assertTrue(first > System.currentTimeMillis())

        // Día de descanso: no molesta.
        app.getSystemService(NotificationManager::class.java).cancelAll()
        write(data(trainToday = false))
        ReminderReceiver().onReceive(app, intent)
        assertNull(nm.getNotification(Notifier.ID_REMINDER))
    }

    @Test fun disablingRemindersCancelsAlarms() {
        write(data(trainToday = true))
        val v = AppViewModel(app)
        assertEquals(2, am.scheduledAlarms.size)
        v.updateNotifications { it.copy(trainingReminder = false, lateReminder = false) }
        waitUntil { am.scheduledAlarms.isEmpty() }
        assertFalse(Repository(app).data.value.notifications.trainingReminder)
        // Al reactivarlo con otra hora se programa para esa hora.
        v.updateNotifications { it.copy(trainingReminder = true, reminderHour = 7, reminderMinute = 15) }
        waitUntil { am.scheduledAlarms.size == 1 }
        val at = java.time.Instant.ofEpochMilli(am.scheduledAlarms.single().triggerAtTime).atZone(ZoneId.systemDefault()).toLocalTime()
        assertEquals(LocalTime.of(7, 15), at)
    }

    @Test fun workoutIsRestoredAfterProcessDeath() {
        write(data(trainToday = true))
        val v1 = AppViewModel(app)
        v1.startWorkout(v1.data.value.routines.first())
        v1.updateSet(0, 0, 10, 42.5)
        v1.toggleSetDone(0, 0)
        v1.onAppVisible(false)  // al salir de la app se guarda de inmediato
        waitUntil { Repository(app).data.value.activeSession?.exercises?.get(0)?.sets?.get(0)?.done == true }

        // "Android cierra la app": un ViewModel nuevo lee el disco.
        val v2 = AppViewModel(app)
        val s = v2.session.value
        assertNotNull(s)
        assertEquals(42.5, s!!.exercises[0].sets[0].weight, 0.0)
        assertTrue(s.exercises[0].sets[0].done)
        assertNotNull("el descanso sigue corriendo", v2.rest.value)

        v2.finishWorkout()
        waitUntil { Repository(app).data.value.logs.size == 1 }
        assertNull(Repository(app).data.value.activeSession)
    }
}
