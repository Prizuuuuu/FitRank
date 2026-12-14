package com.fitrank.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.data.ExerciseCatalog
import com.fitrank.app.data.Tips
import com.fitrank.app.data.dayName
import com.fitrank.app.logic.Gamification
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.StatBox
import com.fitrank.app.ui.components.XpBar
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppViewModel, onOpenWorkout: () -> Unit, onOpenProfile: () -> Unit, onOpenRanking: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val info = Gamification.levelInfo(data.xp)
    val todayRoutines = data.routines.filter { today.dayOfWeek.value in it.days }
    val nextRoutine = data.routines
        .flatMap { r -> r.days.map { d -> d to r } }
        .minByOrNull { (d, _) -> (d - today.dayOfWeek.value + 7) % 7 }
    val target = data.profile.trainingDays.size
    val doneThisWeek = Gamification.workoutsThisWeek(data.logs, today)
    val streak = Gamification.weeklyStreak(data.logs, target, today)
    val tip = Tips.ofTheDay(today.toEpochDay())

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Hola, ${data.profile.name} 👋", fontWeight = FontWeight.Bold) },
            actions = { IconButton(onClick = onOpenProfile) { Icon(Icons.Default.Person, "Perfil") } },
        )
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // ---- Nivel y rango ----
            AppCard(Modifier) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(info.rank.emoji, fontSize = 40.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Nivel ${info.level}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Rango ${info.rank.label} · ${data.xp} XP total", color = info.rank.color)
                    }
                    TextButton(onClick = onOpenRanking) { Text("Ranking") }
                }
                Spacer(Modifier.height(12.dp))
                XpBar(info)
            }

            // ---- Semana ----
            AppCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    StatBox("$doneThisWeek/$target", "días esta semana")
                    StatBox("🔥 $streak", "semanas de racha")
                    StatBox("${data.logs.size}", "entrenos")
                }
            }

            // ---- Entreno de hoy ----
            if (session != null) {
                AppCard {
                    Text("Tienes un entreno en curso", fontWeight = FontWeight.Bold)
                    Text(session!!.routineName, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onOpenWorkout) { Text("Continuar") }
                }
            } else {
                val shown = todayRoutines.ifEmpty { listOfNotNull(nextRoutine?.second) }
                AppCard {
                    Text(
                        if (todayRoutines.isNotEmpty()) "🏋️ Hoy toca" else if (nextRoutine != null) "😴 Hoy descanso · Próximo: ${dayName(nextRoutine.first)}" else "Sin rutinas",
                        fontWeight = FontWeight.Bold,
                    )
                    shown.forEach { r ->
                        Spacer(Modifier.height(8.dp))
                        Text(r.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            r.exercises.mapNotNull { ExerciseCatalog.get(it.exerciseId)?.name }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { vm.startWorkout(r); onOpenWorkout() }) {
                            Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text("Empezar")
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { vm.startEmptyWorkout(); onOpenWorkout() }) { Text("+ Entreno libre") }
                }
            }

            // ---- Consejo del día ----
            AppCard {
                Text("💡 Consejo del día · ${tip.category}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(4.dp))
                Text(tip.title, fontWeight = FontWeight.Bold)
                Text(tip.text, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
