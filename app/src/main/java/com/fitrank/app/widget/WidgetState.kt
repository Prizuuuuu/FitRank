package com.fitrank.app.widget

import com.fitrank.app.data.AppData
import com.fitrank.app.logic.Events
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.PlayerSystem
import com.fitrank.app.logic.Rank
import com.fitrank.app.logic.localDate
import java.time.LocalDate

/** Lo que muestra el widget (calculado a partir de los datos guardados, sin Android). */
data class WidgetState(
    val onboarded: Boolean,
    val name: String,
    val level: Int,
    val rank: Rank,
    val progress: Float,
    val xpText: String,
    val missionTitle: String,
    val missionDetail: String,
    val status: Status,
    val streak: Int,
    val eventLine: String,
    val buttonLabel: String,
) {
    enum class Status { TODO, IN_PROGRESS, CLAIM, DONE, REST }

    companion object {
        fun from(data: AppData, today: LocalDate): WidgetState {
            val info = Gamification.levelInfo(data.xp)
            val quest = PlayerSystem.dailyQuest(data, today)
            val claimed = today.toString() in data.questClaimed
            val trainedToday = data.logs.any { it.localDate() == today }
            val status = when {
                claimed -> Status.DONE
                quest.allDone -> Status.CLAIM
                data.activeSession != null -> Status.IN_PROGRESS
                !quest.isTrainingDay -> Status.REST
                trainedToday || quest.completed > 0 -> Status.IN_PROGRESS
                else -> Status.TODO
            }
            val title = when {
                quest.routine != null -> "Hoy: ${quest.routine.name.substringBefore(" ·")}"
                else -> "Día de descanso"
            }
            val detail = when (status) {
                Status.DONE -> "✓ Misión diaria completada"
                Status.CLAIM -> "🎁 ¡Recompensa lista para reclamar!"
                else -> "Objetivos ${quest.completed}/${quest.objectives.size} · +${quest.totalXp} XP"
            }
            val event = Events.eventFor(today)
            val challenges = Events.challenges(data, today)
            return WidgetState(
                onboarded = data.profile.onboarded,
                name = data.profile.name.ifBlank { "Jugador" },
                level = info.level,
                rank = info.rank,
                progress = info.progress,
                xpText = "${info.xpInLevel}/${info.xpForNext} XP",
                missionTitle = title,
                missionDetail = detail,
                status = status,
                streak = Gamification.weeklyStreak(data.logs, data.profile.trainingDays.size, today),
                eventLine = "${event.emoji} ${event.label} · ${challenges.count { it.done }}/${challenges.size}",
                buttonLabel = when {
                    data.activeSession != null -> "Continuar misión"
                    status == Status.CLAIM -> "Reclamar"
                    quest.routine != null && !trainedToday -> "Iniciar misión"
                    else -> "Abrir FitRank"
                },
            )
        }
    }
}
