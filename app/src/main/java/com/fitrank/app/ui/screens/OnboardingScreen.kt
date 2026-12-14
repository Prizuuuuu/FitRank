package com.fitrank.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitrank.app.data.Goal
import com.fitrank.app.data.Level
import com.fitrank.app.data.Muscle
import com.fitrank.app.data.UserProfile
import com.fitrank.app.ui.components.DayChips
import com.fitrank.app.ui.components.MuscleChips

/** Asistente inicial: nombre, objetivo, nivel, músculos y días. Genera las rutinas al terminar. */
@Composable
fun OnboardingScreen(onDone: (UserProfile) -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    var profile by remember { mutableStateOf(UserProfile()) }

    Scaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent) { padding ->
        Column(
            Modifier.padding(padding).padding(24.dp).fillMaxSize(),
        ) {
            LinearProgressIndicator(progress = { (step + 1) / 3f }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                when (step) {
                    0 -> ProfileStep(profile) { profile = it }
                    1 -> {
                        Title("¿Qué músculos quieres trabajar?", "Elige los grupos en los que quieres centrarte. Puedes cambiarlo luego.")
                        TextButton(onClick = { profile = profile.copy(muscles = Muscle.entries.toSet()) }) { Text("Cuerpo completo (todos)") }
                        MuscleChips(profile.muscles) { m ->
                            profile = profile.copy(muscles = if (m in profile.muscles) profile.muscles - m else profile.muscles + m)
                        }
                    }
                    2 -> {
                        Title("¿Qué días vas a entrenar?", "Recomendado: 3-5 días con descanso entre medias. Repartiremos los músculos para que cada uno se trabaje ~2 veces por semana.")
                        DayChips(profile.trainingDays) { d ->
                            profile = profile.copy(trainingDays = if (d in profile.trainingDays) profile.trainingDays - d else profile.trainingDays + d)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("${profile.trainingDays.size} días por semana", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            val canContinue = when (step) {
                0 -> profile.name.isNotBlank()
                1 -> profile.muscles.isNotEmpty()
                else -> profile.trainingDays.isNotEmpty()
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 0) OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f)) { Text("Atrás") }
                com.fitrank.app.ui.components.SystemButton(
                    if (step < 2) "Siguiente" else "Despertar",
                    { if (step < 2) step++ else onDone(profile) },
                    Modifier.weight(1f),
                    enabled = canContinue,
                )
            }
        }
    }
}

@Composable
private fun Title(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(16.dp))
}

@Composable
fun ProfileStep(profile: UserProfile, onChange: (UserProfile) -> Unit) {
    com.fitrank.app.ui.components.SystemLabel("● Sistema en línea", color = com.fitrank.app.ui.theme.Online, style = MaterialTheme.typography.labelSmall)
    Spacer(Modifier.height(8.dp))
    Text("BIENVENIDO,\nJUGADOR", style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(8.dp))
    Text("[!] Has sido elegido para entrenar. Completa misiones diarias, gana XP, sube de nivel y desbloquea nuevos rangos.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(24.dp))
    OutlinedTextField(
        value = profile.name,
        onValueChange = { onChange(profile.copy(name = it.take(20))) },
        label = { Text("Tu nombre o apodo") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(20.dp))
    Text("Objetivo", fontWeight = FontWeight.Bold)
    Goal.entries.forEach { g ->
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            RadioButton(selected = profile.goal == g, onClick = { onChange(profile.copy(goal = g)) })
            Column {
                Text(g.label)
                Text("${g.description} · ${g.sets}×${g.reps}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text("Experiencia", fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        Level.entries.forEachIndexed { i, l ->
            SegmentedButton(
                selected = profile.level == l,
                onClick = { onChange(profile.copy(level = l)) },
                shape = SegmentedButtonDefaults.itemShape(i, Level.entries.size),
            ) { Text(l.label, maxLines = 1) }
        }
    }
}
