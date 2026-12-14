package com.fitrank.app.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fitrank.app.MainActivity
import com.fitrank.app.R

/** Indica si la app está a la vista; cuando lo está, los avisos se muestran dentro de la app y no como notificación. */
object AppVisibility {
    @Volatile var foreground: Boolean = false
}

object Notifier {
    const val CH_REMINDERS = "recordatorios"
    const val CH_REST_LIVE = "descanso_cuenta"
    const val CH_REST_DONE = "descanso_fin"

    const val ID_REST_LIVE = 101
    const val ID_REST_DONE = 102
    const val ID_REMINDER = 201

    /** Extra del intent para abrir directamente una pantalla. */
    const val EXTRA_OPEN = "fitrank.open"
    const val OPEN_WORKOUT = "workout"
    /** Desde el widget: continuar el entreno, iniciar la misión de hoy o ir a reclamar. */
    const val OPEN_START_MISSION = "start_mission"

    private const val ACCENT = 0xFF3D7BFF.toInt()

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val reminders = NotificationChannel(CH_REMINDERS, "Recordatorios de entreno", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Aviso en tus días de entreno y si aún no has completado la misión"
        }
        val live = NotificationChannel(CH_REST_LIVE, "Descanso en curso", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Cuenta atrás del descanso cuando la app está en segundo plano"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        val done = NotificationChannel(CH_REST_DONE, "Fin del descanso", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Aviso con sonido cuando termina el descanso"
            setSound(
                Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${ctx.packageName}/${R.raw.sfx_rest}"),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 300, 150, 300, 150, 500)
            setShowBadge(false)
        }
        nm.createNotificationChannels(listOf(reminders, live, done))
    }

    /** ¿Puede la app mostrar notificaciones? (permiso en Android 13+ y no desactivadas por el usuario). */
    fun canPost(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    /** ¿Se pueden programar alarmas exactas? (Android 12+ puede requerir permiso del usuario). */
    fun canScheduleExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ctx.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    private fun openApp(ctx: Context, open: String?, requestCode: Int): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (open != null) intent.putExtra(EXTRA_OPEN, open)
        return PendingIntent.getActivity(ctx, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun post(ctx: Context, id: Int, builder: NotificationCompat.Builder) {
        if (!canPost(ctx)) return
        ensureChannels(ctx)
        try {
            NotificationManagerCompat.from(ctx).notify(id, builder.build())
        } catch (_: SecurityException) { }
    }

    /** Notificación fija con cuenta atrás mientras se descansa con la app en segundo plano. */
    fun showRestCountdown(ctx: Context, endAt: Long, next: String?) {
        val remaining = endAt - System.currentTimeMillis()
        if (remaining <= 0) return
        val b = NotificationCompat.Builder(ctx, CH_REST_LIVE)
            .setSmallIcon(R.drawable.ic_stat_fitrank)
            .setColor(ACCENT)
            .setContentTitle("Descansando…")
            .setContentText(next?.let { "Siguiente: $it" } ?: "Prepárate para la siguiente serie")
            .setWhen(endAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setTimeoutAfter(remaining + 1000)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openApp(ctx, OPEN_WORKOUT, 1))
        post(ctx, ID_REST_LIVE, b)
    }

    /** Aviso con sonido: el descanso terminó. */
    fun showRestDone(ctx: Context, next: String?, silent: Boolean) {
        cancel(ctx, ID_REST_LIVE)
        val b = NotificationCompat.Builder(ctx, CH_REST_DONE)
            .setSmallIcon(R.drawable.ic_stat_fitrank)
            .setColor(ACCENT)
            .setContentTitle("⚡ ¡Descanso terminado!")
            .setContentText(next?.let { "A por ello: $it" } ?: "Vuelve a la acción")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setSilent(silent)
            .setTimeoutAfter(10 * 60_000L)
            .setContentIntent(openApp(ctx, OPEN_WORKOUT, 2))
        post(ctx, ID_REST_DONE, b)
    }

    fun showReminder(ctx: Context, title: String, text: String) {
        val b = NotificationCompat.Builder(ctx, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_fitrank)
            .setColor(ACCENT)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp(ctx, null, 3))
        post(ctx, ID_REMINDER, b)
    }

    fun cancelRest(ctx: Context) {
        cancel(ctx, ID_REST_LIVE)
        cancel(ctx, ID_REST_DONE)
    }

    private fun cancel(ctx: Context, id: Int) = NotificationManagerCompat.from(ctx).cancel(id)
}
