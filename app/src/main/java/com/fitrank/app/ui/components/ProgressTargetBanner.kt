package com.fitrank.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitrank.app.data.ProgressKind
import com.fitrank.app.data.ProgressTarget
import com.fitrank.app.ui.theme.Cyan
import com.fitrank.app.ui.theme.Display
import com.fitrank.app.ui.theme.Muted
import com.fitrank.app.ui.theme.Online

val Amber = Color(0xFFFFB547)

fun ProgressKind.color(): Color = when (this) {
    ProgressKind.UP_WEIGHT, ProgressKind.UP_REPS -> Online
    ProgressKind.REPEAT -> Cyan
    ProgressKind.DELOAD -> Amber
    ProgressKind.FIRST -> Muted
}

/** Panel con la sugerencia de sobrecarga progresiva de un ejercicio. */
@Composable
fun ProgressTargetBanner(target: ProgressTarget, achieved: Boolean = false, modifier: Modifier = Modifier) {
    val c = if (achieved) Online else target.kind.color()
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier
            .fillMaxWidth()
            .background(c.copy(alpha = 0.10f), shape)
            .border(1.dp, c.copy(alpha = 0.45f), shape)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (achieved) "✓ OBJETIVO CUMPLIDO" else "${target.kind.icon} ${target.kind.label.uppercase()}",
                color = c, fontFamily = Display, fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (target.kind != ProgressKind.FIRST) Text(target.headline, color = c, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        if (!achieved) Text(target.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 2.dp))
    }
}
