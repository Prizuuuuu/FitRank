package com.fitrank.app

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.*
import com.fitrank.app.logic.RoutineGenerator
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun sample(name: String, workouts: Int): AppData {
        val p = UserProfile(name = name, muscles = Muscle.entries.toSet(), trainingDays = setOf(1, 3, 5), onboarded = true)
        val logs = (0 until workouts).map { WorkoutLog("l$it", 1_700_000_000_000 + it * 86_400_000L, "R", 3600, listOf(SetLog("press_banca", 8, 60.0)), 200) }
        return AppData(p, RoutineGenerator.generate(p), logs, xp = workouts * 200, unlockedAchievements = setOf("first"),
            eventTitles = setOf("Ariete"), notifications = NotificationSettings(reminderHour = 7))
    }

    private fun idle(cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 5000
        while (!cond() && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }
        assertTrue(cond())
    }

    @Test fun roundTripKeepsEverythingButActiveWorkout() {
        val d = sample("Nico", 5).copy(activeSession = WorkoutSession("x", 1, emptyList()))
        val text = Backup.encode(d, now = 123)
        assertTrue(text.contains("\"app\": \"FitRank\""))
        val back = Backup.decode(text)
        assertEquals(123, back.exportedAt)
        assertEquals(d.copy(activeSession = null), back.data)
        // El archivo interno de la app (sin cabecera) también se acepta.
        val raw = Json.encodeToString(AppData.serializer(), d)
        assertEquals(d.copy(activeSession = null), Backup.decode(raw).data)
    }

    @Test fun rejectsInvalidFilesWithClearMessages() {
        fun msg(t: String) = try { Backup.decode(t); null } catch (e: BackupException) { e.message }
        assertEquals("El archivo está vacío.", msg("  "))
        assertTrue(msg("hola")!!.contains("no es JSON"))
        assertTrue(msg("""{"foo": 1}""")!!.contains("no es una copia"))
        assertTrue(msg("""{"app": "Otra", "format": 1, "exportedAt": 0, "data": {}}""")!!.contains("no es de FitRank"))
        assertTrue(msg("""{"app": "FitRank", "format": 99, "exportedAt": 0, "data": {}}""")!!.contains("más nueva"))
        assertTrue(msg("""{"app": "FitRank", "format": 1, "exportedAt": 0, "data": "roto"}""")!!.contains("dañada"))
    }

    @Test fun exportAndShare() {
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), sample("Nico", 4)))
        val v = AppViewModel(app)
        val out = ByteArrayOutputStream()
        val uri = Uri.parse("content://test/backup.json")
        shadowOf(app.contentResolver).registerOutputStream(uri, out)
        v.exportBackup(uri)
        idle { v.backupMessage.value != null }
        assertEquals("✓ Copia guardada", v.backupMessage.value)
        assertEquals(4, Backup.decode(out.toString(Charsets.UTF_8)).data.logs.size)
        assertNotNull(v.data.value.lastBackupMillis)

        var intent: Intent? = null
        kotlinx.coroutines.runBlocking { intent = v.backupShareIntent() }
        val send = intent!!.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("application/json", send.type)
        assertTrue(File(app.cacheDir, "shared/${Backup.fileName()}").readText().contains("\"Nico\""))
    }

    @Test fun restoreReplacesDataAndCanBeUndone() {
        val current = sample("Actual", 2)
        val incoming = sample("Copia", 9)
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), current))
        val v = AppViewModel(app)
        val uri = Uri.parse("content://test/in.json")
        shadowOf(app.contentResolver).registerInputStream(uri, ByteArrayInputStream(Backup.encode(incoming, now = 5).toByteArray()))
        v.readBackup(uri)
        idle { v.importPreview.value != null }
        assertEquals("Copia", v.importPreview.value!!.data.profile.name)
        assertEquals("Actual", v.data.value.profile.name)  // aún no se reemplaza

        v.confirmImport()
        idle { v.data.value.profile.name == "Copia" }
        assertEquals(9, v.data.value.logs.size)
        assertEquals(5L, v.data.value.lastBackupMillis)
        assertTrue(v.canUndoImport())
        idle { Repository(app).data.value.profile.name == "Copia" }

        v.undoImport()
        idle { v.data.value.profile.name == "Actual" }
        assertEquals(2, v.data.value.logs.size)
        idle { !v.canUndoImport() }
    }

    @Test fun restoreFromWelcomeScreen() {
        File(app.filesDir, "fitrank.json").delete()
        val v = AppViewModel(app)
        assertFalse(v.data.value.profile.onboarded)
        val uri = Uri.parse("content://test/new_phone.json")
        shadowOf(app.contentResolver).registerInputStream(uri, ByteArrayInputStream(Backup.encode(sample("Nico", 3)).toByteArray()))
        v.readBackup(uri); idle { v.importPreview.value != null }
        v.confirmImport(); idle { v.data.value.profile.onboarded }
        assertFalse("no hay nada que deshacer en un teléfono nuevo", v.canUndoImport())
        idle { v.events.value.any { it is SystemEvent.Toast && it.title == "Copia restaurada" } }
    }

    @Test fun invalidFileShowsError() {
        File(app.filesDir, "fitrank.json").delete()
        val v = AppViewModel(app)
        val uri = Uri.parse("content://test/foto.jpg")
        shadowOf(app.contentResolver).registerInputStream(uri, ByteArrayInputStream(byteArrayOf(-1, -40, -1, 0)))
        v.readBackup(uri); idle { v.backupMessage.value != null }
        assertNull(v.importPreview.value)
        println(v.backupMessage.value)
    }
}
