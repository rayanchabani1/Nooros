package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMono
import java.util.Locale

/**
 * Forces strict Left-to-Right rendering inside Arabic RTL screens so JSON payloads,
 * URLs, FTP paths, and diagnostic logs never scramble punctuation or brackets.
 */
@Composable
fun LtrContainer(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        content()
    }
}

@Composable
fun LtrCodeBlock(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    LtrContainer {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                ),
                color = accentColor,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp)
            )
        }
    }
}

/**
 * Real-time Compose Canvas sparkline for actual transfer speed (MB/s) and ETA.
 */
@Composable
fun SpeedEtaChart(
    samplesBytesPerSec: List<Long>,
    currentBytesPerSec: Long,
    etaSeconds: Long?,
    label: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val peak = (samplesBytesPerSec.maxOrNull() ?: 0L).coerceAtLeast(currentBytesPerSec)
    val avg = if (samplesBytesPerSec.isNotEmpty()) samplesBytesPerSec.average().toLong() else currentBytesPerSec

    OledCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Speed, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
                LtrContainer {
                    Text(
                        text = "${formatSpeedMb(currentBytesPerSec)} • ETA ${formatEta(etaSeconds)}",
                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = primary
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val w = size.width
                val h = size.height
                val topPad = 6.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

                // Subtle horizontal reference grid
                drawLine(gridColor, Offset(0f, topPad), Offset(w, topPad), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, topPad + usableH / 2f), Offset(w, topPad + usableH / 2f), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, h - bottomPad), Offset(w, h - bottomPad), strokeWidth = 1f)

                val pts = if (samplesBytesPerSec.size >= 2) samplesBytesPerSec else listOf(0L, currentBytesPerSec)
                val maxVal = pts.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                val stepX = w / (pts.size - 1).coerceAtLeast(1)

                val linePath = Path()
                val fillPath = Path()
                pts.forEachIndexed { idx, value ->
                    val x = idx * stepX
                    val y = topPad + usableH * (1f - (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h - bottomPad)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(w, h - bottomPad)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primary.copy(alpha = 0.28f), Color.Transparent),
                        startY = topPad,
                        endY = h
                    )
                )
                drawPath(
                    path = linePath,
                    color = primary,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LtrContainer {
                    Text(
                        "AVG ${formatSpeedMb(avg)}",
                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                        color = onVariant
                    )
                }
                LtrContainer {
                    Text(
                        "PEAK ${formatSpeedMb(peak)}",
                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                        color = onVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveTransferMiniStrip(
    fileName: String,
    phaseLabel: String,
    progressFraction: Float,
    speedBytesPerSec: Long,
    etaSeconds: Long?,
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    OledCard(
        highlighted = true,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.SportsEsports, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeCount > 1) "$fileName (+${activeCount - 1})" else fileName,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LtrContainer {
                    Text(
                        text = "${(progressFraction * 100).toInt()}% • ${formatSpeedMb(speedBytesPerSec)}",
                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = primary
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
            if (etaSeconds != null && etaSeconds > 0) {
                LtrContainer {
                    Text(
                        text = "ETA ${formatEta(etaSeconds)}",
                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

fun formatSpeedMb(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return "0.0 MB/s"
    val mb = bytesPerSec.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.2f MB/s", mb)
    else String.format(Locale.US, "%.0f KB/s", bytesPerSec.toDouble() / 1024.0)
}

fun formatEta(etaSeconds: Long?): String {
    if (etaSeconds == null || etaSeconds <= 0L) return "--:--"
    val hrs = etaSeconds / 3600L
    val mins = (etaSeconds % 3600L) / 60L
    val secs = etaSeconds % 60L
    return if (hrs > 0L) String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    else String.format(Locale.US, "%02d:%02d", mins, secs)
}
