package com.fitrank.app

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.*
import com.fitrank.app.logic.RoutineGenerator
import com.fitrank.app.ui.screens.*
import com.fitrank.app.ui.theme.FitRankTheme
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/** Renderiza las pantallas principales con datos de ejemplo y guarda capturas en build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun sampleData(): AppData {
        val profile = UserProfile("Nico", 28, 75.0, 178, Goal.HIPERTROFIA, Level.INTERMEDIO, Muscle.entries.toSet(), setOf(1, 3, 5), true)
        val routines = RoutineGenerator.generate(profile)
        val today = LocalDate.now()
        val logs = (0 until 14).map { i ->
            val d = today.minusDays((40 - i * 3).toLong())
            WorkoutLog(
                "l$i", d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 64_800_000, routines[i % 3].name, 3600 + i * 60,
                listOf(SetLog("press_banca", 8, 60.0 + i * 1.5), SetLog("press_banca", 8, 60.0 + i * 1.5), SetLog("sentadilla", 6, 80.0 + i * 2.5),
                    SetLog("remo_barra", 10, 50.0 + i), SetLog("elevaciones_laterales", 12, 8.0)),
                260, if (i > 0) listOf("Press de banca") else emptyList(),
            )
        }
        return AppData(profile, routines, logs, xp = 4200, unlockedAchievements = setOf("first", "w10", "pr1", "vol10"),
            questChecks = mapOf(today.toString() to setOf("water")))
    }

    private fun vm(): AppViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), sampleData()))
        return AppViewModel(app)
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(bmp)) }
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun home() { val v = vm(); rule.setContent { FitRankTheme { HomeScreen(v, {}, {}, {}) } }; shot("1_inicio") }
    @Test @Config(qualifiers = "w411dp-h2000dp-xxhdpi")
    fun homeFull() { val v = vm(); rule.setContent { FitRankTheme { HomeScreen(v, {}, {}, {}) } }; shot("1b_inicio_completo") }
    @Test fun routines() { val v = vm(); rule.setContent { FitRankTheme { RoutinesScreen(v, {}, {}) } }; shot("2_rutinas") }
    @Test fun workout() {
        val v = vm(); v.startWorkout(v.data.value.routines[0]); v.toggleSetDone(0, 0)
        rule.setContent { FitRankTheme { WorkoutScreen(v) {} } }; shot("3_entreno")
    }
    @Test fun progress() { val v = vm(); rule.setContent { FitRankTheme { ProgressScreen(v) } }; shot("4_progreso") }
    @Test fun ranking() { val v = vm(); rule.setContent { FitRankTheme { RankingScreen(v) } }; shot("5_ranking") }
    @Test fun profile() { val v = vm(); rule.setContent { FitRankTheme { ProfileScreen(v) {} } }; shot("6_perfil") }
    @Test fun learn() { rule.setContent { FitRankTheme { LearnScreen {} } }; shot("7_aprende") }
    @Test fun onboarding() { rule.setContent { FitRankTheme { OnboardingScreen {} } }; shot("0_bienvenida") }
}
