package com.fitrank.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitrank.app.health.HealthPrivacyActivity
import com.fitrank.app.ui.components.SectionTitle
import com.fitrank.app.ui.theme.Muted

object Links {
    const val PRIVACY = "https://prizuuuuu.github.io/FitRank/privacidad.html"
    const val CONTACT = "https://github.com/Prizuuuuu/FitRank/issues"
}

fun openUrl(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun versionName(ctx: Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"

@Composable
fun AboutSection() {
    val ctx = LocalContext.current
    var licenses by remember { mutableStateOf(false) }
    SectionTitle("Acerca de")
    LinkRow("🛡️", "Política de privacidad", "Tus datos se quedan en tu teléfono") { openUrl(ctx, Links.PRIVACY) }
    LinkRow("❤️", "Privacidad de los datos de salud", "Qué hace FitRank con Health Connect") {
        ctx.startActivity(Intent(ctx, HealthPrivacyActivity::class.java))
    }
    LinkRow("💬", "Sugerencias y errores", "Escríbenos en GitHub") { openUrl(ctx, Links.CONTACT) }
    LinkRow("📄", "Licencias", "Fuentes y bibliotecas de código abierto") { licenses = true }
    Text(
        "FitRank ${versionName(ctx)} · Hecho con 💙 para entrenar mejor",
        Modifier.fillMaxWidth().padding(top = 8.dp),
        style = MaterialTheme.typography.bodySmall, color = Muted,
    )
    if (licenses) AlertDialog(
        onDismissRequest = { licenses = false },
        title = { Text("Licencias") },
        text = {
            Text(
                "• Fuente Orbitron — SIL Open Font License 1.1 (The Orbitron Project Authors).\n" +
                    "• Jetpack Compose, AndroidX, Glance y Health Connect — Apache License 2.0 (Google / The Android Open Source Project).\n" +
                    "• Kotlin y kotlinx.serialization — Apache License 2.0 (JetBrains).\n\n" +
                    "Los emblemas, ilustraciones, sonidos y la interfaz de FitRank son originales.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = { TextButton(onClick = { licenses = false }) { Text("Cerrar") } },
    )
}

@Composable
private fun LinkRow(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 20.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Text("›", color = Muted, fontSize = 20.sp)
    }
}
