package com.fitrank.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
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
import com.fitrank.app.data.excludedExercises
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
        var shareProfile by remember { mutableStateOf(false) }
        TopAppBar(
            title = { Text("◈ PERFIL") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") } },
            actions = { IconButton(onClick = { shareProfile = true }) { Icon(Icons.Default.Share, "Compartir ficha") } },
        )
        if (shareProfile) com.fitrank.app.share.ShareCardDialog(com.fitrank.app.share.ShareCard.Profile, vm.data.value) { shareProfile = false }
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
                    Text("🏛 ${com.fitrank.app.logic.Titles.active(data)} · ${p.goal.playerClass}", style = MaterialTheme.typography.bodySmall, color = com.fitrank.app.ui.theme.Cyan)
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

        TitlesSection(data, onSelect = { vm.setActiveTitle(it) })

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

        SectionTitle("Cuerpo y meta de peso")
        WeightGoalCard(vm)
        if (p.health.isNotEmpty() || p.healthNotes.isNotBlank()) {
            SectionTitle("Salud")
            AppCard {
                p.health.forEach { c ->
                    Text("${c.emoji} ${c.label}", fontWeight = FontWeight.Bold, color = com.fitrank.app.ui.theme.Ice)
                    Text(c.advice, style = MaterialTheme.typography.bodySmall, color = com.fitrank.app.ui.theme.Muted)
                    Spacer(Modifier.height(8.dp))
                }
                if (p.healthNotes.isNotBlank()) InfoRow("Notas", p.healthNotes)
                if (p.health.isNotEmpty()) Text("◈ ${p.excludedExercises.size} ejercicios de riesgo excluidos de tus rutinas", color = com.fitrank.app.ui.theme.Cyan, style = MaterialTheme.typography.bodySmall)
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
    var p by remember { mutableStateOf(current) }
    var askRegen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    fun build() = p.copy(
        name = p.name.trim().ifBlank { current.name },
        age = p.age?.takeIf { it in AGE_RANGE } ?: current.age,
        bodyWeightKg = p.bodyWeightKg?.takeIf { it in WEIGHT_RANGE } ?: current.bodyWeightKg,
        targetWeightKg = p.targetWeightKg?.takeIf { it in WEIGHT_RANGE } ?: current.targetWeightKg,
        heightCm = p.heightCm?.takeIf { it in HEIGHT_RANGE } ?: current.heightCm,
    )

    val planChanged = p.health != current.health || p.place != current.place || p.split != current.split || p.muscles != current.muscles || p.trainingDays != current.trainingDays || p.goal != current.goal || p.level != current.level

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Datos personales")
        OutlinedTextField(p.name, { p = p.copy(name = it.take(20)); saved = false }, label = { Text("Nombre o apodo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Sexo", fontWeight = FontWeight.Bold)
        SexSelector(p.sex) { p = p.copy(sex = it); saved = false }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberInput("Edad", p.age, { p = p.copy(age = it?.toInt()); saved = false }, Modifier.weight(1f), suffix = "años")
            NumberInput("Estatura", p.heightCm, { p = p.copy(heightCm = it?.toInt()); saved = false }, Modifier.weight(1f), suffix = "cm")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberInput("Peso", p.bodyWeightKg, { p = p.copy(bodyWeightKg = it); saved = false }, Modifier.weight(1f), decimal = true, suffix = "kg")
            NumberInput("Meta de peso", p.targetWeightKg, { p = p.copy(targetWeightKg = it); saved = false }, Modifier.weight(1f), decimal = true, suffix = "kg")
        }
        BodySummary(p)

        SectionTitle("Salud")
        HealthSelector(p) { p = it; saved = false }

        SectionTitle("Entrenamiento")
        Text("Objetivo", fontWeight = FontWeight.Bold)
        GoalSelector(p) { p = it; saved = false }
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
        SectionTitle("Sonido y vibración")
        val appData by vm.data.collectAsStateWithLifecycle()
        SettingSwitch("🔊", "Sonidos", "Efectos al completar misiones, logros y subir de nivel", appData.soundEnabled) { vm.setSoundEnabled(it) }
        SettingSwitch("📳", "Vibración", "Vibra con los pop-ups y al terminar el descanso", appData.vibrationEnabled) { vm.setVibrationEnabled(it) }

        Spacer(Modifier.height(16.dp))
        NotificationSettingsSection(vm)

        Spacer(Modifier.height(16.dp))
        HealthConnectSection(vm)

        Spacer(Modifier.height(16.dp))
        BackupSection(vm)

        Spacer(Modifier.height(16.dp))
        SectionTitle("Zona peligrosa")
        OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
            Text("Borrar todos mis datos")
        }
        Spacer(Modifier.height(16.dp))
        AboutSection()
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


/** Tarjeta de peso: actual, meta, progreso y botón para registrar el peso de hoy. */
@Composable
fun WeightGoalCard(vm: AppViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    val p = data.profile
    var showDialog by remember { mutableStateOf(false) }
    val start = data.weightLog.firstOrNull()?.kg ?: p.bodyWeightKg
    val current = p.bodyWeightKg
    val target = p.targetWeightKg
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            StatBox(current?.let { trimNumber(it) } ?: "—", "kg actual")
            StatBox(target?.let { trimNumber(it) } ?: "—", "kg meta")
            StatBox(bmi(current, p.heightCm)?.let { "%.1f".format(it) } ?: "—", "IMC")
        }
        if (start != null && current != null && target != null && kotlin.math.abs(start - target) > 0.01) {
            val progress = ((start - current) / (start - target)).toFloat().coerceIn(0f, 1f)
            Spacer(Modifier.height(12.dp))
            Row {
                com.fitrank.app.ui.components.SystemLabel("Progreso de meta", Modifier.weight(1f), color = com.fitrank.app.ui.theme.Ice)
                Text("${(progress * 100).roundToInt()}%", color = com.fitrank.app.ui.theme.Cyan, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            com.fitrank.app.ui.components.SegmentedBar(progress, color = com.fitrank.app.ui.theme.Online)
            val left = target - current
            Spacer(Modifier.height(6.dp))
            Text(
                if (progress >= 1f) "🎯 ¡Meta alcanzada!" else "Te faltan ${trimNumber(kotlin.math.abs((left * 10).roundToInt() / 10.0))} kg (empezaste en ${trimNumber(start)} kg)",
                style = MaterialTheme.typography.bodySmall, color = com.fitrank.app.ui.theme.Muted,
            )
        }
        p.sex?.let { InfoRow("Sexo", it.label) }
        p.age?.let { InfoRow("Edad", "$it años") }
        p.heightCm?.let { InfoRow("Estatura", "$it cm") }
        if (current != null) InfoRow("Proteína recomendada", "${(current * 1.6).roundToInt()}-${(current * 2.2).roundToInt()} g/día")
        Spacer(Modifier.height(10.dp))
        com.fitrank.app.ui.components.SystemButton("Registrar peso de hoy", { showDialog = true }, Modifier.fillMaxWidth(), icon = "⚖️")
    }
    if (showDialog) {
        var value by remember { mutableStateOf<Double?>(current) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Registrar peso") },
            text = { NumberInput("Peso de hoy", current, { value = it }, Modifier.fillMaxWidth(), decimal = true, suffix = "kg") },
            confirmButton = {
                TextButton(enabled = value != null && value!! in WEIGHT_RANGE, onClick = { vm.logWeight(value!!); showDialog = false }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancelar") } },
        )
    }
}


@Composable
internal fun SettingSwitch(icon: String, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 22.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}


/** Títulos ganados (elige cuál mostrar) y los que faltan por conseguir en eventos. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TitlesSection(data: com.fitrank.app.data.AppData, onSelect: (String?) -> Unit) {
    val available = com.fitrank.app.logic.Titles.available(data)
    val active = com.fitrank.app.logic.Titles.active(data)
    val rankTitle = Gamification.levelInfo(data.xp).rank.title
    val locked = com.fitrank.app.logic.WeeklyEvent.entries.filter { it.title !in data.eventTitles }
    SectionTitle("Títulos")
    AppCard {
        Text("Elige el título que aparece junto a tu nombre.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            available.forEach { t ->
                FilterChip(
                    selected = t.name == active,
                    onClick = { onSelect(if (t.name == rankTitle) null else t.name) },
                    label = { Text(t.name) },
                )
            }
        }
        if (locked.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Por conseguir en eventos semanales:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            locked.forEach { e ->
                Text("🔒 ${e.title} · ${e.emoji} ${e.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
