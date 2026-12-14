package com.fitrank.app.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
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
import com.fitrank.app.data.HealthSettings
import com.fitrank.app.health.HealthAvailability
import com.fitrank.app.health.HealthGateways
import com.fitrank.app.health.HealthPermissions
import com.fitrank.app.logic.HealthSync
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.SectionTitle
import com.fitrank.app.ui.theme.Danger
import com.fitrank.app.ui.theme.Muted
import com.fitrank.app.ui.theme.Online
import java.text.DateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

private fun launch(ctx: Context, vararg intents: Intent) {
    for (i in intents) if (runCatching { ctx.startActivity(i) }.isSuccess) return
}

private fun lastSyncText(h: HealthSettings): String {
    val t = h.lastSyncMillis ?: return "Aún no se ha sincronizado"
    val mins = (System.currentTimeMillis() - t) / 60_000
    return when {
        mins < 1 -> "Sincronizado hace un momento"
        mins < 60 -> "Sincronizado hace $mins min"
        else -> "Sincronizado: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale("es", "ES")).format(Date(t))
    }
}

@Composable
fun HealthConnectSection(vm: AppViewModel) {
    val ctx = LocalContext.current
    val data by vm.data.collectAsStateWithLifecycle()
    val state by vm.healthState.collectAsStateWithLifecycle()
    val h = data.health

    // Los permisos se pueden cambiar desde Health Connect: se vuelven a leer al volver a la app.
    LifecycleResumeEffect(Unit) {
        vm.refreshHealth()
        onPauseOrDispose { }
    }
    val launcher = rememberLauncherForActivityResult(HealthPermissions.requestContract()) { vm.onHealthPermissionsResult(it) }
    val connect = { runCatching { launcher.launch(HealthPermissions.ALL) }.onFailure { launch(ctx, HealthGateways.manageIntent(ctx)) } }

    SectionTitle("Health Connect")
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("❤️", fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Conecta con tu salud", fontWeight = FontWeight.Bold)
                Text(
                    "Comparte tus entrenos con Google Fit, Samsung Health y otras apps, y trae tu peso y tus pasos.",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        val connected = h.enabled && state.granted.isNotEmpty() && state.availability == HealthAvailability.AVAILABLE
        when {
            state.availability == null -> {}
            state.availability == HealthAvailability.UNAVAILABLE -> {
                Text(
                    "Necesitas la app Health Connect (en Android 14 o superior ya viene incluida).",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { launch(ctx, HealthGateways.installIntent(ctx), HealthGateways.installWebIntent()) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Instalar Health Connect") }
            }
            state.availability == HealthAvailability.NEEDS_UPDATE -> {
                Text("Tu versión de Health Connect es antigua.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { launch(ctx, HealthGateways.installIntent(ctx), HealthGateways.installWebIntent()) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Actualizar Health Connect") }
            }
            !connected -> {
                DataRow("🏋️", "Entrenos", "FitRank → Health Connect", null)
                DataRow("⚖️", "Peso", "En los dos sentidos", null)
                DataRow("👣", "Pasos", "Completan el hábito «Camina» al llegar a ${HealthSync.STEP_GOAL}", null)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { connect() }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (h.enabled) "Conceder permisos" else "Conectar")
                }
                if (h.enabled) {
                    TextButton(onClick = { vm.disconnectHealth() }, modifier = Modifier.fillMaxWidth()) { Text("Desconectar") }
                }
            }
            else -> {
                val g = state.granted
                DataRow("🏋️", "Entrenos", "Se guardan como «Entrenamiento de fuerza»", HealthPermissions.WRITE_EXERCISE in g)
                DataRow(
                    "⚖️", "Peso",
                    "Lo que registres aquí y lo de tu báscula",
                    HealthPermissions.WRITE_WEIGHT in g || HealthPermissions.READ_WEIGHT in g,
                )
                val steps = h.steps.takeIf { h.stepsDate == LocalDate.now().toString() }
                DataRow(
                    "👣", "Pasos de hoy",
                    if (steps != null) "%,d".format(Locale("es", "ES"), steps) + " / " + "%,d".format(Locale("es", "ES"), HealthSync.STEP_GOAL) else "Sin datos todavía",
                    HealthPermissions.READ_STEPS in g,
                )
                if (g.size < HealthPermissions.ALL.size) {
                    TextButton(onClick = { connect() }) { Text("Conceder los permisos que faltan") }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (state.syncing) "Sincronizando…" else lastSyncText(h),
                        Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                    if (state.syncing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
                state.error?.let {
                    Text("No se pudo completar: $it", style = MaterialTheme.typography.bodySmall, color = Danger)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.syncHealth(force = true) }, enabled = !state.syncing, modifier = Modifier.weight(1f)) {
                        Text("Sincronizar")
                    }
                    OutlinedButton(onClick = { launch(ctx, HealthGateways.manageIntent(ctx)) }, modifier = Modifier.weight(1f)) {
                        Text("Permisos")
                    }
                }
                TextButton(onClick = { vm.disconnectHealth() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Desconectar", color = Muted)
                }
            }
        }
    }
}

@Composable
private fun DataRow(icon: String, title: String, subtitle: String, ok: Boolean?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 18.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        when (ok) {
            true -> Text("✓", color = Online, fontWeight = FontWeight.Bold)
            false -> Text("—", color = Muted)
            null -> {}
        }
    }
}

