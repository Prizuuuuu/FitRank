package com.fitrank.app

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneId

/** Renderiza las pantallas principales con datos de ejemplo y guarda capturas en build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun sampleData(): AppData {
        val profile = UserProfile(name = "Nico", age = 28, bodyWeightKg = 78.0, targetWeightKg = 72.0, sex = Sex.HOMBRE, health = setOf(HealthCondition.RODILLA), heightCm = 178, goal = Goal.HIPERTROFIA, level = Level.INTERMEDIO, split = SplitType.PUSH_PULL_LEGS, muscles = Muscle.entries.toSet(), trainingDays = setOf(1, 3, 5), onboarded = true)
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
        return AppData(profile, routines, logs, xp = 26000, unlockedAchievements = setOf("first", "w10", "pr1", "vol10"),
            questChecks = mapOf(today.toString() to setOf("water")),
            weightLog = listOf(WeightEntry(System.currentTimeMillis() - 30L * 86_400_000, 81.0), WeightEntry(System.currentTimeMillis() - 15L * 86_400_000, 79.4), WeightEntry(System.currentTimeMillis(), 78.0)))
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
    @Test fun emblems() {
        rule.setContent {
            FitRankTheme {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) {
                    com.fitrank.app.logic.Rank.entries.chunked(2).forEach { row ->
                        androidx.compose.foundation.layout.Row {
                            row.forEach { r ->
                                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.weight(1f), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                    com.fitrank.app.ui.components.RankEmblem(r, 150.dp)
                                    androidx.compose.material3.Text(r.label.uppercase(), color = r.color)
                                }
                            }
                        }
                    }
                }
            }
        }
        shot("8_emblemas")
    }
    @Test fun onboardingSplit() {
        rule.setContent { FitRankTheme { androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) { com.fitrank.app.ui.screens.SplitSelector(SplitType.PUSH_PULL_LEGS) {}; com.fitrank.app.ui.screens.PlaceSelector(TrainingPlace.CASA_MANCUERNAS) {} } } }
        shot("9_divisiones")
    }
    /** Captura una animación en el instante [ms] con el reloj de Compose detenido. */
    private fun animShot(name: String, ms: Long, content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { FitRankTheme { content() } }
        rule.mainClock.advanceTimeBy(ms)
        shot(name)
    }

    @Test fun toast() = animShot("10_popup", 900) {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding(top = 0.dp)) {
            com.fitrank.app.ui.components.SystemToast(SystemEvent.Toast("Objetivo completado", "Bebe 2 litros de agua", 10, "✓", SystemEvent.ToastKind.MISION), 60_000) {}
        }
    }
    @Test fun questCelebration() = animShot("11_mision_completada", 4200) {
        com.fitrank.app.ui.components.DailyQuestCelebration(
            SystemEvent.DailyQuestComplete(15, listOf("Completa el entreno · Push", "Bebe 2 litros de agua", "Alcanza tu proteína", "Duerme 7 horas o más"), 340, 50, 4)
        ) {}
    }
    @Test fun levelUpCelebration() = animShot("12_nuevo_rango", 2500) {
        com.fitrank.app.ui.components.LevelUpCelebration(SystemEvent.LevelUp(14, 15, com.fitrank.app.logic.Rank.ORO, true), onShare = {}) {}
    }
    @Test fun onboardingBody() {
        rule.setContent { FitRankTheme { androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(24.dp)) {
            com.fitrank.app.ui.screens.BodyStep(UserProfile(heightCm = 178, bodyWeightKg = 82.0, targetWeightKg = 75.0)) {}
        } } }
        shot("13_registro_cuerpo")
    }
    @Test fun onboardingHealth() {
        rule.setContent { FitRankTheme { androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(24.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
            com.fitrank.app.ui.screens.HealthStep(UserProfile(health = setOf(HealthCondition.RODILLA, HealthCondition.HIPERTENSION))) {}
        } } }
        shot("14_registro_salud")
    }
    private fun waitUntil(cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 5000
        while (!cond() && System.currentTimeMillis() < end) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        org.junit.Assert.assertTrue(cond())
    }

    @Test fun dailyQuestFlowEmitsPopupsAndCelebration() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val restDay = (LocalDate.now().dayOfWeek.value % 7) + 1  // un día que no es hoy
        val data = sampleData().let { it.copy(profile = it.profile.copy(trainingDays = setOf(restDay)), routines = emptyList(), questChecks = emptyMap(), questClaimed = emptySet()) }
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), data))
        val v = AppViewModel(app)
        val habits = com.fitrank.app.logic.PlayerSystem.dailyQuest(v.data.value, LocalDate.now()).objectives.map { it.id }
        org.junit.Assert.assertEquals(listOf("walk", "stretch", "water", "sleep"), habits)
        val xp0 = v.data.value.xp
        habits.forEach { id -> v.toggleQuestHabit(id); waitUntil { id in v.data.value.questChecks[LocalDate.now().toString()].orEmpty() } }
        waitUntil { v.events.value.any { it is SystemEvent.DailyQuestComplete } }
        waitUntil { v.events.value.count { it is SystemEvent.Toast && it.kind == SystemEvent.ToastKind.MISION } == 4 }
        val quest = v.events.value.filterIsInstance<SystemEvent.DailyQuestComplete>().single()
        v.claimDailyQuest(quest)
        waitUntil { LocalDate.now().toString() in v.data.value.questClaimed }
        org.junit.Assert.assertEquals(xp0 + 40 + 50, v.data.value.xp)
        org.junit.Assert.assertTrue(v.events.value.none { it is SystemEvent.DailyQuestComplete })
        // Reproducir los sonidos de cada tipo de evento no debe fallar.
        SystemEvent.ToastKind.entries.forEach { v.onEventShown(SystemEvent.Toast("t", "m", 0, "◈", it)) }
        v.onEventShown(SystemEvent.LevelUp(1, 2, com.fitrank.app.logic.Rank.HIERRO, false))
        v.onEventShown(SystemEvent.LevelUp(4, 5, com.fitrank.app.logic.Rank.BRONCE, true))
        v.onEventShown(quest)
        v.setSoundEnabled(false); waitUntil { !v.data.value.soundEnabled }
    }

    @Test fun notificationSettings() {
        val v = vm()
        rule.setContent {
            FitRankTheme {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) { NotificationSettingsSection(v) }
            }
        }
        shot("15_notificaciones")
    }

    @Test fun workoutResting() {
        val v = vm(); v.startWorkout(v.data.value.routines[0]); v.toggleSetDone(0, 0); v.toggleSetDone(0, 1)
        rule.setContent { FitRankTheme { WorkoutScreen(v) {} } }; shot("16_descanso")
    }

    @Test @Config(qualifiers = "w411dp-h1400dp-xxhdpi")
    fun muscleMap() {
        // Semana variada: empuje fuerte, tirón medio, pierna ligera y sin gemelos.
        val base = sampleData()
        val now = System.currentTimeMillis()
        fun log(daysAgo: Int, vararg ex: Pair<String, Int>) = WorkoutLog("m$daysAgo", now - daysAgo * 86_400_000L, "R", 3600,
            ex.flatMap { (id, n) -> List(n) { SetLog(id, 10, 40.0) } }, 100)
        val d = base.copy(logs = base.logs + listOf(
            log(1, "press_banca" to 4, "press_inclinado_mancuernas" to 4, "elevaciones_laterales" to 4, "press_militar" to 3),
            log(3, "dominadas" to 3, "remo_barra" to 3, "curl_barra" to 3),
            log(5, "sentadilla" to 3, "hip_thrust" to 2, "plancha" to 3),
        ))
        rule.setContent {
            FitRankTheme {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) { MuscleMapSection(d, {}) }
            }
        }
        shot("17_mapa_muscular")
    }

    @Test @Config(qualifiers = "w411dp-h1100dp-xxhdpi")
    fun weeklyEvent() {
        val d = sampleData()
        val monday = com.fitrank.app.logic.Events.monday(LocalDate.now())
        val log = WorkoutLog("ev", monday.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), "Pierna", 3600,
            List(12) { SetLog("sentadilla", 8, 80.0) } + List(6) { SetLog("hip_thrust", 10, 60.0) }, 300, overloads = listOf("Sentadilla"))
        val data = d.copy(logs = d.logs + log)
        rule.setContent {
            FitRankTheme {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) { WeeklyEventCard(data, {}) }
            }
        }
        shot("25_evento_semanal")
    }

    @Test fun backupSection() {
        val v = vm()
        rule.setContent {
            FitRankTheme {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) { BackupSection(v) }
            }
        }
        shot("26_copia_seguridad")
    }

    @Test fun healthConnect() {
        val fake = FakeHealth(stepCount = 4200)
        com.fitrank.app.health.HealthGateways.factory = { fake }
        try {
            val base = sampleData()
            File(ApplicationProvider.getApplicationContext<Application>().filesDir, "fitrank.json").writeText(
                Json.encodeToString(AppData.serializer(), base.copy(health = HealthSettings(enabled = true, lastSyncMillis = System.currentTimeMillis() - 5 * 60_000, stepsDate = LocalDate.now().toString(), steps = 4200)))
            )
            val v = AppViewModel(ApplicationProvider.getApplicationContext())
            rule.setContent {
                FitRankTheme {
                    androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) { HealthConnectSection(v) }
                }
            }
            shot("29_health_connect")
        } finally {
            com.fitrank.app.health.HealthGateways.factory = { com.fitrank.app.health.HealthConnectGateway(it.applicationContext) }
        }
    }

    @Test fun friendsJoin() {
        com.fitrank.app.social.SocialBackends.factory = { FakeSocial() }
        try {
            val v = vm()
            rule.setContent { FitRankTheme { RankingScreen(v) } }
            rule.onNodeWithText("AMIGOS").performClick()
            shot("31_amigos_unirse")
        } finally { com.fitrank.app.social.SocialBackends.factory = { com.fitrank.app.social.NotConfigured } }
    }

    @Test fun friendsLeaderboard() {
        val fake = FakeSocial()
        com.fitrank.app.social.SocialBackends.factory = { fake }
        try {
            val week = com.fitrank.app.logic.Gamification.weekKey(LocalDate.now())
            val friends = listOf(
                PlayerCard("a", "Laura_Squat", 18, "ORO", 34000, week, 1240, 6, "El Imparable", "AAAAAA"),
                PlayerCard("b", "Dani Press", 9, "BRONCE", 7200, week, 610, 2, "", "BBBBBB"),
                PlayerCard("c", "Marta Fit", 22, "PLATINO", 52000, week, 380, 9, "Piernas de Acero", "CCCCCC"),
                PlayerCard("d", "Hulk_Javi", 31, "DIAMANTE", 98000, week - 1, 900, 0, "", "DDDDDD"),
            )
            friends.forEach { fake.players[it.uid] = it; fake.friendships += setOf("me", it.uid) }
            val base = sampleData()
            val today = LocalDate.now()
            val logs = base.logs + WorkoutLog("w1", System.currentTimeMillis(), "Push", 3600, listOf(SetLog("press_banca", 8, 70.0)), 720)
            File(ApplicationProvider.getApplicationContext<Application>().filesDir, "fitrank.json").writeText(
                Json.encodeToString(AppData.serializer(), base.copy(logs = logs, social = SocialSettings(joined = true, uid = "me", nickname = "Nico", friendCode = "K7XM4Q", friends = friends, lastFetchMillis = System.currentTimeMillis())))
            )
            val v = AppViewModel(ApplicationProvider.getApplicationContext())
            rule.setContent { FitRankTheme { RankingScreen(v) } }
            rule.onNodeWithText("AMIGOS").performClick()
            shot("32_amigos_ranking")
        } finally { com.fitrank.app.social.SocialBackends.factory = { com.fitrank.app.social.NotConfigured } }
    }

    @Test fun healthPrivacy() { rule.setContent { FitRankTheme { com.fitrank.app.health.HealthPrivacyScreen {} } }; shot("30_privacidad_salud") }

    @Test fun onboarding() { rule.setContent { FitRankTheme { OnboardingScreen(onRestore = {}) {} } }; shot("0_bienvenida") }
}
