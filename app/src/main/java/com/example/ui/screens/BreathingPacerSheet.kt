package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.SystemControlsHelper
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay

private enum class BreathPhase(val label: String, val durationSec: Int, val targetScale: Float) {
    INHALE("شهيق هادئ", 4, 1.0f),
    HOLD("حبس لطيف", 4, 1.0f),
    EXHALE("زفير مريح", 6, 0.48f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreathingPacerSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var running by remember { mutableStateOf(false) }
    var targetCycles by remember { mutableIntStateOf(3) }
    var completedCycles by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(BreathPhase.INHALE) }
    var phaseSecondsLeft by remember { mutableIntStateOf(BreathPhase.INHALE.durationSec) }
    var hapticOn by remember { mutableStateOf(true) }

    val animScale by animateFloatAsState(
        targetValue = if (running) phase.targetScale else 0.56f,
        animationSpec = tween(durationMillis = if (running) phase.durationSec * 1000 else 500),
        label = "breath_circle_scale"
    )

    LaunchedEffect(running, targetCycles) {
        if (!running) return@LaunchedEffect
        phase = BreathPhase.INHALE
        phaseSecondsLeft = BreathPhase.INHALE.durationSec
        if (hapticOn) SystemControlsHelper.vibrateTick(context, strong = false)

        while (running) {
            delay(1_000L)
            if (phaseSecondsLeft > 1) {
                phaseSecondsLeft--
            } else {
                when (phase) {
                    BreathPhase.INHALE -> {
                        phase = BreathPhase.HOLD
                        phaseSecondsLeft = BreathPhase.HOLD.durationSec
                    }
                    BreathPhase.HOLD -> {
                        phase = BreathPhase.EXHALE
                        phaseSecondsLeft = BreathPhase.EXHALE.durationSec
                    }
                    BreathPhase.EXHALE -> {
                        completedCycles++
                        if (completedCycles >= targetCycles) {
                            running = false
                            if (hapticOn) SystemControlsHelper.vibrateTick(context, strong = true)
                            phase = BreathPhase.INHALE
                            phaseSecondsLeft = BreathPhase.INHALE.durationSec
                            break
                        } else {
                            phase = BreathPhase.INHALE
                            phaseSecondsLeft = BreathPhase.INHALE.durationSec
                        }
                    }
                }
                if (hapticOn) SystemControlsHelper.vibrateTick(context, strong = false)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("جلسة السكينة والتنفس", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "نمط 4-4-6 لتهدئة النبض وتصفية الذهن",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { hapticOn = !hapticOn }) {
                    Icon(
                        imageVector = Icons.Outlined.Vibration,
                        contentDescription = "تبديل الاهتزاز",
                        tint = if (hapticOn) primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3 to "3 دورات", 5 to "5 دورات", 10 to "10 دورات").forEach { (c, label) ->
                    StatusPill(
                        label = label,
                        active = targetCycles == c,
                        onClick = {
                            if (!running) {
                                targetCycles = c
                                completedCycles = 0
                            }
                        }
                    )
                }
            }

            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(200.dp)) {
                    val r = (size.minDimension / 2f) * animScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.28f), Color.Transparent),
                            radius = r * 1.15f
                        ),
                        radius = r * 1.15f
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.22f),
                        radius = size.minDimension / 2f,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.72f),
                        radius = r,
                        style = Stroke(width = 4.dp.toPx())
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (running) "$phaseSecondsLeft" else "4·4·6",
                        fontFamily = JetBrainsMono,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (running) phase.label else "مستعد للبدء",
                        style = MaterialTheme.typography.titleSmall,
                        color = primary
                    )
                    Text(
                        text = "الدورة $completedCycles / $targetCycles",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    if (!running && completedCycles >= targetCycles) {
                        completedCycles = 0
                    }
                    running = !running
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (running) "إيقاف مؤقت" else "ابدأ الجلسة")
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
