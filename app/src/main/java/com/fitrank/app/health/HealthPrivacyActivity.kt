package com.fitrank.app.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.SectionTitle
import com.fitrank.app.ui.theme.Abyss
import com.fitrank.app.ui.theme.Cyan
import com.fitrank.app.ui.theme.FitRankTheme
import com.fitrank.app.ui.theme.Muted

/**
 * Explica qué hace FitRank con los datos de Health Connect. Android la abre desde el diálogo
 * de permisos y desde Ajustes > Privacidad (es obligatoria para poder pedir esos permisos).
 */
class HealthPrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FitRankTheme { HealthPrivacyScreen(onClose = ::finish) } }
    }
}

@Composable
fun HealthPrivacyScreen(onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Abyss).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
    ) {
        Text("FitRank y tus datos de salud", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Cyan)
        Spacer(Modifier.height(12.dp))
        Text(
            "FitRank usa Health Connect solo para que tus entrenos, tu peso y tus pasos estén iguales en todas tus apps de salud.",
            style = MaterialTheme.typography.bodyMedium,
        )
        SectionTitle("Qué se lee")
        AppCard {
            Item("⚖️", "Peso", "Para mostrar tu evolución y tu meta, aunque te peses con otra app o una báscula.")
            Item("👣", "Pasos", "Para completar el hábito «Camina 20 minutos» de la misión diaria.")
        }
        SectionTitle("Qué se escribe")
        AppCard {
            Item("🏋️", "Entrenamientos", "Cada entreno terminado se guarda como «Entrenamiento de fuerza», con su duración.")
            Item("⚖️", "Peso", "El peso que registras en FitRank.")
        }
        SectionTitle("Tu privacidad")
        AppCard {
            Item("📱", "Solo en tu teléfono", "Los datos de salud se guardan en el dispositivo. FitRank nunca los envía a ningún servidor, ni siquiera al ranking con amigos.")
            Item("🚫", "Sin publicidad", "Los datos de salud nunca se usan para anuncios ni se venden.")
            Item("🔓", "Tú decides", "Puedes quitar los permisos cuando quieras desde Health Connect o desconectar en Perfil > Health Connect.")
        }
        Spacer(Modifier.height(12.dp))
        val ctx = androidx.compose.ui.platform.LocalContext.current
        TextButton(onClick = { com.fitrank.app.ui.screens.openUrl(ctx, com.fitrank.app.ui.screens.Links.PRIVACY) }) {
            Text("Leer la política de privacidad completa")
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Entendido") }
    }
}

@Composable
private fun Item(icon: String, title: String, text: String) {
    Row(Modifier.padding(vertical = 6.dp)) {
        Text(icon)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(text, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}
