package com.fitrank.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.fitrank.app.MainActivity
import com.fitrank.app.R
import com.fitrank.app.data.Repository
import com.fitrank.app.logic.Rank
import com.fitrank.app.notify.Notifier
import com.fitrank.app.ui.components.drawRankEmblem
import java.time.LocalDate

private val ICE = ColorProvider(Color(0xFFDCEBFF))
private val MUTED = ColorProvider(Color(0xFF8FA6C8))
private val CYAN = ColorProvider(Color(0xFF7FD4FF))
private val BLUE = ColorProvider(Color(0xFF3D7BFF))
private val ONLINE = ColorProvider(Color(0xFF4CFF9A))
private val AMBER = ColorProvider(Color(0xFFFFB547))
private val TRACK = ColorProvider(Color(0x337FD4FF))

/** Widget de pantalla de inicio: nivel, rango, misión del día, racha y evento semanal. */
class FitRankWidget : GlanceAppWidget() {

    companion object {
        val SMALL = DpSize(120.dp, 80.dp)
        val WIDE = DpSize(250.dp, 110.dp)
        val LARGE = DpSize(250.dp, 180.dp)

        /** Emblema dibujado como imagen (el widget no puede usar Canvas de Compose). */
        fun emblemBitmap(rank: Rank, px: Int = 144): Bitmap {
            val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(Canvas(bmp)), Size(px.toFloat(), px.toFloat())) {
                drawRankEmblem(rank, px.toFloat())
            }
            return bmp
        }
    }

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, WIDE, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = WidgetState.from(Repository(context).data.value, LocalDate.now())
        val emblem = emblemBitmap(state.rank)
        provideContent { WidgetContent(state, emblem) }
    }
}

private fun openIntent(context: Context, open: String?) =
    Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .apply { if (open != null) putExtra(Notifier.EXTRA_OPEN, open) }

@Composable
fun WidgetContent(s: WidgetState, emblem: Bitmap) {
    val context = LocalContext.current
    val size = LocalSize.current
    val root = GlanceModifier.fillMaxSize()
        .background(ImageProvider(R.drawable.widget_bg))
        .appWidgetBackground()
        .cornerRadius(20.dp)
        .padding(12.dp)
        .clickable(actionStartActivity(openIntent(context, null)))

    if (!s.onboarded) {
        Column(root, verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("◈ FITRANK", style = TextStyle(color = CYAN, fontWeight = FontWeight.Bold, fontSize = 13.sp))
            Spacer(GlanceModifier.height(6.dp))
            Text("Crea tu perfil para empezar", style = TextStyle(color = ICE, fontSize = 13.sp))
        }
        return
    }

    val statusColor = when (s.status) {
        WidgetState.Status.DONE -> ONLINE
        WidgetState.Status.CLAIM -> AMBER
        else -> CYAN
    }

    if (size.width < FitRankWidget.WIDE.width) {
        // ---- Pequeño: emblema + nivel + estado ----
        Column(root, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(emblem), "Rango ${s.rank.label}", GlanceModifier.size(36.dp))
                Spacer(GlanceModifier.width(6.dp))
                Column {
                    Text("NV ${s.level}", style = TextStyle(color = ICE, fontWeight = FontWeight.Bold, fontSize = 16.sp))
                    Text(s.rank.label.uppercase(), style = TextStyle(color = ColorProvider(s.rank.color), fontWeight = FontWeight.Bold, fontSize = 11.sp))
                }
            }
            Spacer(GlanceModifier.height(6.dp))
            LinearProgressIndicator(s.progress, GlanceModifier.fillMaxWidth().height(5.dp), color = BLUE, backgroundColor = TRACK)
            Spacer(GlanceModifier.height(6.dp))
            Text(
                when (s.status) {
                    WidgetState.Status.DONE -> "✓ Misión hecha"
                    WidgetState.Status.CLAIM -> "🎁 Reclamar"
                    WidgetState.Status.REST -> "Descanso · 🔥${s.streak}"
                    else -> "⚔️ Misión · 🔥${s.streak}"
                },
                style = TextStyle(color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Bold), maxLines = 1,
            )
        }
        return
    }

    // ---- Mediano / grande ----
    Column(root) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("◈ FITRANK", style = TextStyle(color = CYAN, fontWeight = FontWeight.Bold, fontSize = 11.sp), modifier = GlanceModifier.defaultWeight())
            Text("🔥 ${s.streak} sem", style = TextStyle(color = ICE, fontSize = 11.sp, fontWeight = FontWeight.Bold))
        }
        Spacer(GlanceModifier.height(6.dp))
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(emblem), "Rango ${s.rank.label}", GlanceModifier.size(46.dp))
            Spacer(GlanceModifier.width(10.dp))
            Column(GlanceModifier.defaultWeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("NIVEL ${s.level}", style = TextStyle(color = ICE, fontWeight = FontWeight.Bold, fontSize = 17.sp))
                    Spacer(GlanceModifier.width(8.dp))
                    Text(s.rank.label.uppercase(), style = TextStyle(color = ColorProvider(s.rank.color), fontWeight = FontWeight.Bold, fontSize = 12.sp))
                }
                Spacer(GlanceModifier.height(4.dp))
                LinearProgressIndicator(s.progress, GlanceModifier.fillMaxWidth().height(6.dp), color = BLUE, backgroundColor = TRACK)
                Text(s.xpText, style = TextStyle(color = MUTED, fontSize = 10.sp))
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                Text(s.missionTitle, style = TextStyle(color = ICE, fontWeight = FontWeight.Bold, fontSize = 13.sp), maxLines = 1)
                Text(s.missionDetail, style = TextStyle(color = statusColor, fontSize = 11.sp), maxLines = 1)
            }
            if (s.status != WidgetState.Status.DONE) {
                Spacer(GlanceModifier.width(8.dp))
                Box(
                    GlanceModifier.background(ImageProvider(R.drawable.widget_button)).cornerRadius(14.dp)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .clickable(actionStartActivity(openIntent(context, Notifier.OPEN_START_MISSION))),
                ) { Text(s.buttonLabel, style = TextStyle(color = ColorProvider(Color.White), fontWeight = FontWeight.Bold, fontSize = 12.sp)) }
            }
        }
        if (LocalSize.current.height >= FitRankWidget.LARGE.height) {
            Spacer(GlanceModifier.height(8.dp))
            Text(s.eventLine, style = TextStyle(color = AMBER, fontSize = 11.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}

class FitRankWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FitRankWidget()
}

/** Actualiza todos los widgets colocados (no hace nada si no hay ninguno). */
object WidgetUpdater {
    suspend fun update(context: Context) {
        runCatching { FitRankWidget().updateAll(context) }
    }
}
