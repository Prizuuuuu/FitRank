package com.fitrank.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitrank.app.SystemEvent
import com.fitrank.app.SystemEvent.ToastKind
import com.fitrank.app.logic.Rank
import com.fitrank.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Capa por encima de toda la app que muestra el primer evento de la cola. */
@Composable
fun SystemOverlay(
    events: List<SystemEvent>,
    onConsume: (Long) -> Unit,
    onClaimQuest: (SystemEvent.DailyQuestComplete) -> Unit,
    onShown: (SystemEvent) -> Unit = {},
    onShareLevelUp: ((SystemEvent.LevelUp) -> Unit)? = null,
) {
    val head = events.firstOrNull() ?: return
    key(head.id) {
        LaunchedEffect(Unit) { onShown(head) }
        when (head) {
            is SystemEvent.Toast -> SystemToast(head) { onConsume(head.id) }
            is SystemEvent.LevelUp -> LevelUpCelebration(head, onShare = onShareLevelUp?.let { f -> { f(head) } }) { onConsume(head.id) }
            is SystemEvent.DailyQuestComplete -> DailyQuestCelebration(head) { onClaimQuest(head) }
        }
    }
}

// =====================================================================
// Pop-up (toast) del sistema
// =====================================================================

private fun ToastKind.accent(): Color = when (this) {
    ToastKind.MISION -> Online
    ToastKind.LOGRO -> Color(0xFFFFC94D)
    ToastKind.RECORD -> Color(0xFFFF7AD9)
    ToastKind.EJERCICIO -> Cyan
    ToastKind.INFO -> SystemBlue
}

private fun ToastKind.header(): String = when (this) {
    ToastKind.MISION -> "[ Misión ]"
    ToastKind.LOGRO -> "[ Logro ]"
    ToastKind.RECORD -> "[ Récord ]"
    ToastKind.EJERCICIO -> "[ Tarea ]"
    ToastKind.INFO -> "[ Sistema ]"
}

@Composable
fun SystemToast(toast: SystemEvent.Toast, durationMs: Long = 2600, onDone: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(1f) }
    val accent = toast.kind.accent()

    fun close() = scope.launch { visible = false; delay(350); onDone() }

    LaunchedEffect(Unit) {
        visible = true
        progress.animateTo(0f, tween(durationMs.toInt(), easing = LinearEasing))
        close()
    }

    Box(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible,
            enter = slideInVertically(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)) { -it * 2 } + fadeIn() + scaleIn(initialScale = 0.85f),
            exit = slideOutVertically { -it * 2 } + fadeOut(),
        ) {
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier.fillMaxWidth()
                    .shadow(20.dp, shape, ambientColor = accent, spotColor = accent)
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(Color(0xFA10244A), Color(0xFA081228))))
                    .border(1.5.dp, Brush.horizontalGradient(listOf(accent, Cyan, accent)), shape)
                    .clickable { close() },
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    PulsingIcon(toast.icon, accent)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        SystemLabel(toast.kind.header(), color = accent, style = MaterialTheme.typography.labelSmall, spacing = 2f)
                        Text(toast.title, color = Ice, fontWeight = FontWeight.Bold, maxLines = 2)
                        Text(toast.message, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                    if (toast.xp > 0) {
                        val scale by animateFloatAsState(if (visible) 1f else 0.3f, spring(dampingRatio = 0.35f, stiffness = 300f), label = "xp")
                        Text(
                            "+${toast.xp}\nXP", Modifier.scale(scale), color = accent, fontFamily = Display, fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center, fontSize = 16.sp, lineHeight = 18.sp,
                        )
                    }
                }
                // Barra de tiempo restante
                Box(Modifier.fillMaxWidth(progress.value).height(3.dp).background(Brush.horizontalGradient(listOf(accent, Cyan))))
            }
        }
    }
}

@Composable
private fun PulsingIcon(icon: String, color: Color) {
    val t = rememberInfiniteTransition(label = "pulse")
    val glow by t.animateFloat(0.25f, 0.7f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "glow")
    Box(
        Modifier.size(46.dp)
            .drawBehind { drawCircle(Brush.radialGradient(listOf(color.copy(alpha = glow), Color.Transparent)), radius = size.minDimension * 0.75f) }
            .clip(CircleShape).background(Navy).border(1.5.dp, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(icon, fontSize = 22.sp, color = color) }
}

// =====================================================================
// Efectos: rayos de luz y confeti
// =====================================================================

/** Rayos de luz girando detrás de una recompensa. */
@Composable
fun LightRays(color: Color, modifier: Modifier = Modifier, rays: Int = 14) {
    val t = rememberInfiniteTransition(label = "rays")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "angle")
    Canvas(modifier) {
        val c = center
        val r = size.maxDimension * 0.75f
        rotate(angle, c) {
            for (i in 0 until rays) {
                val a0 = (i * 2 * PI / rays).toFloat()
                val a1 = a0 + (PI / rays * 0.7).toFloat()
                val path = Path().apply {
                    moveTo(c.x, c.y)
                    lineTo(c.x + r * cos(a0), c.y + r * sin(a0))
                    lineTo(c.x + r * cos(a1), c.y + r * sin(a1))
                    close()
                }
                drawPath(path, Brush.radialGradient(listOf(color.copy(alpha = 0.45f), Color.Transparent), center = c, radius = r))
            }
        }
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.5f), Color.Transparent), center = c, radius = r * 0.45f), r * 0.45f, c)
    }
}

private data class Particle(val angle: Float, val speed: Float, val color: Color, val size: Float, val spin: Float, val delay: Float, val wobble: Float, val rect: Boolean)

private val confettiColors = listOf(Cyan, SystemBlue, Online, Color(0xFFFFC94D), Color(0xFFFF7AD9), Color.White, Color(0xFFB98BFF))

/** Explosiones de confeti que se repiten desde el centro superior. */
@Composable
fun Confetti(modifier: Modifier = Modifier, count: Int = 90, bursts: Int = 3) {
    val particles = remember {
        val rnd = Random(7)
        List(count) {
            Particle(
                angle = (-PI / 2 + (rnd.nextFloat() - 0.5f) * PI * 1.3).toFloat(),
                speed = 600f + rnd.nextFloat() * 900f,
                color = confettiColors[rnd.nextInt(confettiColors.size)],
                size = 6f + rnd.nextFloat() * 10f,
                spin = (rnd.nextFloat() - 0.5f) * 720f,
                delay = (it % bursts) * 0.9f + rnd.nextFloat() * 0.15f,
                wobble = rnd.nextFloat() * 6f,
                rect = rnd.nextBoolean(),
            )
        }
    }
    val time by produceState(0f) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { value = (it - start) / 1_000_000_000f }
    }
    Canvas(modifier) {
        val origin = Offset(size.width / 2, size.height * 0.38f)
        val gravity = 1400f
        particles.forEach { p ->
            val life = 2.7f
            val t = ((time - p.delay) % (bursts * 0.9f + 1.2f))
            if (t < 0f || t > life) return@forEach
            val x = origin.x + cos(p.angle) * p.speed * t + sin(t * p.wobble) * 18f
            val y = origin.y + sin(p.angle) * p.speed * t + 0.5f * gravity * t * t
            val alpha = (1f - t / life).coerceIn(0f, 1f)
            rotate(p.spin * t, Offset(x, y)) {
                if (p.rect) drawRect(p.color.copy(alpha = alpha), Offset(x - p.size / 2, y - p.size / 4), Size(p.size, p.size / 2))
                else drawCircle(p.color.copy(alpha = alpha), p.size / 2.5f, Offset(x, y))
            }
        }
    }
}

// =====================================================================
// Celebración: misión diaria completada
// =====================================================================

@Composable
fun DailyQuestCelebration(event: SystemEvent.DailyQuestComplete, onClaim: () -> Unit) {
    val appear = remember { Animatable(0f) }
    val titleScale = remember { Animatable(0f) }
    var shownObjectives by remember { mutableIntStateOf(0) }
    var counting by remember { mutableStateOf(false) }
    var claimed by remember { mutableStateOf(false) }
    val total = event.earnedXp + event.bonusXp
    val xpShown by animateIntAsState(if (counting) total else 0, tween(1400, easing = FastOutSlowInEasing), label = "xp")
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        launch { appear.animateTo(1f, tween(400)) }
        delay(250)
        titleScale.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 220f))
        for (i in 1..event.objectives.size) { delay(220); shownObjectives = i }
        delay(250)
        counting = true
    }

    FullScreenScrim(appear.value) {
        LightRays(Online, Modifier.fillMaxSize())
        Confetti(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SystemLabel("◈ Notificación del sistema", color = Cyan, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(10.dp))
            SystemLabel("Misión diaria ${event.questNumber}", color = Ice, style = MaterialTheme.typography.titleMedium, spacing = 3f)
            Spacer(Modifier.height(6.dp))
            Text(
                "¡COMPLETADA!", Modifier.scale(titleScale.value),
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 38.sp), color = Online,
            )
            Spacer(Modifier.height(22.dp))
            AppCard(glow = true) {
                event.objectives.forEachIndexed { i, o ->
                    AnimatedVisibility(i < shownObjectives, enter = slideInHorizontally { -it } + fadeIn()) {
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("✓", color = Online, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(o, color = Ice, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalLine()
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🎁", fontSize = 34.sp, modifier = Modifier.scale(if (counting) 1f + (xpShown % 7) * 0.012f else 1f))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        SystemLabel("Recompensa", color = Muted)
                        Text("+$xpShown XP", fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 28.sp, color = Cyan)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    Badge("Bonus +${event.bonusXp} XP", Color(0xFFFFC94D))
                    Spacer(Modifier.width(8.dp))
                    Badge("🔥 Racha ${event.questStreak} ${if (event.questStreak == 1) "día" else "días"}", Color(0xFFFF7A3D))
                }
            }
            Spacer(Modifier.height(26.dp))
            AnimatedVisibility(xpShown == total && counting, enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn()) {
                val pulse = rememberInfiniteTransition(label = "btn").animateFloat(1f, 1.05f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "s")
                SystemButton(
                    if (claimed) "Reclamado" else "Reclamar recompensa",
                    {
                        if (!claimed) {
                            claimed = true
                            scope.launch { delay(250); onClaim() }
                        }
                    },
                    Modifier.fillMaxWidth().scale(pulse.value),
                    icon = "🎁",
                )
            }
        }
    }
}

// =====================================================================
// Celebración: subida de nivel / nuevo rango
// =====================================================================

@Composable
fun LevelUpCelebration(event: SystemEvent.LevelUp, onShare: (() -> Unit)? = null, onContinue: () -> Unit) {
    val appear = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0f) }
    var counting by remember { mutableStateOf(false) }
    val level by animateIntAsState(if (counting) event.to else event.from, tween(900), label = "lvl")
    val color = event.rank.color

    LaunchedEffect(Unit) {
        launch { appear.animateTo(1f, tween(350)) }
        delay(200)
        emblemScale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 180f))
        counting = true
    }
    val t = rememberInfiniteTransition(label = "float")
    val float by t.animateFloat(-6f, 6f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "f")

    FullScreenScrim(appear.value) {
        LightRays(color, Modifier.fillMaxSize(), rays = 18)
        if (event.rankChanged) Confetti(Modifier.fillMaxSize(), count = 110)
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SystemLabel("◈ Notificación del sistema", color = Cyan, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                if (event.rankChanged) "¡NUEVO RANGO!" else "¡HAS SUBIDO\nDE NIVEL!",
                textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineMedium, color = Ice,
            )
            Spacer(Modifier.height(18.dp))
            RankEmblem(event.rank, 190.dp, Modifier.scale(emblemScale.value).offset(y = float.dp))
            Spacer(Modifier.height(12.dp))
            if (event.rankChanged) {
                Text(event.rank.label.uppercase(), style = MaterialTheme.typography.headlineSmall, color = color)
                Text("Título desbloqueado: ${event.rank.title}", color = Cyan, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
            }
            SystemLabel("Nivel", color = Muted, style = MaterialTheme.typography.labelLarge)
            Text(level.toString().padStart(4, '0'), fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 52.sp, color = Ice)
            Text(event.rank.motto, color = Muted)
            Spacer(Modifier.height(28.dp))
            AnimatedVisibility(level == event.to && counting, enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SystemButton("Continuar", onContinue, Modifier.fillMaxWidth())
                    if (onShare != null) {
                        Spacer(Modifier.height(10.dp))
                        com.fitrank.app.share.ShareButton(if (event.rankChanged) "Presumir mi nuevo rango" else "Compartir", onClick = onShare)
                    }
                }
            }
        }
    }
}

// =====================================================================
// Piezas compartidas
// =====================================================================

@Composable
private fun FullScreenScrim(alpha: Float, content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize()
            .background(Color(0xFF020611).copy(alpha = 0.92f * alpha))
            // Bloquea los toques a la app de debajo.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        content = content,
    )
}

@Composable
private fun Badge(text: String, color: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.15f)).border(1.dp, color, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) { Text(text, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium) }
}

@Composable
private fun HorizontalLine() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, SystemBlue, Color.Transparent))))
}
