package com.fitrank.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitrank.app.data.AppData
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Muscle
import com.fitrank.app.data.excludedExercises
import com.fitrank.app.logic.MuscleLoad
import com.fitrank.app.ui.components.*
import com.fitrank.app.ui.theme.*
import java.time.LocalDate
import kotlin.math.roundToInt

private fun fmtSets(x: Double) = if (x % 1.0 == 0.0) "${x.toInt()}" else "%.1f".format(x).replace('.', ',')

/** Mapa corporal con la carga de cada músculo y recomendaciones para los descuidados. */
@Composable
fun MuscleMapSection(data: AppData, onOpenExercise: (String) -> Unit, today: LocalDate = LocalDate.now()) {
    var days by rememberSaveable { mutableIntStateOf(7) }
    val load = remember(data.logs, days, today) { MuscleLoad.sets(data.logs, today, days) }
    val levels = Muscle.entries.associateWith { m -> MuscleLoad.level(load.getValue(m), MuscleLoad.target(m, data.profile, days)) }
    val neglected = MuscleLoad.neglected(load, data.profile)
    val since = remember(data.logs, today) { MuscleLoad.daysSinceTrained(data.logs, today) }
    var selected by rememberSaveable { mutableStateOf<Muscle?>(neglected.firstOrNull()) }

    AppCard(glow = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SystemLabel("Mapa muscular", Modifier.weight(1f))
            listOf(7 to "7 días", 30 to "30 días").forEach { (d, label) ->
                FilterChip(
                    selected = days == d, onClick = { days = d }, label = { Text(label, fontSize = 12.sp) },
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        BodyMap(levels, selected, onSelect = { selected = it }, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(8.dp))
        BodyMapLegend()

        if (neglected.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "⚠️ Sin entrenar en $days días: " + neglected.joinToString { it.label },
                color = Amber, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold,
            )
        } else if (data.logs.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("✓ Has trabajado todos tus músculos objetivo en $days días.", color = Online, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }

        val m = selected
        if (m == null) {
            Spacer(Modifier.height(8.dp))
            Text("Toca un músculo para ver sus series y ejercicios recomendados.", style = MaterialTheme.typography.bodySmall, color = Muted)
        } else {
            Spacer(Modifier.height(12.dp))
            DiamondDivider()
            Spacer(Modifier.height(10.dp))
            val sets = load.getValue(m)
            val target = MuscleLoad.target(m, data.profile, days)
            val level = levels.getValue(m)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.emoji, fontSize = 26.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        when (val d = since[m]) {
                            null -> "Nunca entrenado"
                            0 -> "Entrenado hoy"
                            1 -> "Última vez: ayer"
                            else -> "Última vez: hace $d días"
                        },
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
                Text(level.label.uppercase(), color = level.color().takeIf { level != MuscleLoad.Level.NONE } ?: Muted,
                    fontFamily = Display, fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Row {
                Text("Series efectivas", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Text("${fmtSets(sets)} / ${target.roundToInt()}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            SegmentedBar((sets / target).toFloat().coerceIn(0f, 1f), segments = 10, height = 12.dp, color = if (level == MuscleLoad.Level.NONE) Muted else level.color())
            Text(
                "Cuenta 1 por serie del músculo principal y ½ cuando trabaja como secundario." +
                    if (m !in data.profile.muscles && data.profile.muscles.isNotEmpty()) " No es uno de tus músculos prioritarios: objetivo reducido." else "",
                style = MaterialTheme.typography.labelSmall, color = Muted, modifier = Modifier.padding(top = 4.dp),
            )
            if (level != MuscleLoad.Level.OPTIMAL) {
                val recs = ExerciseCatalog.recommended(m, data.profile.level, data.profile.place, data.profile.excludedExercises).take(3)
                if (recs.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Para ponerte al día:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    recs.forEach { ex ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpenExercise(ex.id) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("◈", color = Cyan)
                            Spacer(Modifier.width(8.dp))
                            Text(ex.name, Modifier.weight(1f))
                            Text(ex.equipment.label, style = MaterialTheme.typography.labelSmall, color = Muted)
                            Text("  ›", color = Cyan)
                        }
                    }
                }
            }
        }
    }
}
