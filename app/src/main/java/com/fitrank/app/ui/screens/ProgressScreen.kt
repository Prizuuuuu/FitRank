package com.fitrank.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.formatKg
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.localDate
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.BarChart
import com.fitrank.app.ui.components.LineChart
import com.fitrank.app.ui.components.StatBox
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(vm: AppViewModel, onOpenExercise: (String) -> Unit = {}) {
    val data by vm.data.collectAsStateWithLifecycle()
    val logs = data.logs.sortedBy { it.dateMillis }
    val fmt = DateTimeFormatter.ofPattern("d/M")
    val trainedExercises = logs.flatMap { it.sets }.map { it.exerciseId }.distinct()
    var selected by remember(trainedExercises) { mutableStateOf(trainedExercises.firstOrNull()) }
    var menuOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("◈ PROGRESO") })
        if (logs.isEmpty()) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Text("Aún no hay entrenos registrados. ¡Completa el primero para ver tu progreso!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                MuscleMapSection(data, onOpenExercise)
            }
            return
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { MuscleMapSection(data, onOpenExercise) }
            item {
                val volume = logs.flatMap { it.sets }.sumOf { it.reps * it.weight }
                AppCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatBox("${logs.size}", "entrenos")
                        StatBox("${logs.sumOf { it.sets.size }}", "series")
                        StatBox("${(volume / 1000).roundToInt()} t", "volumen")
                    }
                }
            }
            item {
                // Volumen de las últimas 8 semanas
                val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weeks = (7 downTo 0).map { monday.minusWeeks(it.toLong()) }
                val values = weeks.map { w ->
                    logs.filter { Gamification.weekKey(it.localDate()) == Gamification.weekKey(w) }
                        .flatMap { it.sets }.sumOf { it.reps * it.weight }.toFloat()
                }
                AppCard {
                    Text("Volumen semanal (kg)", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    BarChart(values, weeks.map { it.format(fmt) }, MaterialTheme.colorScheme.primary)
                }
            }
            item {
                AppCard {
                    Text("Evolución de fuerza (1RM estimado)", fontWeight = FontWeight.Bold)
                    Box {
                        TextButton(onClick = { menuOpen = true }) { Text((selected?.let { ExerciseCatalog.get(it)?.name } ?: "Elegir ejercicio") + " ▾") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            trainedExercises.forEach { id ->
                                DropdownMenuItem(text = { Text(ExerciseCatalog.get(id)?.name ?: id) }, onClick = { selected = id; menuOpen = false })
                            }
                        }
                    }
                    selected?.let { id ->
                        val points = logs.mapNotNull { l ->
                            l.sets.filter { it.exerciseId == id }.maxOfOrNull { Gamification.estimated1RM(it) }?.let { l.localDate() to it }
                        }
                        LineChart(points.map { it.second.toFloat() }, points.map { it.first.format(fmt) }, MaterialTheme.colorScheme.secondary, unit = " kg")
                    }
                }
            }
            if (data.weightLog.size >= 2) item {
                AppCard {
                    Text("Peso corporal (kg)", fontWeight = FontWeight.Bold)
                    data.profile.targetWeightKg?.let { Text("Meta: ${formatKg(it)}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                    val entries = data.weightLog.sortedBy { it.dateMillis }
                    LineChart(
                        entries.map { it.kg.toFloat() },
                        entries.map { java.time.Instant.ofEpochMilli(it.dateMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().format(fmt) },
                        com.fitrank.app.ui.theme.Online, unit = " kg",
                    )
                }
            }
            item { Text("Historial", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(logs.reversed(), key = { it.id }) { log ->
                AppCard {
                    Row {
                        Text(log.routineName, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text("+${log.xpEarned} XP", color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        "${log.localDate().format(DateTimeFormatter.ofPattern("EEEE d MMM", com.fitrank.app.data.ES))} · ${log.durationSec / 60} min · ${log.sets.size} series",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    log.sets.groupBy { it.exerciseId }.forEach { (id, sets) ->
                        Text("• ${ExerciseCatalog.get(id)?.name ?: id}: " + sets.joinToString { "${formatKg(it.weight)}×${it.reps}" }, style = MaterialTheme.typography.bodySmall)
                    }
                    if (log.newRecords.isNotEmpty()) Text("📈 Récords: ${log.newRecords.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}
