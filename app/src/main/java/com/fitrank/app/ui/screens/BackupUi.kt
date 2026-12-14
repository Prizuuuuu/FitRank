package com.fitrank.app.ui.screens

import android.widget.Toast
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.data.Backup
import com.fitrank.app.data.BackupFile
import com.fitrank.app.data.ES
import com.fitrank.app.logic.Gamification
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.Amber
import com.fitrank.app.ui.components.RankEmblem
import com.fitrank.app.ui.components.SectionTitle
import com.fitrank.app.ui.theme.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun fmtDate(millis: Long) =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ofPattern("d MMM yyyy", ES))

/** Lanzador del selector de archivos para restaurar una copia. */
@Composable
fun rememberRestoreLauncher(vm: AppViewModel): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { vm.readBackup(it) } }
    // Algunos gestores de archivos no marcan los .json como application/json: se aceptan también otros tipos.
    return { launcher.launch(arrayOf("application/json", "application/octet-stream", "text/*", "*/*")) }
}

/** Diálogo de confirmación de restauración y avisos (se coloca en la raíz de la app). */
@Composable
fun BackupDialogs(vm: AppViewModel) {
    val ctx = LocalContext.current
    val preview by vm.importPreview.collectAsStateWithLifecycle()
    val message by vm.backupMessage.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show(); vm.clearBackupMessage() }
    }
    preview?.let { file -> ImportConfirmDialog(file, replacing = vm.data.value.profile.onboarded, onConfirm = vm::confirmImport, onCancel = vm::cancelImport) }
}

@Composable
private fun ImportConfirmDialog(file: BackupFile, replacing: Boolean, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val d = file.data
    val info = Gamification.levelInfo(d.xp)
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Navy,
        title = { Text("Restaurar copia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RankEmblem(info.rank, 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(d.profile.name.ifBlank { "Jugador" }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Nivel ${info.level} · ${info.rank.label}", color = info.rank.color, fontWeight = FontWeight.Bold)
                    }
                }
                Text("${d.logs.size} entrenos · ${d.routines.size} rutinas · ${d.unlockedAchievements.size} logros", style = MaterialTheme.typography.bodySmall)
                if (file.exportedAt > 0) Text("Copia del ${fmtDate(file.exportedAt)}", style = MaterialTheme.typography.bodySmall, color = Muted)
                if (replacing) Text(
                    "Tus datos actuales se reemplazarán. Podrás deshacerlo desde Ajustes → Copia de seguridad.",
                    style = MaterialTheme.typography.bodySmall, color = Amber,
                )
            }
        },
        confirmButton = { com.fitrank.app.ui.components.SystemButton("Restaurar", onConfirm, icon = "💾") },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar") } },
    )
}

/** Sección de Ajustes: guardar, enviar y restaurar copias. */
@Composable
fun BackupSection(vm: AppViewModel) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val data by vm.data.collectAsStateWithLifecycle()
    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { vm.exportBackup(it) }
    }
    val restore = rememberRestoreLauncher(vm)
    var confirmUndo by remember { mutableStateOf(false) }

    SectionTitle("Copia de seguridad")
    AppCard {
        val last = data.lastBackupMillis
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("💾", fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (last == null) "Aún no has hecho ninguna copia" else "Última copia: ${fmtDate(last)}", fontWeight = FontWeight.Bold,
                    color = if (last == null) Amber else Ice)
                Text("Guarda tus datos en un archivo para no perderlos si cambias de teléfono o desinstalas la app.",
                    style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
        Spacer(Modifier.height(12.dp))
        com.fitrank.app.ui.components.SystemButton("Guardar copia", { createLauncher.launch(Backup.fileName()) }, Modifier.fillMaxWidth(), icon = "💾")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                scope.launch { vm.backupShareIntent()?.let { runCatching { ctx.startActivity(it) } } }
            }, modifier = Modifier.weight(1f)) { Text("Enviar a Drive…") }
            OutlinedButton(onClick = restore, modifier = Modifier.weight(1f)) { Text("Restaurar") }
        }
        if (vm.canUndoImport()) TextButton(onClick = { confirmUndo = true }) { Text("Deshacer la última restauración") }
        Spacer(Modifier.height(4.dp))
        Text(
            "Además, Android guarda tus datos automáticamente en tu copia de Google si la tienes activada en los ajustes del teléfono.",
            style = MaterialTheme.typography.labelSmall, color = Muted,
        )
    }
    if (confirmUndo) AlertDialog(
        onDismissRequest = { confirmUndo = false },
        title = { Text("¿Deshacer la restauración?") },
        text = { Text("Se recuperarán los datos que tenías antes de restaurar la última copia.") },
        confirmButton = { TextButton(onClick = { vm.undoImport(); confirmUndo = false }) { Text("Deshacer") } },
        dismissButton = { TextButton(onClick = { confirmUndo = false }) { Text("Cancelar") } },
    )
}
