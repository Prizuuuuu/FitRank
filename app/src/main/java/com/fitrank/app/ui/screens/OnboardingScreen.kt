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
import com.fitrank.app.data.SplitType
import com.fitrank.app.data.TrainingPlace
import com.fitrank.app.ui.theme.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import com.fitrank.app.ui.components.DayChips
import com.fitrank.app.ui.components.MuscleChips

/** Asistente inicial: nombre, objetivo, nivel, músculos y días. Genera las rutinas al terminar. */
@Composable
fun OnboardingScreen(onDone: (UserProfile) -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    var profile by remember { mutableStateOf(UserProfile()) }
    // El paso de músculos solo aparece en la división personalizada.
    val steps = buildList {
        add("perfil"); add("lugar"); add("division")
        if (profile.split == SplitType.PERSONALIZADO) add("musculos")
        add("dias")
    }
    val current = steps[step.coerceAtMost(steps.lastIndex)]
    val isLast = step >= steps.lastIndex

    Scaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent) { padding ->
        Column(
            Modifier.padding(padding).padding(24.dp).fillMaxSize(),
        ) {
            com.fitrank.app.ui.components.SegmentedBar((step + 1f) / steps.size, segments = steps.size, height = 8.dp)
            Spacer(Modifier.height(24.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                when (current) {
                    "perfil" -> ProfileStep(profile) { profile = it }
                    "lugar" -> {
                        Title("¿Dónde vas a entrenar?", "Elegiremos ejercicios que puedas hacer con lo que tienes.")
                        PlaceSelector(profile.place) { profile = profile.copy(place = it) }
                    }
                    "division" -> {
                        Title("¿Cómo quieres organizar tu semana?", "Elige una división de entrenamiento o reparte tú los músculos.")
                        SplitSelector(profile.split) { profile = profile.copy(split = it) }
                    }
                    "musculos" -> {
                        Title("¿Qué músculos quieres trabajar?", "Elige los grupos en los que quieres centrarte. Puedes cambiarlo luego.")
                        TextButton(onClick = { profile = profile.copy(muscles = Muscle.entries.toSet()) }) { Text("Cuerpo completo (todos)") }
                        MuscleChips(profile.muscles) { m ->
                            profile = profile.copy(muscles = if (m in profile.muscles) profile.muscles - m else profile.muscles + m)
                        }
                    }
                    else -> {
                        Title("¿Qué días vas a entrenar?", recommendedDays(profile.split))
                        DayChips(profile.trainingDays) { d ->
                            profile = profile.copy(trainingDays = if (d in profile.trainingDays) profile.trainingDays - d else profile.trainingDays + d)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("${profile.trainingDays.size} días por semana", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            val canContinue = when (current) {
                "perfil" -> profile.name.isNotBlank()
                "musculos" -> profile.muscles.isNotEmpty()
                "dias" -> profile.trainingDays.isNotEmpty()
                else -> true
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 0) OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f).height(50.dp)) { Text("Atrás") }
                com.fitrank.app.ui.components.SystemButton(
                    if (!isLast) "Siguiente" else "Despertar",
                    { if (!isLast) step++ else onDone(profile.withSplitMuscles()) },
                    Modifier.weight(1f),
                    enabled = canContinue,
                )
            }
        }
    }
}

/** En una división predefinida, los músculos objetivo son los de sus sesiones. */
fun UserProfile.withSplitMuscles(): UserProfile =
    if (split == SplitType.PERSONALIZADO) this else copy(muscles = split.days.flatMap { it.muscles }.toSet())

fun recommendedDays(split: SplitType): String = when (split) {
    SplitType.PERSONALIZADO -> "Recomendado: 3-5 días con descanso entre medias. Repartiremos los músculos para que cada uno se trabaje ~2 veces por semana."
    SplitType.PUSH_PULL_LEGS -> "Recomendado: 3 días (cada sesión una vez) o 6 días (cada sesión dos veces). Las sesiones se asignan en orden: Push, Pull, Pierna."
    SplitType.SUPERIOR_BRAZOS_INFERIOR -> "Recomendado: 3 o 6 días. Las sesiones se asignan en orden: Tren superior, Brazos, Tren inferior."
    SplitType.TORSO_PIERNA -> "Recomendado: 4 días (torso y pierna dos veces cada uno)."
    SplitType.CUERPO_COMPLETO -> "Recomendado: 2-3 días no consecutivos."
}

/** Tarjeta seleccionable con borde luminoso. */
@Composable
fun ChoiceCard(selected: Boolean, title: String, subtitle: String, leading: String, onClick: () -> Unit) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .clip(shape)
            .background(if (selected) SystemBlue.copy(alpha = 0.22f) else Navy.copy(alpha = 0.8f))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Cyan else SystemBlue.copy(alpha = 0.3f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(leading, fontSize = 24.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = if (selected) Ice else Ice.copy(alpha = 0.9f))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        if (selected) Text("◆", color = Cyan)
    }
}

@Composable
fun PlaceSelector(place: TrainingPlace, onChange: (TrainingPlace) -> Unit) {
    TrainingPlace.entries.forEach { p ->
        ChoiceCard(place == p, p.label, p.description, p.emoji) { onChange(p) }
    }
}

@Composable
fun SplitSelector(split: SplitType, onChange: (SplitType) -> Unit) {
    SplitType.entries.forEach { sp ->
        val detail = if (sp.days.isEmpty()) sp.description
        else sp.days.joinToString("\n") { d -> "• ${d.name}: " + d.muscles.joinToString(", ") { it.label } }
        val icon = when (sp) {
            SplitType.PERSONALIZADO -> "🎯"; SplitType.PUSH_PULL_LEGS -> "🔁"; SplitType.SUPERIOR_BRAZOS_INFERIOR -> "💪"
            SplitType.TORSO_PIERNA -> "⚖️"; SplitType.CUERPO_COMPLETO -> "🧍"
        }
        ChoiceCard(split == sp, sp.label, detail, icon) { onChange(sp) }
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
