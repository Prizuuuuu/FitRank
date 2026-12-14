package com.fitrank.app.ui.components

import androidx.compose.foundation.Canvas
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

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = modifier.padding(vertical = 8.dp))
}

@Composable
fun AppCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) { Column(Modifier.padding(16.dp), content = content) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MuscleChips(selected: Set<Muscle>, onToggle: (Muscle) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Muscle.entries.forEach { m ->
            FilterChip(selected = m in selected, onClick = { onToggle(m) }, label = { Text("${m.emoji} ${m.label}") })
        }
    }
}

@Composable
fun DayChips(selected: Set<Int>, onToggle: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (1..7).forEach { d ->
            val isSel = d in selected
            FilledIconToggleButton(checked = isSel, onCheckedChange = { onToggle(d) }, modifier = Modifier.size(42.dp)) {
                Text(DAY_SHORT[d - 1], fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun Stepper(label: String, value: Int, onChange: (Int) -> Unit, min: Int = 1, max: Int = 999, step: Int = 1, suffix: String = "") {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Remove, "Menos")
            }
            Text("$value$suffix", fontWeight = FontWeight.Bold, modifier = Modifier.widthIn(min = 32.dp))
            IconButton(onClick = { onChange((value + step).coerceAtMost(max)) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Add, "Más")
            }
        }
    }
}

@Composable
fun XpBar(info: LevelInfo, modifier: Modifier = Modifier) {
    Column(modifier) {
        LinearProgressIndicator(
            progress = { info.progress },
            modifier = Modifier.fillMaxWidth().height(10.dp),
            color = info.rank.color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "${info.xpInLevel} / ${info.xpForNext} XP para nivel ${info.level + 1}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
