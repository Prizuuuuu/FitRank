package com.fitrank.app.logic

import com.fitrank.app.data.AppData
import com.fitrank.app.data.NotificationSettings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Decide qué recordatorio mostrar y cuándo (lógica pura, sin Android, para poder probarla). */
object Reminders {

    enum class Slot { MAIN, LATE }

    data class Message(val title: String, val text: String)

    /** Hora del aviso nocturno: 21:00, o 2 h después del recordatorio principal si es más tarde. Null si cae después de las 23:00. */
    fun lateTime(s: NotificationSettings): LocalTime? {
        val main = LocalTime.of(s.reminderHour, s.reminderMinute)
        val candidate = maxOf(LocalTime.of(21, 0), main.plusHours(2))
        // plusHours puede dar la vuelta a medianoche: en ese caso no hay aviso nocturno.
        return candidate.takeIf { !it.isBefore(main) && !it.isAfter(LocalTime.of(23, 0)) }
    }

    fun timeFor(slot: Slot, s: NotificationSettings): LocalTime? = when (slot) {
        Slot.MAIN -> if (s.trainingReminder) LocalTime.of(s.reminderHour, s.reminderMinute) else null
        Slot.LATE -> if (s.lateReminder) lateTime(s) else null
    }

    /** Próximo momento (estrictamente posterior a [now]) en que toca la hora indicada. */
    fun nextTrigger(now: LocalDateTime, time: LocalTime): LocalDateTime {
        val today = now.toLocalDate().atTime(time)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    /** Mensaje del recordatorio, o null si hoy no hace falta (día de descanso o ya entrenó). */
    fun message(data: AppData, today: LocalDate, slot: Slot): Message? {
        if (!data.profile.onboarded) return null
        val quest = PlayerSystem.dailyQuest(data, today)
        val routine = quest.routine ?: return null
        if (data.logs.any { it.localDate() == today }) return null
        val dayName = routine.name.substringBefore(" ·")
        val xp = quest.objectives.firstOrNull { it.id == "workout" }?.xp ?: 0
        return when (slot) {
            Slot.MAIN -> Message(
                "⚔️ Misión diaria disponible",
                "Hoy toca $dayName: ${routine.exercises.size} ejercicios · +$xp XP en juego.",
            )
            Slot.LATE -> {
                val streak = Gamification.weeklyStreak(data.logs, data.profile.trainingDays.size, today)
                Message(
                    "⏳ Aún estás a tiempo",
                    if (streak > 0) "Tu racha de $streak ${if (streak == 1) "semana" else "semanas"} sigue viva. Un entreno corto también cuenta."
                    else "Tu misión de hoy sigue abierta. Un entreno corto también cuenta: +$xp XP te esperan.",
                )
            }
        }
    }
}
