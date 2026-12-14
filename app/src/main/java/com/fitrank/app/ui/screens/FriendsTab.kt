package com.fitrank.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.data.PlayerCard
import com.fitrank.app.logic.FriendRow
import com.fitrank.app.logic.Social
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.RankEmblem
import com.fitrank.app.ui.components.SectionTitle
import com.fitrank.app.ui.theme.Cyan
import com.fitrank.app.ui.theme.Danger
import com.fitrank.app.ui.theme.Display
import com.fitrank.app.ui.theme.Muted
import com.fitrank.app.ui.theme.SystemBlue
import java.time.LocalDate

private fun copy(ctx: Context, text: String) {
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Código FitRank", text))
    Toast.makeText(ctx, "Código copiado", Toast.LENGTH_SHORT).show()
}

private fun ago(millis: Long?): String {
    millis ?: return "sin actualizar"
    val m = (System.currentTimeMillis() - millis) / 60_000
    return when {
        m < 1 -> "actualizado ahora"
        m < 60 -> "actualizado hace $m min"
        m < 60 * 24 -> "actualizado hace ${m / 60} h"
        else -> "actualizado hace ${m / (60 * 24)} d"
    }
}

@Composable
fun FriendsTab(vm: AppViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    val ui by vm.socialUi.collectAsStateWithLifecycle()
    val s = data.social

    LaunchedEffect(s.joined) { if (s.joined) vm.refreshFriends() }

    when {
        !vm.socialAvailable -> Unavailable()
        !s.joined -> JoinScreen(defaultName = s.nickname.ifBlank { data.profile.name }, busy = ui.busy, error = ui.error, onJoin = vm::joinSocial, onEdit = vm::clearSocialError)
        else -> Leaderboard(vm)
    }

    ui.preview?.let { p ->
        AlertDialog(
            onDismissRequest = vm::cancelAddFriend,
            title = { Text("¿Añadir a ${p.nickname}?") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    RankEmblem(Social.rankOf(p), 96.dp)
                    Text(p.nickname, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    if (p.title.isNotBlank()) Text(p.title, color = Cyan, style = MaterialTheme.typography.bodySmall)
                    Text("Nivel ${p.level} · ${Social.rankOf(p).label}", color = Muted)
                    Spacer(Modifier.height(8.dp))
                    Text("Os veréis mutuamente en la clasificación.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            },
            confirmButton = { Button(onClick = vm::confirmAddFriend) { Text("Añadir amigo") } },
            dismissButton = { TextButton(onClick = vm::cancelAddFriend) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Unavailable() {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🤝", fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text("Ranking con amigos", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(
            "Muy pronto podrás competir con tus amigos por la XP de cada semana.",
            textAlign = TextAlign.Center, color = Muted,
        )
    }
}

@Composable
private fun JoinScreen(defaultName: String, busy: Boolean, error: String?, onJoin: (String) -> Unit, onEdit: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(Social.cleanNickname(defaultName)) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            AppCard(glow = true) {
                Text("⚔️", fontSize = 40.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(
                    "COMPITE CON TUS AMIGOS", fontFamily = Display, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally), color = Cyan,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Añade a tus amigos con un código y mirad quién gana más XP cada semana. Te avisaremos si alguien te adelanta.",
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            AppCard {
                Text("Tu apodo en el ranking", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(20); onEdit() },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("p. ej. Nico_Gym") },
                    supportingText = { Text("Lo verán tus amigos. Mejor no uses tu nombre completo.") },
                    isError = error != null,
                )
                Spacer(Modifier.height(8.dp))
                Text("Qué se comparte", fontWeight = FontWeight.SemiBold)
                Text(
                    "Solo tu apodo, nivel, rango, título, racha y XP. Tus entrenos, tu peso y tus datos de salud nunca salen del teléfono. " +
                        "Puedes salir y borrar todo del servidor cuando quieras.",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
                TextButton(onClick = { openUrl(ctx, Links.PRIVACY) }, contentPadding = PaddingValues(0.dp)) {
                    Text("Política de privacidad", style = MaterialTheme.typography.bodySmall)
                }
                error?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onJoin(name) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    else Text("Unirme al ranking")
                }
            }
        }
    }
}

@Composable
private fun Leaderboard(vm: AppViewModel) {
    val ctx = LocalContext.current
    val data by vm.data.collectAsStateWithLifecycle()
    val ui by vm.socialUi.collectAsStateWithLifecycle()
    val s = data.social
    val today = LocalDate.now()
    var mode by remember { mutableStateOf(Social.Mode.WEEK) }
    var codeInput by remember { mutableStateOf("") }
    var removing by remember { mutableStateOf<PlayerCard?>(null) }
    var renaming by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val me = Social.myCard(data, today)
    val rows = Social.leaderboard(me, s.friends, mode, today)

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("TU CÓDIGO", style = MaterialTheme.typography.labelSmall, color = Muted, letterSpacing = 2.sp)
                        Text(s.friendCode.orEmpty(), fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = 4.sp, color = Cyan, maxLines = 1, softWrap = false)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { copy(ctx, s.friendCode.orEmpty()) }, modifier = Modifier.weight(1f)) { Text("Copiar") }
                    Button(onClick = { vm.inviteIntent()?.let { runCatching { ctx.startActivity(it) } } }, modifier = Modifier.weight(1f)) { Text("Invitar amigos") }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6); vm.clearSocialError() },
                        singleLine = true, modifier = Modifier.weight(1f),
                        placeholder = { Text("Código de un amigo") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { vm.lookupFriend(codeInput) }),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { vm.lookupFriend(codeInput) }, enabled = !ui.busy && codeInput.length == 6) {
                        if (ui.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White) else Text("Añadir")
                    }
                }
                ui.error?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp)) }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Social.Mode.entries.forEach { m ->
                    FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                    Spacer(Modifier.width(8.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(ago(s.lastFetchMillis), style = MaterialTheme.typography.labelSmall, color = Muted)
                if (ui.refreshing) CircularProgressIndicator(Modifier.padding(start = 8.dp).size(20.dp), strokeWidth = 2.dp)
                else IconButton(onClick = { vm.refreshFriends(force = true) }) { Icon(Icons.Default.Refresh, "Actualizar") }
            }
        }
        items(rows, key = { it.card.uid.ifBlank { "me" } }) { r -> FriendRowItem(r, mode) { removing = r.card } }
        if (s.friends.isEmpty()) item {
            AppCard {
                Text("Aún no tienes amigos en tu clasificación", fontWeight = FontWeight.Bold)
                Text(
                    "Pulsa «Invitar» para mandarles tu código por WhatsApp o donde quieras. Cuando lo añadan, apareceréis los dos aquí.",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                if (mode == Social.Mode.WEEK) "La XP semanal es la de tus entrenos desde el lunes; se reinicia cada semana." else "XP total acumulada desde que empezaste.",
                style = MaterialTheme.typography.bodySmall, color = Muted,
            )
            Spacer(Modifier.height(12.dp))
            SectionTitle("Tu perfil en el ranking")
            Row {
                TextButton(onClick = { renaming = true }) { Text("Cambiar apodo (${s.nickname})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            TextButton(onClick = { leaving = true }) { Text("Salir del ranking y borrar mis datos", color = Danger) }
        }
    }

    removing?.let { f ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("¿Quitar a ${f.nickname}?") },
            text = { Text("Dejaréis de veros en la clasificación. Podéis volver a añadiros con el código.") },
            confirmButton = { TextButton(onClick = { vm.removeFriend(f.uid); removing = null }) { Text("Quitar", color = Danger) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancelar") } },
        )
    }
    if (renaming) {
        var name by remember { mutableStateOf(s.nickname) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Tu apodo") },
            text = { OutlinedTextField(name, { name = it.take(20) }, singleLine = true, isError = Social.nicknameError(name) != null) },
            confirmButton = {
                TextButton(onClick = { vm.renameSocial(name); renaming = false }, enabled = Social.nicknameError(name) == null) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Cancelar") } },
        )
    }
    if (leaving) AlertDialog(
        onDismissRequest = { leaving = false },
        title = { Text("¿Salir del ranking?") },
        text = { Text("Se borrarán del servidor tu apodo, tu código, tus amistades y tu XP publicada. Tu progreso en el teléfono no se toca.") },
        confirmButton = { TextButton(onClick = { vm.leaveSocial(); leaving = false }) { Text("Salir y borrar", color = Danger) } },
        dismissButton = { TextButton(onClick = { leaving = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun FriendRowItem(r: FriendRow, mode: Social.Mode, onRemove: () -> Unit) {
    val rank = Social.rankOf(r.card)
    val medal = when (r.position) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> "${r.position}" }
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth()
            .background(if (r.isMe) SystemBlue.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer, shape)
            .then(if (r.isMe) Modifier.border(1.dp, Cyan.copy(alpha = 0.6f), shape) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(medal, Modifier.width(34.dp), fontWeight = FontWeight.Bold, fontSize = if (r.position <= 3) 22.sp else 16.sp)
        RankEmblem(rank, 40.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                r.card.nickname + if (r.isMe) " (tú)" else "",
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val streak = if (r.card.streak > 0) " · 🔥${r.card.streak}" else ""
            Text("Nv ${r.card.level} · ${rank.label}$streak", style = MaterialTheme.typography.bodySmall, color = rank.color)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("${"%,d".format(java.util.Locale("es", "ES"), r.score)} XP", fontWeight = FontWeight.Bold, color = if (r.isMe) Cyan else Color.Unspecified)
            if (mode == Social.Mode.WEEK && !r.isMe && r.score == 0) Text("sin entrenar", style = MaterialTheme.typography.labelSmall, color = Muted)
        }
        if (!r.isMe) TextButton(onClick = onRemove, contentPadding = PaddingValues(0.dp), modifier = Modifier.width(32.dp)) { Text("⋮", color = Muted) }
        else Spacer(Modifier.width(32.dp))
    }
}
