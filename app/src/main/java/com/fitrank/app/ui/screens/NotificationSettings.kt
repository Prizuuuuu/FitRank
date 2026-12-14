package com.fitrank.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.logic.Reminders
import com.fitrank.app.notify.Notifier
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.SectionTitle
import com.fitrank.app.ui.theme.Cyan
import com.fitrank.app.ui.theme.Danger

private fun hhmm(h: Int, m: Int) = "%02d:%02d".format(h, m)

private fun openAppNotificationSettings(ctx: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
    runCatching { ctx.startActivity(intent) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsSection(vm: AppViewModel) {
    val ctx = LocalContext.current
    val data by vm.data.collectAsStateWithLifecycle()
    val n = data.notifications

    // El usuario puede cambiar los permisos en Ajustes del sistema: se vuelven a leer al volver a la app.
    var canPost by remember { mutableStateOf(Notifier.canPost(ctx)) }
    var canExact by remember { mutableStateOf(Notifier.canScheduleExact(ctx)) }
    LifecycleResumeEffect(Unit) {
        canPost = Notifier.canPost(ctx)
        canExact = Notifier.canScheduleExact(ctx)
        onPauseOrDispose { }
    }

    var askedAt by remember { mutableLongStateOf(0L) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        canPost = Notifier.canPost(ctx)
        // Si Android ya no muestra el diálogo (denegado antes), se abre la pantalla de ajustes.
        if (!granted && System.currentTimeMillis() - askedAt < 600) openAppNotificationSettings(ctx)
    }
    var pickTime by remember { mutableStateOf(false) }

    SectionTitle("Notificaciones")

    if (!canPost) {
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🔕", fontSize = 22.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Notificaciones desactivadas", fontWeight = FontWeight.Bold, color = Danger)
                    Text("Sin ellas no recibirás recordatorios ni el aviso de fin del descanso.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission(ctx)) {
                    askedAt = System.currentTimeMillis()
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else openAppNotificationSettings(ctx)
            }, modifier = Modifier.fillMaxWidth()) { Text("Activar notificaciones") }
        }
        Spacer(Modifier.height(8.dp))
    }

    SettingSwitch(
        "⏰", "Recordatorio de entreno",
        "En tus días de entreno, a las ${hhmm(n.reminderHour, n.reminderMinute)}",
        n.trainingReminder,
    ) { on -> vm.updateNotifications { it.copy(trainingReminder = on) } }
    if (n.trainingReminder) {
        Row(Modifier.fillMaxWidth().padding(start = 34.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Hora del aviso", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { pickTime = true }) {
                Text(hhmm(n.reminderHour, n.reminderMinute), color = Cyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
    val late = Reminders.lateTime(n)
    SettingSwitch(
        "🌙", "Aviso nocturno",
        if (late != null) "Si a las ${hhmm(late.hour, late.minute)} aún no has entrenado" else "No disponible con un recordatorio tan tarde",
        n.lateReminder && late != null,
    ) { on -> vm.updateNotifications { it.copy(lateReminder = on) } }
    SettingSwitch(
        "⏱️", "Fin del descanso",
        "Cuenta atrás y aviso con sonido aunque tengas la pantalla apagada",
        n.restAlert,
    ) { on -> vm.updateNotifications { it.copy(restAlert = on) } }

    if (n.restAlert && !canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Row(Modifier.fillMaxWidth().padding(start = 34.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Para que el aviso llegue en el segundo exacto, permite las alarmas puntuales.",
                Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = {
                runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                }
            }) { Text("Permitir") }
        }
    }

    if (pickTime) {
        val state = rememberTimePickerState(n.reminderHour, n.reminderMinute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            title = { Text("Hora del recordatorio") },
            text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state) } },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateNotifications { it.copy(reminderHour = state.hour, reminderMinute = state.minute) }
                    pickTime = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text("Cancelar") } },
        )
    }
}

private fun hasPermission(ctx: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
