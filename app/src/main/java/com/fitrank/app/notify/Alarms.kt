package com.fitrank.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fitrank.app.data.NotificationSettings
import com.fitrank.app.data.Repository
import com.fitrank.app.logic.Reminders
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Alarma para avisar del fin del descanso aunque la pantalla esté apagada. */
object RestAlarm {
    private const val REQUEST = 10
    const val EXTRA_NEXT = "next"
    const val EXTRA_SILENT = "silent"

    private fun intent(ctx: Context) = Intent(ctx, RestAlarmReceiver::class.java)

    fun schedule(ctx: Context, endAt: Long, next: String?, silent: Boolean) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            ctx, REQUEST,
            intent(ctx).putExtra(EXTRA_NEXT, next).putExtra(EXTRA_SILENT, silent),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            if (Notifier.canScheduleExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAt, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAt, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAt, pi)
        }
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(ctx, REQUEST, intent(ctx), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pi != null) { am.cancel(pi); pi.cancel() }
    }
}

class RestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Con la app a la vista, el aviso lo da la propia app (sonido + vibración).
        if (AppVisibility.foreground) return
        Notifier.showRestDone(context, intent.getStringExtra(RestAlarm.EXTRA_NEXT), intent.getBooleanExtra(RestAlarm.EXTRA_SILENT, false))
    }
}

/** Recordatorios diarios de entreno: uno a la hora elegida y otro por la noche si aún no se entrenó. */
object ReminderScheduler {
    const val ACTION_REMINDER = "com.fitrank.app.REMINDER"
    const val EXTRA_SLOT = "slot"

    private fun pending(ctx: Context, slot: Reminders.Slot, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            ctx, 20 + slot.ordinal,
            Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_REMINDER).putExtra(EXTRA_SLOT, slot.name),
            flags or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Programa (o cancela) los recordatorios según los ajustes. Se puede llamar las veces que haga falta. */
    fun sync(ctx: Context, settings: NotificationSettings, onboarded: Boolean) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        Reminders.Slot.entries.forEach { slot ->
            val time = if (onboarded) Reminders.timeFor(slot, settings) else null
            if (time == null) {
                pending(ctx, slot, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
            } else {
                val next = Reminders.nextTrigger(LocalDateTime.now(), time)
                val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                // Un margen de unos minutos basta para un recordatorio y ahorra batería.
                am.setWindow(AlarmManager.RTC_WAKEUP, at, 5 * 60_000L, pending(ctx, slot, PendingIntent.FLAG_UPDATE_CURRENT)!!)
            }
        }
    }

    fun syncFromDisk(ctx: Context) {
        val data = Repository(ctx).data.value
        sync(ctx, data.notifications, data.profile.onboarded)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val data = Repository(context).data.value
        val slot = intent.getStringExtra(ReminderScheduler.EXTRA_SLOT)?.let { runCatching { Reminders.Slot.valueOf(it) }.getOrNull() }
        if (slot != null && intent.action == ReminderScheduler.ACTION_REMINDER) {
            Reminders.message(data, LocalDate.now(), slot)?.let { Notifier.showReminder(context, it.title, it.text) }
        }
        // Programa el del día siguiente.
        ReminderScheduler.sync(context, data.notifications, data.profile.onboarded)
    }
}

/** Tras reiniciar el teléfono, actualizar la app o cambiar la hora, las alarmas se pierden: se reprograman aquí. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.syncFromDisk(context)
    }
}
