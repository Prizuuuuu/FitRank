package com.fitrank.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.data.DAY_SHORT
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Goal
import com.fitrank.app.data.Level
import com.fitrank.app.data.UserProfile
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.localDate
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.DayChips
import com.fitrank.app.ui.components.MuscleChips
import com.fitrank.app.ui.components.SectionTitle
import com.fitrank.app.ui.components.StatBox
import com.fitrank.app.ui.components.XpBar
import java.time.LocalDate
import kotlin.math.roundToInt

/** Perfil: estadísticas completas, nivel, ranking y ajustes de datos personales. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(vm: AppViewModel, onBack: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("◈ PERFIL") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") } },
        )
        TabRow(selectedTabIndex = tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("ESTADÍSTICAS", letterSpacing = 1.5.sp) })
            Tab(tab == 1, { tab = 1 }, text = { Text("AJUSTES", letterSpacing = 1.5.sp) })
        }
        if (tab == 0) ProfileStats(vm) else ProfileSettings(vm, data.profile)
    }
}

@Composable
private fun ProfileStats(vm: AppViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val p = data.profile
    val info = Gamification.levelInfo(data.xp)
    val league = Gamification.weeklyLeague(data, today, p.name)
    val position = league.indexOfFirst { it.isUser } + 1
    val allSets = data.logs.flatMap { it.sets }
    val volume = allSets.sumOf { it.reps * it.weight }
    val totalMinutes = data.logs.sumOf { it.durationSec } / 60
    val records = data.logs.sumOf { it.newRecords.size }
    val streak = Gamification.weeklyStreak(data.logs, p.trainingDays.size, today)
    val favMuscle = allSets.mapNotNull { ExerciseCatalog.get(it.exerciseId)?.muscle }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    val favExercise = allSets.groupingBy { it.exerciseId }.eachCount().maxByOrNull { it.value }?.key?.let { ExerciseCatalog.get(it)?.name }
    val firstDate = data.logs.minOfOrNull { it.dateMillis }?.let { data.logs.first { l -> l.dateMillis == it }.localDate() }
    val bests = Gamification.personalBests(data.logs).entries.sortedByDescending { it.value }.take(5)

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.fitrank.app.ui.components.RankEmblem(info.rank, 72.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Nivel ${info.level} · ${info.rank.label}", color = info.rank.color, fontWeight = FontWeight.Bold)
                    Text("🏛 ${info.rank.title} · ${p.goal.playerClass}", style = MaterialTheme.typography.bodySmall, color = com.fitrank.app.ui.theme.Cyan)
                    Text("${p.goal.label} · ${p.level.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            XpBar(info)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatBox("${data.xp}", "XP total")
                StatBox("#$position/${league.size}", "liga semanal")
                StatBox("${data.unlockedAchievements.size}/${Gamification.achievements.size}", "logros")
            }
        }

        SectionTitle("Estadísticas")
        AppCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatBox("${data.logs.size}", "entrenos")
                StatBox("${allSets.size}", "series")
                StatBox("${allSets.sumOf { it.reps }}", "reps")
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatBox("${"%.1f".format(volume / 1000)} t", "volumen total")
                StatBox("${totalMinutes / 60}h ${totalMinutes % 60}m", "tiempo")
                StatBox("$records", "récords")
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatBox("🔥 $streak", "racha (sem.)")
                StatBox("${Gamification.workoutsThisWeek(data.logs, today)}/${p.trainingDays.size}", "esta semana")
                StatBox(if (data.logs.isEmpty()) "—" else "${data.logs.sumOf { it.durationSec } / data.logs.size / 60} min", "media/entreno")
            }
        }
        AppCard {
            InfoRow("Músculo más entrenado", favMuscle?.let { "${it.emoji} ${it.label}" } ?: "—")
            InfoRow("Ejercicio favorito", favExercise ?: "—")
            InfoRow("Entrenando desde", firstDate?.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", com.fitrank.app.data.ES)) ?: "—")
            InfoRow("Lugar", "${p.place.emoji} ${p.place.label}")
            InfoRow("División", p.split.label)
            InfoRow("Días de entreno", p.trainingDays.sorted().joinToString(" ") { DAY_SHORT[it - 1] })
            InfoRow("Músculos objetivo", p.muscles.joinToString { it.label })
        }

        if (p.bodyWeightKg != null || p.heightCm != null || p.age != null) {
            SectionTitle("Datos corporales")
            AppCard {
                p.age?.let { InfoRow("Edad", "$it años") }
                p.bodyWeightKg?.let { InfoRow("Peso", "$it kg") }
                p.heightCm?.let { InfoRow("Altura", "$it cm") }
                if (p.bodyWeightKg != null && p.heightCm != null && p.heightCm > 0) {
                    val bmi = p.bodyWeightKg / ((p.heightCm / 100.0) * (p.heightCm / 100.0))
                    InfoRow("IMC", "%.1f".format(bmi))
                }
                if (p.bodyWeightKg != null && p.bodyWeightKg > 0) {
                    InfoRow("Proteína recomendada", "${(p.bodyWeightKg * 1.6).roundToInt()}-${(p.bodyWeightKg * 2.2).roundToInt()} g/día")
                }
            }
        }

        if (bests.isNotEmpty()) {
            SectionTitle("Mejores marcas (1RM estimado)")
            AppCard {
                bests.forEach { (id, v) ->
                    val ex = ExerciseCatalog.get(id)
                    val bodyweight = ex?.equipment == com.fitrank.app.data.Equipment.PESO_CORPORAL && allSets.filter { it.exerciseId == id }.all { it.weight == 0.0 }
                    InfoRow(ex?.name ?: id, if (bodyweight) "${v.roundToInt()} reps" else "${"%.1f".format(v)} kg")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, Modifier.weight(1f), fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

@Composable
private fun ProfileSettings(vm: AppViewModel, current: UserProfile) {
    var p by remember(current) { mutableStateOf(current) }
    var age by remember(current) { mutableStateOf(current.age?.toString() ?: "") }
    var weight by remember(current) { mutableStateOf(current.bodyWeightKg?.let { trimNumber(it) } ?: "") }
    var height by remember(current) { mutableStateOf(current.heightCm?.toString() ?: "") }
    var askRegen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    fun build() = p.copy(
        name = p.name.trim().ifBlank { current.name },
        age = age.toIntOrNull()?.takeIf { it in 10..100 },
        bodyWeightKg = weight.replace(',', '.').toDoubleOrNull()?.takeIf { it in 20.0..400.0 },
        heightCm = height.toIntOrNull()?.takeIf { it in 100..250 },
    )

    val planChanged = p.place != current.place || p.split != current.split || p.muscles != current.muscles || p.trainingDays != current.trainingDays || p.goal != current.goal || p.level != current.level

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Datos personales")
        OutlinedTextField(p.name, { p = p.copy(name = it.take(20)); saved = false }, label = { Text("Nombre o apodo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumField(age, "Edad", Modifier.weight(1f)) { age = it; saved = false }
            NumField(weight, "Peso (kg)", Modifier.weight(1f), decimal = true) { weight = it; saved = false }
            NumField(height, "Altura (cm)", Modifier.weight(1f)) { height = it; saved = false }
        }

        SectionTitle("Entrenamiento")
        Text("Objetivo", fontWeight = FontWeight.Bold)
        Goal.entries.forEach { g ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(p.goal == g, { p = p.copy(goal = g); saved = false })
                Text("${g.label} · ${g.sets}×${g.reps}")
            }
        }
        Text("Experiencia", fontWeight = FontWeight.Bold)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Level.entries.forEachIndexed { i, l ->
                SegmentedButton(p.level == l, { p = p.copy(level = l); saved = false }, SegmentedButtonDefaults.itemShape(i, Level.entries.size)) { Text(l.label, maxLines = 1) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Spacer(Modifier.height(8.dp))
        Text("Dónde entrenas", fontWeight = FontWeight.Bold)
        PlaceSelector(p.place) { p = p.copy(place = it); saved = false }
        Spacer(Modifier.height(8.dp))
        Text("División semanal", fontWeight = FontWeight.Bold)
        SplitSelector(p.split) { p = p.copy(split = it).withSplitMuscles(); saved = false }
        if (p.split == com.fitrank.app.data.SplitType.PERSONALIZADO) {
            Spacer(Modifier.height(8.dp))
            Text("Músculos a trabajar", fontWeight = FontWeight.Bold)
            MuscleChips(p.muscles) { m -> p = p.copy(muscles = if (m in p.muscles) p.muscles - m else p.muscles + m); saved = false }
        }
        Text("Días de entreno", fontWeight = FontWeight.Bold)
        DayChips(p.trainingDays) { d -> p = p.copy(trainingDays = if (d in p.trainingDays) p.trainingDays - d else p.trainingDays + d); saved = false }
        Text(recommendedDays(p.split), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                if (planChanged) askRegen = true else { vm.updateProfile(build(), regenerate = false); saved = true }
            },
            enabled = p.muscles.isNotEmpty() && p.trainingDays.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (saved) "✓ Guardado" else "Guardar cambios") }

        Spacer(Modifier.height(24.dp))
        SectionTitle("Zona peligrosa")
        OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
            Text("Borrar todos mis datos")
        }
        Spacer(Modifier.height(16.dp))
    }

    if (askRegen) AlertDialog(
        onDismissRequest = { askRegen = false },
        title = { Text("Has cambiado tu plan") },
        text = { Text("¿Quieres regenerar tus rutinas con los nuevos músculos, días y objetivo? Si no, solo se guardará el perfil y tus rutinas actuales se mantienen.") },
        confirmButton = { TextButton(onClick = { vm.updateProfile(build(), regenerate = true); askRegen = false; saved = true }) { Text("Regenerar rutinas") } },
        dismissButton = { TextButton(onClick = { vm.updateProfile(build(), regenerate = false); askRegen = false; saved = true }) { Text("Solo guardar") } },
    )
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("¿Borrar todo?") },
        text = { Text("Se eliminarán tu perfil, rutinas, historial, XP y logros. No se puede deshacer.") },
        confirmButton = { TextButton(onClick = { vm.resetAll(); confirmReset = false }) { Text("Borrar", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun NumField(value: String, label: String, modifier: Modifier, decimal: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { s -> onChange(s.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }.take(5)) },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier,
    )
}
