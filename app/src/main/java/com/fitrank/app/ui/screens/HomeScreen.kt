package com.fitrank.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.data.Tips
import com.fitrank.app.data.dayName
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.PlayerSystem
import com.fitrank.app.logic.QuestObjective
import com.fitrank.app.ui.components.*
import com.fitrank.app.ui.theme.*
import java.time.LocalDate

@Composable
fun HomeScreen(vm: AppViewModel, onOpenWorkout: () -> Unit, onOpenProfile: () -> Unit, onOpenRanking: () -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val info = Gamification.levelInfo(data.xp)
    val quest = PlayerSystem.dailyQuest(data, today)
    val attributes = PlayerSystem.attributes(data, today)
    val nextDay = data.routines.flatMap { it.days }.minByOrNull { (it - today.dayOfWeek.value + 7) % 7 }
    val target = data.profile.trainingDays.size
    // Si hay problemas de salud, uno de cada tres días el mensaje es un recordatorio de salud.
    val healthTip = data.profile.health.toList().takeIf { it.isNotEmpty() && today.toEpochDay() % 3 == 0L }
        ?.let { it[(today.toEpochDay() / 3 % it.size).toInt()] }
    val tip = healthTip?.let { com.fitrank.app.data.Tip("Salud", "${it.emoji} ${it.label}", it.advice) } ?: Tips.ofTheDay(today.toEpochDay())
    val rank = info.rank

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---- Barra superior ----
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "◈ MISIÓN DIARIA ${quest.number}",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.sp, fontSize = 19.sp),
                color = Ice,
            )
            IconButton(onClick = onOpenProfile) { Icon(Icons.Default.Person, "Perfil", tint = Cyan) }
        }
        HorizontalDivider(color = SystemBlue.copy(alpha = 0.25f))

        // ---- Perfil incompleto (usuarios de versiones anteriores) ----
        val p = data.profile
        if (p.sex == null || p.targetWeightKg == null || p.heightCm == null || p.bodyWeightKg == null) {
            AppCard {
                SystemHeader("Datos pendientes", "!", Color(0xFFFFC94D))
                Text("Completa tu sexo, estatura, peso, meta de peso y salud para personalizar tu plan.", color = Muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                SystemButton("Completar perfil", onOpenProfile, Modifier.fillMaxWidth(), icon = "⚡")
            }
        }

        // ---- Acción principal ----
        AppCard {
            when {
                session != null -> SystemButton("Continuar misión", onOpenWorkout, Modifier.fillMaxWidth())
                quest.routine != null -> SystemButton("Iniciar misión de hoy", { vm.startWorkout(quest.routine); onOpenWorkout() }, Modifier.fillMaxWidth())
                else -> SystemButton("Entreno libre", { vm.startEmptyWorkout(); onOpenWorkout() }, Modifier.fillMaxWidth())
            }
            if (session == null && quest.routine != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { vm.startEmptyWorkout(); onOpenWorkout() }, Modifier.align(Alignment.CenterHorizontally)) {
                    SystemLabel("+ Entreno libre", color = Cyan, spacing = 2f)
                }
            }
        }

        // ---- Ventana de estado ----
        AppCard(glow = true) {
            SystemHeader("Ventana de estado", "Sistema en línea")
            InnerPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(84.dp).clip(RoundedCornerShape(10.dp))
                            .background(Brush.radialGradient(listOf(rank.color.copy(alpha = 0.45f), Navy)))
                            .border(1.5.dp, Brush.verticalGradient(listOf(Cyan, SystemBlue)), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) { RankEmblem(rank, 78.dp) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                "NIVEL\n${info.level.toString().padStart(4, '0')}",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 30.sp),
                                color = Ice,
                            )
                            Box(
                                Modifier.border(1.dp, Cyan.copy(alpha = 0.7f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
                            ) { SystemLabel(data.profile.goal.playerClass, style = MaterialTheme.typography.labelSmall, color = Ice, spacing = 2f) }
                        }
                        Spacer(Modifier.height(6.dp))
                        SystemLabel("🏛 ${com.fitrank.app.logic.Titles.active(data)}", style = MaterialTheme.typography.labelLarge, color = Cyan, spacing = 2f)
                        Text(rank.motto, style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
            DiamondDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle("Progreso de experiencia")
            InnerPanel { XpBar(info) }
            DiamondDivider(Modifier.padding(vertical = 12.dp))
            SectionTitle("Atributos del jugador")
            attributes.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    row.forEach { a -> AttributeTile(a.name, a.icon, a.level, a.progress, Modifier.weight(1f)) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatBox("${Gamification.workoutsThisWeek(data.logs, today)}/$target", "semana")
                StatBox("🔥${Gamification.weeklyStreak(data.logs, target, today)}", "racha")
                StatBox(rank.label, "rango")
            }
            TextButton(onClick = onOpenRanking, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                SystemLabel("Ver ranking ›", color = Cyan, spacing = 2f)
            }
        }

        // ---- Misión diaria ----
        AppCard {
            SystemHeader("Misión diaria", "${quest.completed}/${quest.objectives.size}", if (quest.allDone) Online else Cyan)
            Text(
                if (quest.isTrainingDay) "[!] Hoy es día de entreno. Completa los objetivos para ganar XP."
                else "[!] Día de descanso${nextDay?.let { " · próximo entreno: ${dayName(it)}" } ?: ""}. Recupera y gana XP con tus hábitos.",
                style = MaterialTheme.typography.bodySmall, color = Muted,
            )
            Spacer(Modifier.height(10.dp))
            quest.objectives.forEach { o -> QuestRow(o) { if (!o.automatic) vm.toggleQuestHabit(o.id) } }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = SystemBlue.copy(alpha = 0.3f))
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SystemLabel("Recompensa · racha 🔥${vm.questStreak(data.questClaimed)}", Modifier.weight(1f), color = Muted)
                Text("+${quest.totalXp} XP", fontFamily = Display, fontWeight = FontWeight.Bold, color = if (quest.allDone) Online else Cyan)
            }
            if (quest.allDone) {
                Spacer(Modifier.height(8.dp))
                if (today.toString() in data.questClaimed) {
                    SystemLabel("✓ Misión completada · +${PlayerSystem.QUEST_BONUS_XP} XP de bonus reclamados", color = Online, style = MaterialTheme.typography.labelSmall)
                } else {
                    SystemButton("Reclamar recompensa", {
                        vm.claimDailyQuest(com.fitrank.app.SystemEvent.DailyQuestComplete(quest.number, quest.objectives.map { it.title }, quest.totalXp, PlayerSystem.QUEST_BONUS_XP, vm.questStreak(data.questClaimed + today.toString())))
                    }, Modifier.fillMaxWidth(), icon = "🎁")
                }
            } else {
                Spacer(Modifier.height(6.dp))
                Text("Completa todos los objetivos para ganar +${PlayerSystem.QUEST_BONUS_XP} XP de bonus", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }

        // ---- Evento y desafíos de la semana ----
        WeeklyEventCard(data, onClaim = { vm.claimChallenge(it) }, today = today)

        // ---- Recordatorio de copia de seguridad (con progreso que perder y sin copia reciente) ----
        val lastBackup = data.lastBackupMillis
        if (data.logs.size >= 3 && (lastBackup == null || System.currentTimeMillis() - lastBackup > 30L * 86_400_000)) {
            val saveBackup = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
            ) { uri -> uri?.let { vm.exportBackup(it) } }
            AppCard {
                SystemHeader("Protege tu progreso", "💾", Color(0xFFFFC94D))
                Text(
                    if (lastBackup == null) "Llevas ${data.logs.size} entrenos y aún no tienes copia de seguridad. Si cambias de teléfono, podrías perderlo todo."
                    else "Hace más de un mes de tu última copia de seguridad.",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
                Spacer(Modifier.height(10.dp))
                SystemButton("Guardar copia ahora", { saveBackup.launch(com.fitrank.app.data.Backup.fileName()) }, Modifier.fillMaxWidth(), icon = "💾")
            }
        }

        // ---- Mensaje del sistema (consejo del día) ----
        AppCard {
            SystemHeader("Mensaje del sistema")
            SystemLabel(tip.category, color = Cyan, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(4.dp))
            Text(tip.title, fontWeight = FontWeight.Bold, color = Ice)
            Spacer(Modifier.height(2.dp))
            Text(tip.text, style = MaterialTheme.typography.bodyMedium, color = Ice.copy(alpha = 0.85f))
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Recuadro interior más oscuro, como las sub-ventanas del panel de estado. */
@Composable
fun InnerPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(Color(0xB3061024))
            .border(1.dp, SystemBlue.copy(alpha = 0.45f), shape).padding(14.dp),
        content = content,
    )
}

@Composable
private fun QuestRow(o: QuestObjective, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = !o.automatic, onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(RoundedCornerShape(5.dp))
                .background(if (o.done) Online.copy(alpha = 0.25f) else Color.Transparent)
                .border(1.5.dp, if (o.done) Online else SystemBlue, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center,
        ) { if (o.done) Text("✓", color = Online, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(o.title, color = if (o.done) Muted else Ice, fontWeight = FontWeight.SemiBold)
            Text(o.detail + if (o.automatic && !o.done) " · se completa al registrar el entreno" else "", style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Text("+${o.xp}", fontFamily = Display, fontWeight = FontWeight.Bold, color = if (o.done) Online else Cyan, fontSize = 13.sp)
    }
}
