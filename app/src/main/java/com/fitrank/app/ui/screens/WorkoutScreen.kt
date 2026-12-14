package com.fitrank.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.RestTimer
import com.fitrank.app.SessionExercise
import com.fitrank.app.WorkoutResult
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.logic.Gamification
import com.fitrank.app.ui.components.XpBar
import com.fitrank.app.ui.theme.Success
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(vm: AppViewModel, onClose: () -> Unit) {
    val session by vm.session.collectAsStateWithLifecycle()
    val rest by vm.rest.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    var tipFor by remember { mutableStateOf<String?>(null) }

    result?.let {
        ResultDialog(it) { vm.dismissResult(); onClose() }
        return
    }
    val s = session ?: run {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(s.startMillis) {
        while (true) {
            elapsed = (System.currentTimeMillis() - s.startMillis) / 1000
            delay(1000)
        }
    }
    val doneSets = s.exercises.sumOf { e -> e.sets.count { it.done } }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(s.routineName, maxLines = 1, style = MaterialTheme.typography.titleMedium)
                    Text("⏱ ${formatTime(elapsed.toInt())} · $doneSets series", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            navigationIcon = { IconButton(onClick = { confirmCancel = true }) { Icon(Icons.Default.Close, "Cancelar") } },
            actions = {
                Button(onClick = { vm.finishWorkout() }, enabled = doneSets > 0, modifier = Modifier.padding(end = 8.dp)) { Text("Terminar") }
            },
        )
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(s.exercises) { exIndex, ex ->
                ExerciseCard(vm, exIndex, ex, onTip = { tipFor = ex.exerciseId })
            }
            item {
                OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Añadir ejercicio") }
            }
        }
        rest?.let { RestBar(it, onAdd = { vm.addRestTime(it) }, onSkip = vm::skipRest) }
    }

    if (showPicker) ExercisePickerDialog(vm.data.value.profile.place, onDismiss = { showPicker = false }) { vm.addExercise(it.id); showPicker = false }
    if (confirmCancel) AlertDialog(
        onDismissRequest = { confirmCancel = false },
        title = { Text("¿Descartar entreno?") },
        text = { Text("Se perderán las series de esta sesión y no ganarás XP.") },
        confirmButton = { TextButton(onClick = { vm.cancelWorkout(); onClose() }) { Text("Descartar") } },
        dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Seguir entrenando") } },
    )
    tipFor?.let { id ->
        val ex = ExerciseCatalog.get(id)
        if (ex != null) AlertDialog(
            onDismissRequest = { tipFor = null },
            title = { Text(ex.name) },
            text = { Text(ex.howTo + "\n\n" + ex.tips.joinToString("\n") { "• $it" }) },
            confirmButton = { TextButton(onClick = { tipFor = null }) { Text("Entendido") } },
        )
    }
}

@Composable
private fun ExerciseCard(vm: AppViewModel, exIndex: Int, ex: SessionExercise, onTip: () -> Unit) {
    val info = ExerciseCatalog.get(ex.exerciseId) ?: return
    val previous = remember(ex.exerciseId) { vm.previousPerformance(ex.exerciseId) }
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(info.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("${info.muscle.label} · descanso ${ex.restSec}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onTip) { Icon(Icons.Default.Info, "Técnica") }
                IconButton(onClick = { vm.removeExercise(exIndex) }) { Icon(Icons.Default.Delete, "Quitar") }
            }
            if (previous != null) Text("Última vez: $previous", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Serie", Modifier.width(44.dp), style = MaterialTheme.typography.labelSmall)
                Text("Peso (kg)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                Text(if (info.isTimed) "Segundos" else "Reps", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.width(48.dp))
            }
            ex.sets.forEachIndexed { setIndex, set ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp)
                        .background(if (set.done) Success.copy(alpha = 0.12f) else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(8.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${setIndex + 1}", Modifier.width(44.dp).padding(start = 12.dp), fontWeight = FontWeight.Bold)
                    NumberField(
                        value = if (set.weight == 0.0) "" else trimNumber(set.weight),
                        decimal = true,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    ) { txt -> vm.updateSet(exIndex, setIndex, set.reps, txt.replace(',', '.').toDoubleOrNull() ?: 0.0) }
                    NumberField(
                        value = set.reps.toString(),
                        decimal = false,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    ) { txt -> vm.updateSet(exIndex, setIndex, txt.toIntOrNull() ?: 0, set.weight) }
                    FilledIconToggleButton(
                        checked = set.done,
                        onCheckedChange = { vm.toggleSetDone(exIndex, setIndex) },
                        enabled = set.reps > 0,
                        colors = IconButtonDefaults.filledIconToggleButtonColors(checkedContainerColor = Success),
                    ) { Icon(Icons.Default.Check, "Hecha") }
                }
            }
            Row {
                TextButton(onClick = { vm.addSet(exIndex) }) { Text("+ Serie") }
                if (ex.sets.isNotEmpty()) TextButton(onClick = { vm.removeSet(exIndex) }) { Text("− Serie") }
            }
        }
    }
}

/** Campo numérico que mantiene su propio texto mientras se escribe (para permitir "62." o vacío). */
@Composable
private fun NumberField(value: String, decimal: Boolean, modifier: Modifier, onValue: (String) -> Unit) {
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        val parsed = text.replace(',', '.').toDoubleOrNull() ?: 0.0
        val incoming = value.toDoubleOrNull() ?: 0.0
        if (parsed != incoming) text = value
    }
    OutlinedTextField(
        value = text,
        onValueChange = { new ->
            val filtered = new.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }.take(6)
            text = filtered
            onValue(filtered)
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier.height(52.dp),
    )
}

@Composable
private fun RestBar(rest: RestTimer, onAdd: (Int) -> Unit, onSkip: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, tonalElevation = 4.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Descanso", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(formatTime(rest.remainingSec), fontSize = 32.sp, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { rest.remainingSec.toFloat() / rest.totalSec },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onAdd(-15) }) { Text("−15s") }
                OutlinedButton(onClick = { onAdd(15) }) { Text("+15s") }
                Spacer(Modifier.weight(1f))
                Button(onClick = onSkip) { Text("Saltar") }
            }
        }
    }
}

@Composable
private fun ResultDialog(result: WorkoutResult, onDismiss: () -> Unit) {
    val levelUp = result.after.level > result.before.level
    val rankUp = result.after.rank != result.before.rank
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0A1630),
        title = {
            Column {
                com.fitrank.app.ui.components.SystemLabel("◈ Notificación del sistema", color = com.fitrank.app.ui.theme.Cyan, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(8.dp))
                Text(if (levelUp) "¡HAS SUBIDO DE NIVEL!\nNIVEL ${result.after.level}" else "MISIÓN COMPLETADA", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (rankUp) com.fitrank.app.ui.components.RankEmblem(result.after.rank, 110.dp, Modifier.align(Alignment.CenterHorizontally))
                if (rankUp) Text("¡Nuevo rango: ${result.after.rank.label} · Título: ${result.after.rank.title}", color = result.after.rank.color, fontWeight = FontWeight.Bold)
                result.breakdown.lines.forEach { (label, xp) ->
                    Row { Text(label, Modifier.weight(1f)); Text("+$xp XP", fontWeight = FontWeight.Bold) }
                }
                HorizontalDivider()
                Row { Text("Total", Modifier.weight(1f), fontWeight = FontWeight.Bold); Text("+${result.breakdown.total} XP", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
                if (result.breakdown.newRecords.isNotEmpty()) Text("📈 Récords: " + result.breakdown.newRecords.joinToString(), color = MaterialTheme.colorScheme.secondary)
                result.newAchievements.forEach { id ->
                    Gamification.achievements.firstOrNull { it.id == id }?.let { Text("🏅 Logro desbloqueado: ${it.emoji} ${it.title}") }
                }
                Spacer(Modifier.height(4.dp))
                XpBar(result.after)
            }
        },
        confirmButton = { com.fitrank.app.ui.components.SystemButton("Aceptar", onDismiss) },
    )
}

fun formatTime(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

fun trimNumber(d: Double): String = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
