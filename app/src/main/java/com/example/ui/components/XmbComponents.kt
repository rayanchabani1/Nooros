package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

data class XmbCategoryItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * Subtle classic PlayStation XMB-inspired OLED background wave.
 * Pauses automatically when animationsEnabled is false (OLED Saver profile).
 */
@Composable
fun XmbOledWaveBackground(
    accentColor: Color,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "xmb_wave")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "xmb_phase"
        )
        p
    } else 0.7f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baseY = h * 0.24f
        repeat(3) { idx ->
            val path = Path()
            val amp = (14.dp.toPx() + idx * 8.dp.toPx())
            val yOff = baseY + idx * 22.dp.toPx()
            val freq = 1.6f + idx * 0.35f
            val alpha = 0.16f - idx * 0.04f
            path.moveTo(0f, yOff)
            val steps = 48
            for (s in 0..steps) {
                val x = (w / steps) * s
                val t = (s.toFloat() / steps) * (2f * PI.toFloat()) * freq
                val y = yOff + sin(t + phase + idx * 1.1f) * amp
                path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = accentColor.copy(alpha = alpha.coerceAtLeast(0.03f)),
                style = Stroke(width = (2.2f - idx * 0.4f).dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Classic PlayStation XMB horizontal icon ribbon with 48dp+ touch targets and subtle active glow.
 */
@Composable
fun XmbHorizontalRibbon(
    items: List<XmbCategoryItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = item.id == selectedId
            val bg = if (selected) primary.copy(alpha = 0.18f) else Color.Transparent
            val border = if (selected) BorderStroke(1.dp, primary.copy(alpha = 0.65f)) else null
            Box(
                modifier = Modifier
                    .widthIn(min = 66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .clickable { onSelect(item.id) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("xmb_tab_${item.id}")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = if (selected) primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = border,
                            modifier = Modifier.size(if (selected) 46.dp else 40.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(if (selected) 11.dp else 10.dp)
                            )
                        }
                        if (item.badgeCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = primary,
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Text(
                                    text = item.badgeCount.toString(),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(0.dp))
        }
    }
}
