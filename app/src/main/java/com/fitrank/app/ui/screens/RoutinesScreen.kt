package com.fitrank.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.data.dayName
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Routine
import com.fitrank.app.data.RoutineExercise
import com.fitrank.app.newRoutineExercise
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.DayChips
import com.fitrank.app.ui.components.Stepper
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(vm: AppViewModel, onEdit: (String) -> Unit, onStart: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    var confirmRegen by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Routine?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Mis rutinas", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = { confirmRegen = true }) { Icon(Icons.Default.Refresh, "Regenerar plan") }
                IconButton(onClick = { onEdit("new") }) { Icon(Icons.Default.Add, "Nueva rutina") }
            },
        )
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (data.routines.isEmpty()) item {
                Text("No tienes rutinas. Crea una con + o genera un plan con ⟳.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(data.routines.sortedBy { it.days.minOrNull() ?: 8 }, key = { it.id }) { r ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (r.days.isEmpty()) "Sin día asignado" else r.days.sorted().joinToString(" · ") { dayName(it) },
                                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        IconButton(onClick = { onEdit(r.id) }) { Icon(Icons.Default.Edit, "Editar") }
                        IconButton(onClick = { toDelete = r }) { Icon(Icons.Default.Delete, "Borrar") }
                    }
                    Spacer(Modifier.height(4.dp))
                    r.exercises.forEach { e ->
                        val ex = ExerciseCatalog.get(e.exerciseId)
                        Text("• ${ex?.name ?: e.exerciseId}  ${e.sets}×${e.reps}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.startWorkout(r); onStart() }, enabled = r.exercises.isNotEmpty()) {
                        Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text("Empezar")
                    }
                }
            }
        }
    }

    if (confirmRegen) AlertDialog(
        onDismissRequest = { confirmRegen = false },
        title = { Text("¿Regenerar el plan?") },
        text = { Text("Se crearán rutinas nuevas según tus músculos y días del perfil. Las rutinas actuales se reemplazarán (tu historial se mantiene).") },
        confirmButton = { TextButton(onClick = { vm.updateProfile(data.profile, regenerate = true); confirmRegen = false }) { Text("Regenerar") } },
        dismissButton = { TextButton(onClick = { confirmRegen = false }) { Text("Cancelar") } },
    )
    toDelete?.let { r ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("¿Borrar \"${r.name}\"?") },
            confirmButton = { TextButton(onClick = { vm.deleteRoutine(r.id); toDelete = null }) { Text("Borrar") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(vm: AppViewModel, routineId: String, onBack: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val original = remember(routineId) { data.routines.firstOrNull { it.id == routineId } }
    var name by remember { mutableStateOf(original?.name ?: "Nueva rutina") }
    var days by remember { mutableStateOf(original?.days ?: emptySet()) }
    var exercises by remember { mutableStateOf(original?.exercises ?: emptyList()) }
    var showPicker by remember { mutableStateOf(false) }

    fun edit(i: Int, f: (RoutineExercise) -> RoutineExercise) { exercises = exercises.mapIndexed { j, e -> if (i == j) f(e) else e } }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (original == null) "Nueva rutina" else "Editar rutina") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") } },
            actions = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        vm.saveRoutine(Routine(original?.id ?: UUID.randomUUID().toString(), name.trim(), days, exercises))
                        onBack()
                    },
                ) { Text("Guardar") }
            },
        )
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Text("Días", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                DayChips(days) { d -> days = if (d in days) days - d else days + d }
            }
            itemsIndexed(exercises) { i, e ->
                val ex = ExerciseCatalog.get(e.exerciseId)
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ex?.name ?: e.exerciseId, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { if (i > 0) exercises = exercises.toMutableList().apply { add(i - 1, removeAt(i)) } }) { Icon(Icons.Default.ArrowUpward, "Subir") }
                        IconButton(onClick = { if (i < exercises.lastIndex) exercises = exercises.toMutableList().apply { add(i + 1, removeAt(i)) } }) { Icon(Icons.Default.ArrowDownward, "Bajar") }
                        IconButton(onClick = { exercises = exercises.filterIndexed { j, _ -> j != i } }) { Icon(Icons.Default.Delete, "Quitar") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Stepper("Series", e.sets, { v -> edit(i) { it.copy(sets = v) } }, max = 10)
                        Stepper("Reps", e.reps, { v -> edit(i) { it.copy(reps = v) } }, max = 100)
                        Stepper("Descanso", e.restSec, { v -> edit(i) { it.copy(restSec = v) } }, min = 15, max = 600, step = 15, suffix = "s")
                    }
                }
            }
            item {
                OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Añadir ejercicio") }
            }
        }
    }
    if (showPicker) ExercisePickerDialog(onDismiss = { showPicker = false }) {
        exercises = exercises + newRoutineExercise(it.id, data.profile)
        showPicker = false
    }
}
