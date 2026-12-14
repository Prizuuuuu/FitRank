package com.fitrank.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.fitrank.app.ui.theme.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitrank.app.data.DAY_SHORT
import com.fitrank.app.data.Muscle
import com.fitrank.app.logic.LevelInfo

/** Título de sección: barra de acento + mayúsculas espaciadas. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(18.dp).background(Brush.verticalGradient(listOf(Cyan, SystemBlue))))
        Spacer(Modifier.width(10.dp))
        SystemLabel(text, style = MaterialTheme.typography.labelLarge, color = Ice)
    }
}

/** Texto en mayúsculas con espaciado amplio, estilo interfaz de sistema. */
@Composable
fun SystemLabel(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    color: Color = Muted,
    spacing: Float = 2.5f,
) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = style.copy(fontFamily = Display, fontWeight = FontWeight.Bold, letterSpacing = spacing.sp),
        color = color,
    )
}

/** Cabecera de una ventana: "◈ TÍTULO" y, opcionalmente, "● SISTEMA EN LÍNEA". */
@Composable
fun SystemHeader(title: String, status: String? = null, statusColor: Color = Online) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SystemLabel("◈ $title", Modifier.weight(1f), MaterialTheme.typography.labelLarge, Ice, 3f)
        if (status != null) {
            Box(Modifier.size(7.dp).background(statusColor, CircleShape))
            Spacer(Modifier.width(6.dp))
            SystemLabel(status, style = MaterialTheme.typography.labelSmall, color = statusColor, spacing = 2f)
        }
    }
    Spacer(Modifier.height(10.dp))
    HorizontalDivider(color = SystemBlue.copy(alpha = 0.35f))
    Spacer(Modifier.height(12.dp))
}

private val PanelShape = RoundedCornerShape(14.dp)

/**
 * Panel "holográfico": fondo azul translúcido, borde luminoso,
 * esquinas marcadas arriba y una línea de brillo en el borde superior.
 */
@Composable
fun AppCard(modifier: Modifier = Modifier, glow: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .then(if (glow) Modifier.shadow(18.dp, PanelShape, ambientColor = SystemBlue, spotColor = SystemBlue) else Modifier)
            .clip(PanelShape)
            .background(Brush.verticalGradient(listOf(Color(0xF0102449), Color(0xF00A1630), Color(0xF5081228))))
            .border(1.dp, Brush.verticalGradient(listOf(Cyan.copy(alpha = 0.55f), SystemBlue.copy(alpha = 0.25f), SystemBlue.copy(alpha = 0.45f))), PanelShape)
            .drawWithContent {
                drawContent()
                val len = 22.dp.toPx()
                val w = 2.dp.toPx()
                val inset = 6.dp.toPx()
                // Esquinas tipo "visor"
                drawLine(Cyan, Offset(inset, inset), Offset(inset + len, inset), w)
                drawLine(Cyan, Offset(inset, inset), Offset(inset, inset + len), w)
                drawLine(Cyan, Offset(size.width - inset, inset), Offset(size.width - inset - len, inset), w)
                drawLine(Cyan, Offset(size.width - inset, inset), Offset(size.width - inset, inset + len), w)
                // Brillo superior
                drawLine(
                    Brush.horizontalGradient(listOf(Color.Transparent, Cyan, Color.Transparent)),
                    Offset(size.width * 0.15f, 0.5f), Offset(size.width * 0.85f, 0.5f), 1.5.dp.toPx(),
                )
            }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        content = content,
    )
}

/** Divisor decorativo con un rombo en el centro. */
@Composable
fun DiamondDivider(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(14.dp)) {
        val cy = size.height / 2
        val cx = size.width / 2
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, SystemBlue)), Offset(size.width * 0.1f, cy), Offset(cx - 10f, cy), 1.5f)
        drawLine(Brush.horizontalGradient(listOf(SystemBlue, Color.Transparent)), Offset(cx + 10f, cy), Offset(size.width * 0.9f, cy), 1.5f)
        val d = Path().apply { moveTo(cx, cy - 7f); lineTo(cx + 7f, cy); lineTo(cx, cy + 7f); lineTo(cx - 7f, cy); close() }
        drawPath(d, Cyan)
    }
}

/** Botón principal: degradado azul con texto espaciado en mayúsculas. */
@Composable
fun SystemButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: String = "◈") {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .shadow(if (enabled) 12.dp else 0.dp, shape, ambientColor = SystemBlue, spotColor = SystemBlue)
            .clip(shape)
            .background(
                if (enabled) Brush.horizontalGradient(listOf(Color(0xFF2F5FE0), SystemBlue, Color(0xFF6FAEFF)))
                else Brush.horizontalGradient(listOf(Color(0xFF1A2A4A), Color(0xFF1A2A4A)))
            )
            .border(1.dp, Cyan.copy(alpha = if (enabled) 0.6f else 0.15f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        SystemLabel("$icon  $text", style = MaterialTheme.typography.labelLarge, color = if (enabled) Color.White else Muted, spacing = 2.5f)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MuscleChips(selected: Set<Muscle>, onToggle: (Muscle) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Muscle.entries.forEach { m ->
            FilterChip(
                selected = m in selected, onClick = { onToggle(m) }, label = { Text("${m.emoji} ${m.label}") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SystemBlue.copy(alpha = 0.35f), selectedLabelColor = Ice),
            )
        }
    }
}

@Composable
fun DayChips(selected: Set<Int>, onToggle: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (1..7).forEach { d ->
            val isSel = d in selected
            val shape = RoundedCornerShape(10.dp)
            Box(
                Modifier.size(42.dp).clip(shape)
                    .background(if (isSel) SystemBlue.copy(alpha = 0.45f) else Navy)
                    .border(1.dp, if (isSel) Cyan else SystemBlue.copy(alpha = 0.3f), shape)
                    .clickable { onToggle(d) },
                contentAlignment = Alignment.Center,
            ) { Text(DAY_SHORT[d - 1], fontFamily = Display, fontWeight = FontWeight.Bold, color = if (isSel) Color.White else Muted) }
        }
    }
}

@Composable
fun Stepper(label: String, value: Int, onChange: (Int) -> Unit, min: Int = 1, max: Int = 999, step: Int = 1, suffix: String = "") {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        SystemLabel(label, style = MaterialTheme.typography.labelSmall, spacing = 1.5f)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Remove, "Menos", tint = Cyan)
            }
            Text("$value$suffix", fontFamily = Display, fontWeight = FontWeight.Bold, modifier = Modifier.widthIn(min = 32.dp))
            IconButton(onClick = { onChange((value + step).coerceAtMost(max)) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Add, "Más", tint = Cyan)
            }
        }
    }
}

/** Barra de progreso segmentada con brillo, como un medidor de energía. */
@Composable
fun SegmentedBar(progress: Float, modifier: Modifier = Modifier, segments: Int = 12, height: Dp = 18.dp, color: Color = SystemBlue) {
    val p = progress.coerceIn(0f, 1f)
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(4.dp.toPx())
        drawRoundRect(Color(0xFF071022), cornerRadius = r)
        if (p > 0f) {
            drawRoundRect(
                Brush.horizontalGradient(listOf(color.copy(alpha = 0.85f), color, Cyan, Color.White), endX = size.width * p),
                size = Size(size.width * p, size.height), cornerRadius = r,
            )
            drawRect(Color.White.copy(alpha = 0.18f), topLeft = Offset(0f, 0f), size = Size(size.width * p, size.height * 0.35f))
        }
        val seg = size.width / segments
        for (i in 1 until segments) drawLine(Color(0xFF071022).copy(alpha = 0.7f), Offset(i * seg, 0f), Offset(i * seg, size.height), 1.5.dp.toPx())
        drawRoundRect(SystemBlue.copy(alpha = 0.6f), cornerRadius = r, style = Stroke(1.dp.toPx()))
    }
}

/** Progreso de nivel: "PROGRESO DE NIVEL  x / y XP" + barra segmentada + "Faltan N XP". */
@Composable
fun XpBar(info: LevelInfo, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SystemLabel("Progreso de nivel", Modifier.weight(1f), MaterialTheme.typography.labelMedium, Ice)
            Text("${info.xpInLevel} / ${info.xpForNext} XP", fontFamily = Display, fontWeight = FontWeight.Bold, color = Cyan, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(10.dp))
        SegmentedBar(info.progress)
        Spacer(Modifier.height(8.dp))
        Text(
            "Faltan ${info.xpForNext - info.xpInLevel} XP para el nivel ${info.level + 1}",
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
        )
    }
}

@Composable
fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 0.5.sp, fontSize = 18.sp), color = Ice)
        Spacer(Modifier.height(2.dp))
        SystemLabel(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), spacing = 1.2f)
    }
}

/** Atributo del jugador: nombre, valor y mini-barra de XP. */
@Composable
fun AttributeTile(name: String, icon: String, value: Int, progress: Float, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.clip(shape).background(Color(0xCC0A1630)).border(1.dp, SystemBlue.copy(alpha = 0.4f), shape)
            .drawWithContent {
                drawContent()
                drawLine(Cyan, Offset(6.dp.toPx(), 1f), Offset(size.width * 0.3f, 1f), 2.dp.toPx())
            }
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon)
            Spacer(Modifier.width(6.dp))
            SystemLabel(name, Modifier.weight(1f), MaterialTheme.typography.labelSmall, Muted, 1.5f)
        }
        Spacer(Modifier.height(6.dp))
        Text("$value", style = MaterialTheme.typography.headlineSmall, color = Ice)
        Spacer(Modifier.height(6.dp))
        SegmentedBar(progress, segments = 8, height = 6.dp)
        Spacer(Modifier.height(4.dp))
        SystemLabel("XP", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), spacing = 2f)
    }
}

/** Gráfica de línea sencilla dibujada con Canvas (sin librerías externas). */
@Composable
fun LineChart(values: List<Float>, labels: List<String>, color: Color, modifier: Modifier = Modifier, unit: String = "") {
    if (values.size < 2) {
        Text("Necesitas al menos 2 registros para ver la gráfica.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val maxV = values.max()
    val minV = values.min()
    val range = (maxV - minV).takeIf { it > 0f } ?: 1f
    val grid = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("mín ${"%.1f".format(minV)}$unit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("máx ${"%.1f".format(maxV)}$unit", style = MaterialTheme.typography.labelSmall, color = color)
        }
        Canvas(Modifier.fillMaxWidth().height(160.dp).padding(vertical = 8.dp)) {
            val stepX = size.width / (values.size - 1)
            fun y(v: Float) = size.height - ((v - minV) / range) * size.height * 0.9f - size.height * 0.05f
            for (i in 0..3) {
                val gy = size.height * i / 3f
                drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            }
            val path = Path()
            values.forEachIndexed { i, v -> if (i == 0) path.moveTo(0f, y(v)) else path.lineTo(i * stepX, y(v)) }
            drawPath(path, color, style = Stroke(width = 6f, cap = StrokeCap.Round))
            values.forEachIndexed { i, v -> drawCircle(color, 8f, Offset(i * stepX, y(v))) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(labels.first(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(labels.last(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Gráfica de barras sencilla. */
@Composable
fun BarChart(values: List<Float>, labels: List<String>, color: Color, modifier: Modifier = Modifier) {
    val maxV = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val slot = size.width / values.size
            val barW = slot * 0.6f
            values.forEachIndexed { i, v ->
                val h = (v / maxV) * size.height
                drawRoundRect(
                    color = if (v > 0f) color else color.copy(alpha = 0.15f),
                    topLeft = Offset(i * slot + (slot - barW) / 2, size.height - h.coerceAtLeast(4f)),
                    size = Size(barW, h.coerceAtLeast(4f)),
                    cornerRadius = CornerRadius(8f, 8f),
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            labels.forEach {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}
