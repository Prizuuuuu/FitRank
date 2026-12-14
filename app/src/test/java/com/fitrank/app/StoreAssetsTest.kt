package com.fitrank.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.logic.Rank
import com.fitrank.app.widget.FitRankWidget
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Genera las piezas gráficas de la ficha de Play Store (las compone tools/store_assets.py). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class StoreAssetsTest {
    private val dir = File("build/store").apply { mkdirs() }
    private fun save(bmp: Bitmap, name: String) = File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

    @Test fun launcherIcon() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        // Vista previa del icono del teléfono con las máscaras más comunes de los launchers.
        val icon = ContextCompat.getDrawable(ctx, R.mipmap.ic_launcher) as android.graphics.drawable.AdaptiveIconDrawable
        val size = 432
        val sheet = Bitmap.createBitmap(size * 3 + 80, size + 40, Bitmap.Config.ARGB_8888)
        val c = Canvas(sheet)
        c.drawColor(android.graphics.Color.rgb(30, 30, 30))
        val masks = listOf(
            android.graphics.Path().apply { addCircle(size / 2f, size / 2f, size / 3f * 1.0f, android.graphics.Path.Direction.CW) },
            android.graphics.Path().apply { addRoundRect(size / 6f, size / 6f, size * 5 / 6f, size * 5 / 6f, size / 9f, size / 9f, android.graphics.Path.Direction.CW) },
            android.graphics.Path().apply { addRoundRect(size / 6f, size / 6f, size * 5 / 6f, size * 5 / 6f, size / 4f, size / 4f, android.graphics.Path.Direction.CW) },
        )
        masks.forEachIndexed { i, mask ->
            val layer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val lc = Canvas(layer)
            lc.clipPath(mask)
            icon.background.apply { setBounds(0, 0, size, size); draw(lc) }
            icon.foreground.apply { setBounds(0, 0, size, size); draw(lc) }
            c.drawBitmap(layer, 20f + i * (size + 20), 20f, null)
        }
        save(sheet, "launcher_preview")
    }

    @Test fun emblems() {
        Rank.entries.forEach { save(FitRankWidget.emblemBitmap(it, 600), "emblem_${it.name.lowercase()}") }
    }
}
