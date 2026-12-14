package com.fitrank.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fitrank.app.data.Exercise
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Muscle

@Composable
fun MuscleFilterRow(selected: Muscle?, onSelect: (Muscle?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("Todos") }) }
        items(Muscle.entries) { m ->
            FilterChip(selected = selected == m, onClick = { onSelect(m) }, label = { Text(m.label) })
        }
    }
}

@Composable
fun ExerciseRow(ex: Exercise, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(ex.name) },
        supportingContent = { Text("${ex.muscle.label} · ${ex.equipment.label} · ${ex.level.label}") },
        leadingContent = { Text(ex.muscle.emoji) },
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
    )
}

/** Diálogo para elegir un ejercicio del catálogo. */
@Composable
fun ExercisePickerDialog(initialMuscle: Muscle? = null, onDismiss: () -> Unit, onPick: (Exercise) -> Unit) {
    var filter by remember { mutableStateOf(initialMuscle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
        title = { Text("Añadir ejercicio") },
        text = {
            Column {
                MuscleFilterRow(filter) { filter = it }
                Spacer(Modifier.height(8.dp))
                val list = if (filter == null) ExerciseCatalog.all else ExerciseCatalog.byMuscle(filter!!)
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(list, key = { it.id }) { ex -> ExerciseRow(ex) { onPick(ex) } }
                }
            }
        },
    )
}
