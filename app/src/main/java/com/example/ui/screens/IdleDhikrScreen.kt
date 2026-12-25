package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prayer.PrayerTimeCalculator
import com.example.radio.QuranRadioStations
import com.example.radio.RadioPlaybackStatus
import com.example.ui.NoorUiState
import com.example.ui.components.NoorGeometricEmblem
import com.example.ui.theme.JetBrainsMono
import kotlin.math.roundToInt

@Composable
fun IdleDhikrScreen(
    state: NoorUiState,
    onExit: () -> Unit,
    onIncrementTasbih: () -> Unit,
    onNextDhikr: () -> Unit,
    onToggleRadio: () -> Unit,
    onSelectStation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val primary = MaterialTheme.colorScheme.primary
    val dimAlpha = state.settings.idleDimLevel.coerceIn(0.35f, 1f)
    val currentDhikr = state.filteredDhikr.getOrNull(state.currentDhikrIndex)

    // Subtle OLED burn-in-safe drifting offset
    val drift = rememberInfiniteTransition(label = "oled_drift")
    val driftY by drift.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift_y"
    )

    val stations = QuranRadioStations.stations
    val currentStationIdx = stations.indexOfFirst { it.id == state.radioState.station.id }.coerceAtLeast(0)
    val nextStation = stations[(currentStationIdx + 1) % stations.size]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .alpha(dimAlpha)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = state.clock.timeText,
                        style = TextStyle(
                            fontFamily = JetBrainsMono,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                    val next = state.nextPrayer
                    if (next != null) {
                        Text(
                            text = "${next.nextPrayer.arabicName} بعد ${PrayerTimeCalculator.formatCountdown(next.remainingMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("idle_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "إغلاق وضع السكون",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Centerpiece: Crossfading Dhikr & Interactive Tasbih tap area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .offset { IntOffset(0, driftY.roundToInt()) }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onIncrementTasbih
                    )
                    .testTag("idle_tasbih_area"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NoorGeometricEmblem(
                        modifier = Modifier.size(64.dp),
                        accentColor = primary,
                        subtle = true
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    AnimatedContent(
                        targetState = currentDhikr,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(700)) togetherWith
                                fadeOut(animationSpec = tween(700))
                        },
                        label = "dhikr_crossfade"
                    ) { dhikr ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = dhikr?.text ?: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = 27.sp,
                                    lineHeight = 46.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            if (!dhikr?.reference.isNullOrBlank()) {
                                Text(
                                    text = dhikr?.reference.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = primary.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    val target = currentDhikr?.targetCount ?: 33
                    val progress = (state.tasbihCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(max = 220.dp)
                    ) {
                        Text(
                            text = "${state.tasbihCount} / $target",
                            style = TextStyle(
                                fontFamily = JetBrainsMono,
                                fontSize = 18.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape),
                            color = primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "المس في أي مكان للتسبيح",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Bottom Quran Radio Control Strip
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (state.radioState.status == RadioPlaybackStatus.PLAYING) {
                            primary.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("idle_radio_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (state.radioState.status == RadioPlaybackStatus.BUFFERING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.GraphicEq,
                                    contentDescription = null,
                                    tint = if (state.radioState.status == RadioPlaybackStatus.PLAYING) {
                                        primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = state.radioState.station.arabicName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (state.radioState.status) {
                                        RadioPlaybackStatus.STOPPED -> "إذاعة القرآن · جاهزة للبث"
                                        RadioPlaybackStatus.BUFFERING -> state.radioState.errorMessage ?: "جاري الاتصال بالبث…"
                                        RadioPlaybackStatus.PLAYING -> "بث مباشر مستقر"
                                        RadioPlaybackStatus.ERROR -> state.radioState.errorMessage ?: "تعذر الاتصال"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.radioState.status == RadioPlaybackStatus.ERROR) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSelectStation(nextStation.id) },
                                modifier = Modifier.testTag("idle_radio_next_station")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SkipNext,
                                    contentDescription = "المحطة التالية",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onToggleRadio,
                                modifier = Modifier.testTag("idle_radio_toggle")
                            ) {
                                Icon(
                                    imageVector = if (state.radioState.status == RadioPlaybackStatus.PLAYING ||
                                        state.radioState.status == RadioPlaybackStatus.BUFFERING
                                    ) {
                                        Icons.Outlined.Stop
                                    } else {
                                        Icons.Outlined.PlayArrow
                                    },
                                    contentDescription = "تشغيل أو إيقاف الإذاعة",
                                    tint = primary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onNextDhikr)
                        .testTag("idle_next_dhikr_button")
                ) {
                    Text(
                        text = "الذكر التالي",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
