package com.fitrank.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitrank.app.data.AppData
import com.fitrank.app.logic.Challenge
import com.fitrank.app.logic.Events
import com.fitrank.app.ui.components.*
import com.fitrank.app.ui.theme.*
import java.time.LocalDate

/** Evento de la semana con sus 3 desafíos. */
@Composable
fun WeeklyEventCard(data: AppData, onClaim: (String) -> Unit, today: LocalDate = LocalDate.now()) {
    val event = Events.eventFor(today)
    val challenges = Events.challenges(data, today)
    val left = Events.daysLeft(today)
    val allClaimed = challenges.all { it.claimed }

    AppCard(glow = true) {
        SystemHeader("Evento semanal", if (left == 1) "Último día" else "$left días", Amber)
        // Banner del evento
        Row(
            Modifier.fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Amber.copy(alpha = 0.22f), SystemBlue.copy(alpha = 0.10f))), RoundedCornerShape(10.dp))
                .border(1.dp, Amber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(event.emoji, fontSize = 34.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(event.label.uppercase(), fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.sp, color = Ice)
                Text(event.description, style = MaterialTheme.typography.bodySmall, color = Ice.copy(alpha = 0.85f))
            }
        }
        Spacer(Modifier.height(12.dp))
        challenges.forEach { c -> ChallengeRow(c) { onClaim(c.id) } }
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = SystemBlue.copy(alpha = 0.3f))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("👑", fontSize = 18.sp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                SystemLabel(if (allClaimed) "Semana dominada" else "Bonus final", color = if (allClaimed) Online else Muted, style = MaterialTheme.typography.labelSmall)
                Text(
                    if (event.title in data.eventTitles) "Título «${event.title}» ✓" else "Título: «${event.title}»",
                    style = MaterialTheme.typography.bodySmall, color = if (event.title in data.eventTitles) Online else Amber, fontWeight = FontWeight.Bold,
                )
            }
            Text("+${Events.WEEK_BONUS_XP} XP", fontFamily = Display, fontWeight = FontWeight.Bold, color = if (allClaimed) Online else Amber)
        }
    }
}

@Composable
private fun ChallengeRow(c: Challenge, onClaim: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "c").animateFloat(1f, 1.06f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "p")
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(c.emoji, fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(c.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = if (c.claimed) Muted else Ice)
                Text(
                    "${"%,d".format(c.progress).replace(',', '.')} / ${"%,d".format(c.target).replace(',', '.')}",
                    style = MaterialTheme.typography.labelSmall, color = Muted,
                )
            }
            when {
                c.claimed -> SystemLabel("✓ +${c.xp}", color = Online, style = MaterialTheme.typography.labelMedium)
                c.done -> Button(
                    onClick = onClaim, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Online, contentColor = Abyss),
                    modifier = Modifier.height(34.dp).scale(pulse),
                ) { Text("+${c.xp} XP", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                else -> Text("+${c.xp} XP", fontFamily = Display, fontSize = 12.sp, color = Cyan)
            }
        }
        Spacer(Modifier.height(6.dp))
        SegmentedBar(c.fraction, segments = 12, height = 8.dp, color = if (c.done) Online else SystemBlue)
    }
}
