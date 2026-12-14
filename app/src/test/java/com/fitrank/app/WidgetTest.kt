package com.fitrank.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasText
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.*
import com.fitrank.app.logic.Rank
import com.fitrank.app.logic.RoutineGenerator
import com.fitrank.app.widget.FitRankWidget
import com.fitrank.app.widget.WidgetContent
import com.fitrank.app.widget.WidgetState
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.now()

    private fun data(trainToday: Boolean = true): AppData {
        val day = if (trainToday) today.dayOfWeek.value else (today.dayOfWeek.value % 7) + 1
        val p = UserProfile(name = "Nico", split = SplitType.CUERPO_COMPLETO, muscles = Muscle.entries.toSet(), trainingDays = setOf(day), onboarded = true)
        val logs = (1..6).map { WorkoutLog("l$it", today.minusDays(it * 3L).atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), "R", 3600, List(15) { SetLog("sentadilla", 8, 80.0) }, 200) }
        return AppData(p, RoutineGenerator.generate(p), logs, xp = 9000)
    }

    @Test fun stateReflectsTheDay() {
        val todo = WidgetState.from(data(), today)
        assertEquals(WidgetState.Status.TODO, todo.status)
        assertEquals("Iniciar misión", todo.buttonLabel)
        assertTrue(todo.missionTitle.startsWith("Hoy: "))
        assertEquals(WidgetState.Status.REST, WidgetState.from(data(trainToday = false), today).status)
        val inProgress = WidgetState.from(data().copy(activeSession = WorkoutSession("x", 0, emptyList())), today)
        assertEquals("Continuar misión", inProgress.buttonLabel)
        assertEquals(WidgetState.Status.DONE, WidgetState.from(data().copy(questClaimed = setOf(today.toString())), today).status)
        assertFalse(WidgetState.from(AppData(), today).onboarded)
    }

    @Test fun wideLayoutShowsLevelMissionAndButton() = runGlanceAppWidgetUnitTest {
        setAppWidgetSize(DpSize(300.dp, 200.dp))
        setContext(app)
        val s = WidgetState.from(data(), today)
        provideComposable { WidgetContent(s, FitRankWidget.emblemBitmap(s.rank)) }
        onNode(hasText("NIVEL ${s.level}")).assertExists()
        onNode(hasText("Iniciar misión")).assertExists()
        onNode(hasText(s.missionTitle)).assertExists()
        onNode(hasText(s.eventLine)).assertExists()
    }

    @Test fun smallLayoutIsCompact() = runGlanceAppWidgetUnitTest {
        setAppWidgetSize(DpSize(120.dp, 90.dp))
        setContext(app)
        val s = WidgetState.from(data(), today)
        provideComposable { WidgetContent(s, FitRankWidget.emblemBitmap(s.rank)) }
        onNode(hasText("NV ${s.level}")).assertExists()
        onNode(hasText("Iniciar misión")).assertDoesNotExist()
    }

    /** Genera los RemoteViews reales del widget y los dibuja para revisar el diseño. */
    @OptIn(ExperimentalGlanceApi::class)
    @Test fun renderPreview() {
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), data()))
        val density = app.resources.displayMetrics.density
        listOf("27_widget" to DpSize(320.dp, 190.dp), "27b_widget_pequeno" to DpSize(150.dp, 110.dp)).forEach { (name, size) ->
            val rv = runBlocking { FitRankWidget().compose(app, size = size) }
            val parent = FrameLayout(app)
            val view: View = rv.apply(app, parent)
            val w = (size.width.value * density).toInt(); val h = (size.height.value * density).toInt()
            parent.addView(view, FrameLayout.LayoutParams(w, h))
            parent.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            parent.layout(0, 0, w, h)
            val pad = (16 * density).toInt()
            val bmp = Bitmap.createBitmap(w + 2 * pad, h + 2 * pad, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(0xFF2A3346.toInt())  // fondo de "pantalla de inicio"
            c.translate(pad.toFloat(), pad.toFloat())
            parent.draw(c)
            File("build/screens").mkdirs()
            File("build/screens/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
