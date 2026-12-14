package com.fitrank.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Muscle
import com.fitrank.app.data.TrainingPlace
import com.fitrank.app.data.Tips
import com.fitrank.app.formatKg
import com.fitrank.app.logic.Gamification
import com.fitrank.app.ui.components.AppCard

/** Biblioteca de ejercicios + consejos y trucos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(place: TrainingPlace = TrainingPlace.GIMNASIO, onOpenExercise: (String) -> Unit) {
    var onlyAvailable by remember { mutableStateOf(true) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf<Muscle?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("◈ ARCHIVO") })
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("EJERCICIOS", letterSpacing = 1.5.sp) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("CONSEJOS", letterSpacing = 1.5.sp) })
        }
        if (tab == 0) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                PlaceToggle(place, onlyAvailable) { onlyAvailable = it }
                MuscleFilterRow(filter) { filter = it }
            }
            val list = filteredExercises(filter, if (onlyAvailable) place else null)
            LazyColumn {
                items(list, key = { it.id }) { ex -> ExerciseRow(ex) { onOpenExercise(ex.id) } }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Tips.all.groupBy { it.category }.forEach { (cat, tips) ->
                    item { Text(cat, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
                    items(tips) { t ->
                        AppCard {
                            Text(t.title, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(t.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(vm: AppViewModel, exerciseId: String, onBack: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val ex = ExerciseCatalog.get(exerciseId)
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(ex?.name ?: "Ejercicio") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") } },
        )
        if (ex == null) return
        val best = Gamification.personalBests(data.logs)[ex.id]
        val history = data.logs.flatMap { l -> l.sets.filter { it.exerciseId == ex.id } }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppCard {
                Text("${ex.muscle.emoji} ${ex.muscle.label}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (ex.secondary.isNotEmpty()) Text("Secundarios: " + ex.secondary.joinToString { it.label }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${ex.equipment.label} · ${ex.level.label} · ${if (ex.compound) "Compuesto" else "Aislamiento"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppCard {
                Text("Cómo se hace", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(ex.howTo)
            }
            AppCard {
                Text("💡 Consejos", fontWeight = FontWeight.Bold)
                ex.tips.forEach { Text("• $it", Modifier.padding(top = 4.dp)) }
            }
            // Qué toca la próxima vez (con las series/reps de tu rutina, o las de tu objetivo).
            val planned = data.routines.flatMap { it.exercises }.firstOrNull { it.exerciseId == ex.id }
            val target = com.fitrank.app.logic.Progression.suggest(
                ex, planned?.reps ?: data.profile.goal.reps, planned?.sets ?: data.profile.goal.sets, data.logs, data.profile,
            )
            AppCard {
                Text("🎯 Próxima sesión", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                com.fitrank.app.ui.components.ProgressTargetBanner(target)
            }
            if (history.isNotEmpty()) AppCard {
                Text("📈 Tus datos", fontWeight = FontWeight.Bold)
                Text("Series registradas: ${history.size}")
                Text("Peso máximo: ${formatKg(history.maxOf { it.weight })}")
                if (best != null) Text("1RM estimado: ${formatKg(Math.round(best * 10) / 10.0)}")
                val top = history.maxByOrNull { Gamification.estimated1RM(it) }
                if (top != null) {
                    var share by remember { mutableStateOf(false) }
                    Spacer(Modifier.height(8.dp))
                    com.fitrank.app.share.ShareButton("Compartir mi récord") { share = true }
                    if (share) com.fitrank.app.share.ShareCardDialog(
                        com.fitrank.app.share.ShareCard.Record(ex.name, top.weight, top.reps, Gamification.estimated1RM(top)), data,
                    ) { share = false }
                }
            }
        }
    }
}
