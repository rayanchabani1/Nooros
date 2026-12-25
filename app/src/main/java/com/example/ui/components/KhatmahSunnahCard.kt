package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMono
import kotlin.math.ceil

private val rawatibSunnahItems = listOf(
    "ركعتا الفجر",
    "صلاة الضحى",
    "سنن الظهر",
    "سنن المغرب",
    "سنن العشاء",
    "صلاة الوتر",
    "أذكار الصباح/المساء"
)

@Composable
fun KhatmahSunnahCard(
    showKhatmah: Boolean,
    showSunnah: Boolean,
    pagesRead: Int,
    goalDays: Int,
    completedCount: Int,
    sunnahMaskToday: Int,
    onAddPages: (Int) -> Unit,
    onResetCycle: () -> Unit,
    onSelectGoalDays: (Int) -> Unit,
    onToggleSunnahBit: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val safePages = pagesRead.coerceIn(0, 604)
    val progress = safePages / 604f
    val currentJuz = (safePages / 20 + 1).coerceIn(1, 30)
    val remaining = (604 - safePages).coerceAtLeast(0)
    val dailyTarget = ceil(604.0 / goalDays.coerceAtLeast(1)).toInt()
    val sunnahDoneCount = (0 until rawatibSunnahItems.size).count { (sunnahMaskToday and (1 shl it)) != 0 }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showKhatmah) {
            OledCard(
                highlighted = safePages >= 604,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_khatmah_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = "ختمة القرآن",
                                tint = primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "متتبع ختمة القرآن",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "الجزء $currentJuz · متبقّي $remaining ص · هدف $dailyTarget ص/يوم",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "$completedCount ختمة",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$safePages / 604 صفحة",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                color = primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }

                    // Goal days selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الخطة:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(15, 30, 60).forEach { days ->
                            StatusPill(
                                label = "$days يوم",
                                active = goalDays == days,
                                onClick = { onSelectGoalDays(days) }
                            )
                        }
                    }

                    if (safePages >= 604) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "مبارك! أتممت الختمة بفضل الله",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Button(onClick = onResetCycle) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ختمة جديدة")
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = { onAddPages(-1) }) { Text("-1") }
                            Button(onClick = { onAddPages(1) }) { Text("+1 ص") }
                            Button(onClick = { onAddPages(2) }) { Text("+2 ص") }
                            Button(onClick = { onAddPages(4) }) { Text("+4 ص") }
                            OutlinedButton(onClick = { onAddPages(20) }) { Text("+جزء") }
                        }
                    }
                }
            }
        }

        if (showSunnah) {
            OledCard(
                highlighted = sunnahDoneCount == rawatibSunnahItems.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_sunnah_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.WbSunny,
                                contentDescription = "السنن اليومية",
                                tint = primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "السنن الرواتب واليوميات",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "$sunnahDoneCount / ${rawatibSunnahItems.size}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                            color = primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LinearProgressIndicator(
                        progress = { sunnahDoneCount.toFloat() / rawatibSunnahItems.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rawatibSunnahItems.forEachIndexed { idx, label ->
                            val done = (sunnahMaskToday and (1 shl idx)) != 0
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (done) primary.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (done) primary.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleSunnahBit(idx) }
                                    .testTag("sunnah_item_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (done) primary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (done) primary else MaterialTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (done) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = "تمت",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
