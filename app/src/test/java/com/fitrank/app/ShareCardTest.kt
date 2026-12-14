package com.fitrank.app

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.*
import com.fitrank.app.logic.Rank
import com.fitrank.app.logic.RoutineGenerator
import com.fitrank.app.share.ShareCard
import com.fitrank.app.share.ShareCardRenderer
import com.fitrank.app.share.Sharing
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ShareCardTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun data(): AppData {
        val profile = UserProfile(name = "Nico", goal = Goal.HIPERTROFIA, muscles = Muscle.entries.toSet(), trainingDays = setOf(1, 3, 5), onboarded = true)
        val logs = (0 until 12).map { i ->
            WorkoutLog("l$i", System.currentTimeMillis() - (40 - i * 3) * 86_400_000L, "Push", 3300, List(16) { SetLog("press_banca", 8, 60.0 + i) }, 250,
                if (i % 3 == 0) listOf("Press de banca") else emptyList())
        }
        return AppData(profile, RoutineGenerator.generate(profile), logs, xp = 26000)
    }

    private fun save(name: String, bmp: Bitmap) {
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun rendersAllCards() {
        val r = ShareCardRenderer(app)
        val d = data()
        val log = WorkoutLog("w", System.currentTimeMillis(), "Push · Pecho, Hombros, Tríceps", 3720,
            List(18) { SetLog("press_banca", 8, 80.0) }, 345, listOf("Press de banca", "Press militar"), listOf("Elevaciones laterales"))
        val cards = mapOf(
            "20_compartir_entreno" to ShareCard.Workout(log),
            "21_compartir_rango" to ShareCard.LevelUp(15, Rank.ORO, rankChanged = true),
            "22_compartir_record" to ShareCard.Record("Press de banca", 82.5, 8, 104.5),
            "23_compartir_jugador" to ShareCard.Profile,
        )
        cards.forEach { (name, card) ->
            val bmp = r.render(card, d)
            assertEquals(ShareCardRenderer.W, bmp.width); assertEquals(ShareCardRenderer.H, bmp.height)
            save(name, bmp)
        }
        // Entreno sin récords: muestra el lema del rango.
        save("24_compartir_entreno_simple", r.render(ShareCard.Workout(log.copy(newRecords = emptyList(), overloads = emptyList())), d))
    }

    @Test fun shareIntentUsesFileProvider() {
        val bmp = ShareCardRenderer(app).render(ShareCard.Profile, data())
        val uri = Sharing.cacheImage(app, bmp, ShareCard.Profile.fileName)
        assertEquals("content", uri.scheme)
        assertEquals("${app.packageName}.fileprovider", uri.authority)
        assertTrue(File(app.cacheDir, "shared/${ShareCard.Profile.fileName}").length() > 10_000)
        val chooser = Sharing.shareIntent(uri)
        val send = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("image/png", send.type)
        assertEquals(uri, send.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }
}
