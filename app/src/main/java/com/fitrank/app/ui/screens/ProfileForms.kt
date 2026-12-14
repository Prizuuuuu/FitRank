package com.fitrank.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitrank.app.data.Goal
import com.fitrank.app.data.HealthCondition
import com.fitrank.app.data.Level
import com.fitrank.app.data.Sex
import com.fitrank.app.data.UserProfile
import com.fitrank.app.data.excludedExercises
import com.fitrank.app.ui.components.SystemLabel
import com.fitrank.app.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

// ---------------- Validación ----------------

val AGE_RANGE = 12..100
val HEIGHT_RANGE = 120..230
val WEIGHT_RANGE = 30.0..300.0

fun UserProfile.personalValid() = name.isNotBlank() && sex != null && age != null && age in AGE_RANGE
fun UserProfile.bodyValid() = heightCm != null && heightCm in HEIGHT_RANGE &&
    bodyWeightKg != null && bodyWeightKg in WEIGHT_RANGE && targetWeightKg != null && targetWeightKg in WEIGHT_RANGE

fun bmi(weight: Double?, heightCm: Int?): Double? =
    if (weight == null || heightCm == null || heightCm <= 0) null else weight / ((heightCm / 100.0) * (heightCm / 100.0))

fun bmiCategory(b: Double): Pair<String, Color> = when {
    b < 18.5 -> "Bajo peso" to Cyan
    b < 25 -> "Peso saludable" to Online
    b < 30 -> "Sobrepeso" to Color(0xFFFFC94D)
    else -> "Obesidad" to Danger
}

/** Sugiere un objetivo según la diferencia entre el peso actual y la meta. */
fun suggestedGoal(weight: Double?, target: Double?): Goal? = when {
    weight == null || target == null -> null
    target < weight - 1.5 -> Goal.RESISTENCIA
    target > weight + 1.5 -> Goal.HIPERTROFIA
    else -> null
}

// ---------------- Campos ----------------

/** Campo numérico que guarda su propio texto y devuelve el número (o null si no es válido). */
@Composable
fun NumberInput(
    label: String,
    value: Number?,
    onValue: (Double?) -> Unit,
    modifier: Modifier = Modifier,
    decimal: Boolean = false,
    suffix: String = "",
    valid: Boolean = true,
) {
    var text by remember { mutableStateOf(value?.let { if (decimal) trimNumber(it.toDouble()) else it.toInt().toString() } ?: "") }
    OutlinedTextField(
        value = text,
        onValueChange = { s ->
            val filtered = s.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }.take(5)
            text = filtered
            onValue(filtered.replace(',', '.').toDoubleOrNull())
        },
        label = { Text(label, maxLines = 1) },
        suffix = { if (suffix.isNotEmpty()) Text(suffix, color = Muted) },
        isError = text.isNotEmpty() && !valid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
fun SexSelector(sex: Sex?, onChange: (Sex) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Sex.entries.forEach { s ->
            val sel = sex == s
            val shape = RoundedCornerShape(12.dp)
            Column(
                Modifier.weight(1f).clip(shape)
                    .background(if (sel) SystemBlue.copy(alpha = 0.25f) else Navy.copy(alpha = 0.8f))
                    .border(if (sel) 1.5.dp else 1.dp, if (sel) Cyan else SystemBlue.copy(alpha = 0.3f), shape)
                    .clickable { onChange(s) }
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(when (s) { Sex.HOMBRE -> "♂"; Sex.MUJER -> "♀"; Sex.OTRO -> "◇" }, fontSize = 22.sp, color = if (sel) Cyan else Muted)
                Text(s.label, style = MaterialTheme.typography.labelMedium, color = if (sel) Ice else Muted, maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

// ---------------- Pasos ----------------

@Composable
fun PersonalStep(profile: UserProfile, onChange: (UserProfile) -> Unit) {
    SystemLabel("● Sistema en línea", color = Online, style = MaterialTheme.typography.labelSmall)
    Spacer(Modifier.height(8.dp))
    Text("BIENVENIDO,\nJUGADOR", style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(8.dp))
    Text("[!] Has sido elegido para entrenar. Para crear tu plan, el sistema necesita conocerte.", color = Muted)
    Spacer(Modifier.height(24.dp))
    OutlinedTextField(
        value = profile.name,
        onValueChange = { onChange(profile.copy(name = it.take(20))) },
        label = { Text("Tu nombre o apodo") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(18.dp))
    Text("Sexo", fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    SexSelector(profile.sex) { onChange(profile.copy(sex = it)) }
    Spacer(Modifier.height(18.dp))
    NumberInput(
        "Edad", profile.age, { onChange(profile.copy(age = it?.toInt())) }, Modifier.fillMaxWidth(), suffix = "años",
        valid = profile.age != null && profile.age in AGE_RANGE,
    )
}

@Composable
fun BodyStep(profile: UserProfile, onChange: (UserProfile) -> Unit) {
    StepTitle("Tu cuerpo", "Lo usamos para calcular tu IMC, tu proteína diaria y seguir el progreso hacia tu meta.")
    NumberInput(
        "Estatura", profile.heightCm, { onChange(profile.copy(heightCm = it?.toInt())) }, Modifier.fillMaxWidth(), suffix = "cm",
        valid = profile.heightCm != null && profile.heightCm in HEIGHT_RANGE,
    )
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NumberInput(
            "Peso actual", profile.bodyWeightKg, { onChange(profile.copy(bodyWeightKg = it)) }, Modifier.weight(1f), decimal = true, suffix = "kg",
            valid = profile.bodyWeightKg != null && profile.bodyWeightKg in WEIGHT_RANGE,
        )
        NumberInput(
            "Meta de peso", profile.targetWeightKg, { onChange(profile.copy(targetWeightKg = it)) }, Modifier.weight(1f), decimal = true, suffix = "kg",
            valid = profile.targetWeightKg != null && profile.targetWeightKg in WEIGHT_RANGE,
        )
    }
    Spacer(Modifier.height(16.dp))
    BodySummary(profile)
}

/** Resumen: IMC, diferencia con la meta y objetivo sugerido. */
@Composable
fun BodySummary(profile: UserProfile) {
    val b = bmi(profile.bodyWeightKg, profile.heightCm)
    val w = profile.bodyWeightKg
    val t = profile.targetWeightKg
    if (b == null && (w == null || t == null)) return
    InnerPanel {
        if (b != null && b in 10.0..70.0) {
            val (cat, color) = bmiCategory(b)
            Row(verticalAlignment = Alignment.CenterVertically) {
                SystemLabel("IMC", Modifier.weight(1f), color = Muted)
                Text("%.1f".format(b), fontFamily = Display, fontWeight = FontWeight.Bold, color = color)
                Spacer(Modifier.width(8.dp))
                Text(cat, color = color, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (w != null && t != null && w in WEIGHT_RANGE && t in WEIGHT_RANGE) {
            val diff = t - w
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SystemLabel("Meta", Modifier.weight(1f), color = Muted)
                Text(
                    when {
                        abs(diff) < 0.5 -> "Mantener peso"
                        diff < 0 -> "Perder ${trimNumber((-diff * 10).roundToInt() / 10.0)} kg"
                        else -> "Ganar ${trimNumber((diff * 10).roundToInt() / 10.0)} kg"
                    },
                    fontFamily = Display, fontWeight = FontWeight.Bold, color = Cyan,
                )
            }
            if (abs(diff) >= 0.5) Text(
                "Ritmo saludable: ${if (diff < 0) "0,25-1 kg" else "0,25-0,5 kg"} por semana (≈ ${weeksFor(diff)} semanas).",
                style = MaterialTheme.typography.bodySmall, color = Muted,
            )
        }
    }
}

private fun weeksFor(diff: Double): String {
    val perWeek = if (diff < 0) 0.5 else 0.35
    return (abs(diff) / perWeek).roundToInt().coerceAtLeast(1).toString()
}

@Composable
fun HealthStep(profile: UserProfile, onChange: (UserProfile) -> Unit) {
    StepTitle("Salud", "¿Tienes alguna lesión o problema de salud? El sistema evitará los ejercicios de riesgo y te dará recomendaciones.")
    HealthSelector(profile, onChange)
}

@Composable
fun HealthSelector(profile: UserProfile, onChange: (UserProfile) -> Unit) {
    ChoiceCard(profile.health.isEmpty(), "Ninguno", "No tengo lesiones ni problemas de salud", "✅") {
        onChange(profile.copy(health = emptySet()))
    }
    HealthCondition.entries.forEach { c ->
        val sel = c in profile.health
        ChoiceCard(sel, c.label, if (sel) c.advice else "", c.emoji) {
            onChange(profile.copy(health = if (sel) profile.health - c else profile.health + c))
        }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = profile.healthNotes,
        onValueChange = { onChange(profile.copy(healthNotes = it.take(200))) },
        label = { Text("Otros problemas o notas (opcional)") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
    )
    Spacer(Modifier.height(12.dp))
    if (profile.health.isNotEmpty()) {
        Text(
            "◈ El sistema evitará ${profile.excludedExercises.size} ejercicios de riesgo en tus rutinas.",
            color = Cyan, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
    }
    HealthDisclaimer()
}

@Composable
fun HealthDisclaimer() {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Color(0x33FFC94D)).border(1.dp, Color(0x99FFC94D), shape).padding(12.dp),
    ) {
        Text("⚠️", fontSize = 18.sp)
        Spacer(Modifier.width(10.dp))
        Text(
            "Esta app no sustituye el consejo médico. Si tienes una lesión, una enfermedad o estás embarazada, consulta con un profesional antes de empezar y detente si sientes dolor.",
            style = MaterialTheme.typography.bodySmall, color = Ice,
        )
    }
}

@Composable
fun GoalStep(profile: UserProfile, onChange: (UserProfile) -> Unit) {
    StepTitle("Tu objetivo", "Define cómo vas a entrenar.")
    GoalSelector(profile, onChange)
}

@Composable
fun GoalSelector(profile: UserProfile, onChange: (UserProfile) -> Unit) {
    val suggestion = suggestedGoal(profile.bodyWeightKg, profile.targetWeightKg)
    Goal.entries.forEach { g ->
        val icon = when (g) { Goal.FUERZA -> "⚔️"; Goal.HIPERTROFIA -> "🛡️"; Goal.RESISTENCIA -> "🏃" }
        val extra = if (g == suggestion) " · ★ Recomendado para tu meta de peso" else ""
        ChoiceCard(profile.goal == g, "${g.label} · clase ${g.playerClass}", "${g.description} (${g.sets}×${g.reps})$extra", icon) {
            onChange(profile.copy(goal = g))
        }
    }
    Spacer(Modifier.height(14.dp))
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

@Composable
fun StepTitle(title: String, subtitle: String) {
    Text(title.uppercase(), style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(8.dp))
    Text(subtitle, color = Muted)
    Spacer(Modifier.height(16.dp))
}
