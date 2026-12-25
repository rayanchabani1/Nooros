package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.system.QiblaSensorEngine
import com.example.system.SystemControlsHelper
import com.example.ui.theme.JetBrainsMono
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaCompassSheet(
    latitude: Double,
    longitude: Double,
    locationName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val primary = MaterialTheme.colorScheme.primary
    val warn = MaterialTheme.colorScheme.tertiary

    val qiblaBearing = remember(latitude, longitude) {
        QiblaSensorEngine.computeQiblaBearingDegrees(latitude, longitude)
    }

    var heading by remember { mutableFloatStateOf(0f) }
    var lowAccuracy by remember { mutableStateOf(false) }
    var sensorAvailable by remember { mutableStateOf(true) }
    var wasAligned by remember { mutableStateOf(false) }

    DisposableEffect(context, lifecycleOwner) {
        var registered = QiblaSensorEngine.createCompassListener(
            context = context,
            onHeadingChanged = { heading = it },
            onAccuracyChanged = { lowAccuracy = it }
        )
        if (registered == null) {
            sensorAvailable = false
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    registered?.let { (sm, listener) -> sm?.unregisterListener(listener) }
                    registered = null
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (registered == null) {
                        registered = QiblaSensorEngine.createCompassListener(
                            context = context,
                            onHeadingChanged = { heading = it },
                            onAccuracyChanged = { lowAccuracy = it }
                        )
                        sensorAvailable = registered != null
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            registered?.let { (sm, listener) -> sm?.unregisterListener(listener) }
        }
    }

    val diffRaw = ((qiblaBearing - heading + 540f) % 360f) - 180f
    val isAligned = sensorAvailable && abs(diffRaw) <= 5f

    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            SystemControlsHelper.vibrateTick(context, strong = true)
        }
        wasAligned = isAligned
    }

    val accentColor by animateColorAsState(
        targetValue = if (isAligned) Color(0xFF34D399) else primary,
        animationSpec = tween(250),
        label = "qibla_accent"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("qibla_compass_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "بوصلة القبلة الحقيقية",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "$locationName · زاوية القبلة ${qiblaBearing.toInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!sensorAvailable) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = warn.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, warn.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = warn,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "مستشعر البوصلة غير متوفر على هذا الجهاز",
                            style = MaterialTheme.typography.titleSmall,
                            color = warn,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "لا يمكن عرض اتجاه حي بدون مستشعر دوران أو مغناطيسي. الزاوية الحسابية الحقيقية للقبلة من الشمال الجغرافي لموقعك هي ${qiblaBearing.toInt()}°.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Interactive OLED Compass Dial
                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .testTag("qibla_compass_dial"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f - 10.dp.toPx()

                        // Outer glowing ring
                        drawCircle(
                            color = accentColor.copy(alpha = if (isAligned) 0.16f else 0.06f),
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            color = accentColor.copy(alpha = if (isAligned) 0.8f else 0.3f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )

                        // Compass rose ticks rotated inversely with device heading
                        rotate(degrees = -heading, pivot = center) {
                            for (deg in 0 until 360 step 15) {
                                val isMajor = deg % 90 == 0
                                val inner = radius - (if (isMajor) 14.dp.toPx() else 7.dp.toPx())
                                rotate(degrees = deg.toFloat(), pivot = center) {
                                    drawLine(
                                        color = if (deg == 0) warn else Color.White.copy(alpha = if (isMajor) 0.55f else 0.2f),
                                        start = Offset(center.x, center.y - radius),
                                        end = Offset(center.x, center.y - inner),
                                        strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }

                        // Qibla Needle pointing toward Makkah
                        rotate(degrees = diffRaw, pivot = center) {
                            val tipY = center.y - radius + 22.dp.toPx()
                            val path = Path().apply {
                                moveTo(center.x, tipY)
                                lineTo(center.x - 14.dp.toPx(), center.y + 8.dp.toPx())
                                lineTo(center.x, center.y - 6.dp.toPx())
                                lineTo(center.x + 14.dp.toPx(), center.y + 8.dp.toPx())
                                close()
                            }
                            drawPath(path, color = accentColor)
                            // Kaaba marker dot at rim
                            drawCircle(
                                color = accentColor,
                                radius = 7.dp.toPx(),
                                center = Offset(center.x, center.y - radius + 4.dp.toPx())
                            )
                        }

                        // Center pivot
                        drawCircle(
                            color = Color.Black,
                            radius = 7.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = accentColor,
                            radius = 4.dp.toPx(),
                            center = center
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isAligned) "أنت الآن باتجاه القبلة" else "أدِر الهاتف لمحاذاة السهم",
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "الاتجاه الحالي: ${heading.toInt()}° · الفرق: ${abs(diffRaw).toInt()}°",
                        style = TextStyle(
                            fontFamily = JetBrainsMono,
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (lowAccuracy) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = warn.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, warn.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "دقة المستشعر منخفضة — حرّك الهاتف على شكل رقم 8 للمعايرة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = warn,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
