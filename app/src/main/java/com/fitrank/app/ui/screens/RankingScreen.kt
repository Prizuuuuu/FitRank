package com.fitrank.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitrank.app.AppViewModel
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.Rank
import com.fitrank.app.ui.components.AppCard
import com.fitrank.app.ui.components.RankEmblem
import com.fitrank.app.ui.components.XpBar
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankingScreen(vm: AppViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    val today = LocalDate.now()
    val info = Gamification.levelInfo(data.xp)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("◈ RANKING") })
        TabRow(selectedTabIndex = tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("LIGA", letterSpacing = 1.sp, maxLines = 1) })
            Tab(tab == 1, { tab = 1 }, text = { Text("AMIGOS", letterSpacing = 1.sp, maxLines = 1) })
            Tab(tab == 2, { tab = 2 }, text = { Text("RANGOS", letterSpacing = 1.sp, maxLines = 1) })
            Tab(tab == 3, { tab = 3 }, text = { Text("LOGROS", letterSpacing = 1.sp, maxLines = 1) })
        }
        if (tab == 1) { FriendsTab(vm); return@Column }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (tab) {
                0 -> {
                    val league = Gamification.weeklyLeague(data, today, data.profile.name)
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RankEmblem(info.rank, 44.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("LIGA ${info.rank.label.uppercase()} · SEMANA ACTUAL", fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        }
                        Text(
                            "Compite por la XP ganada esta semana contra rivales virtuales de tu rango. Los 3 primeros suben al podio; la liga se reinicia cada lunes.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    itemsIndexed(league) { i, e ->
                        val medal = when (i) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${i + 1}" }
                        Row(
                            Modifier.fillMaxWidth()
                                .background(
                                    if (e.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    RoundedCornerShape(12.dp),
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(medal, Modifier.width(36.dp), fontWeight = FontWeight.Bold)
                            Text(e.name + if (e.isUser) " (tú)" else "", Modifier.weight(1f), fontWeight = if (e.isUser) FontWeight.Bold else FontWeight.Normal)
                            Text("${e.xp} XP", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                2 -> {
                    item {
                        AppCard {
                            RankEmblem(info.rank, 150.dp, Modifier.align(Alignment.CenterHorizontally))
                            Text(info.rank.label.uppercase(), Modifier.align(Alignment.CenterHorizontally), color = info.rank.color, style = MaterialTheme.typography.headlineSmall)
                            Text("${info.rank.title} · Nivel ${info.level}", Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            info.rank.next?.let {
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Siguiente: ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    RankEmblem(it, 28.dp, locked = true)
                                    Text(" ${it.label} en el nivel ${it.minLevel}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            XpBar(info)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Cómo ganar XP", fontWeight = FontWeight.Bold)
                        Text(
                            "• +50 por entreno completado\n• +10 por cada serie\n• +1 por cada 100 kg de volumen (máx. 150)\n• +100 por cada récord personal\n• +10 por semana de racha (máx. 100)",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    items(Rank.entries.reversed()) { r ->
                        val reached = info.level >= r.minLevel
                        Row(
                            Modifier.fillMaxWidth().alpha(if (reached) 1f else 0.7f)
                                .background(if (r == info.rank) r.color.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RankEmblem(r, 58.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.label, color = r.color, fontWeight = FontWeight.Bold)
                                Text("Desde nivel ${r.minLevel}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (r == info.rank) Text("ACTUAL", color = r.color, fontWeight = FontWeight.Bold)
                            else if (reached) Text("✓")
                        }
                    }
                }
                else -> {
                    item {
                        Text("${data.unlockedAchievements.size} / ${Gamification.achievements.size} logros desbloqueados", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                    }
                    items(Gamification.achievements) { a ->
                        val unlocked = a.id in data.unlockedAchievements
                        AppCard(Modifier.alpha(if (unlocked) 1f else 0.45f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (unlocked) a.emoji else "🔒", fontSize = 28.sp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(a.title, fontWeight = FontWeight.Bold)
                                    Text(a.description, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
