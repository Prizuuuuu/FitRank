package com.fitrank.app.share

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fitrank.app.data.AppData
import com.fitrank.app.ui.components.SystemButton
import com.fitrank.app.ui.theme.Cyan
import com.fitrank.app.ui.theme.Navy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Vista previa de la tarjeta con botones para compartir o guardar en la galería. */
@Composable
fun ShareCardDialog(card: ShareCard, data: AppData, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val bitmap by produceState<android.graphics.Bitmap?>(null, card) {
        value = withContext(Dispatchers.Default) { ShareCardRenderer(ctx).render(card, data) }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = Navy, shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().aspectRatio(ShareCardRenderer.W / ShareCardRenderer.H.toFloat()), contentAlignment = Alignment.Center) {
                    val b = bitmap
                    if (b == null) CircularProgressIndicator(color = Cyan)
                    else Image(b.asImageBitmap(), "Tarjeta para compartir", Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
                }
                Spacer(Modifier.height(14.dp))
                SystemButton("Compartir", {
                    val b = bitmap ?: return@SystemButton
                    scope.launch {
                        val uri = withContext(Dispatchers.IO) { Sharing.cacheImage(ctx, b, card.fileName) }
                        runCatching { ctx.startActivity(Sharing.shareIntent(uri)) }
                    }
                }, Modifier.fillMaxWidth(), enabled = bitmap != null, icon = "⇪")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (Sharing.canSaveToGallery()) TextButton(onClick = {
                        val b = bitmap ?: return@TextButton
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { Sharing.saveToGallery(ctx, b, card.fileName) }
                            Toast.makeText(ctx, if (ok) "Guardada en Imágenes/FitRank" else "No se pudo guardar", Toast.LENGTH_SHORT).show()
                        }
                    }, enabled = bitmap != null) {
                        Icon(Icons.Default.Download, null); Spacer(Modifier.width(6.dp)); Text("Guardar")
                    } else Spacer(Modifier)
                    TextButton(onClick = onDismiss) { Text("Cerrar") }
                }
            }
        }
    }
}

/** Botón pequeño "Compartir" para usar en distintas pantallas. */
@Composable
fun ShareButton(text: String = "Compartir", modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        Icon(Icons.Default.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(text)
    }
}
