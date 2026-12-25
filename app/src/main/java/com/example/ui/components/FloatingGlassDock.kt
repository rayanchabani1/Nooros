package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.prefs.IconRenderMode
import com.example.launcher.InstalledApp
import com.example.launcher.InstalledAppsRepository
import com.example.prayer.TimePhase

/**
 * Floating animated glass dock for NoorOS v0.0.6 with ambient prayer-phase glow,
 * interactive page pill tabs, and swipe-up drawer handle.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingGlassDock(
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
    phase: TimePhase,
    dockApps: List<InstalledApp>,
    iconMode: IconRenderMode,
    appsRepo: InstalledAppsRepository,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenDialer: () -> Unit,
    onOpenMessages: () -> Unit,
    onEnterIdle: () -> Unit,
    onSwipeUpDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val haptic = LocalHapticFeedback.current

    val glowColor by animateColorAsState(
        targetValue = when (phase) {
            TimePhase.FAJR -> Color(0xFF60A5FA)
            TimePhase.MORNING -> primary
            TimePhase.DHUHR -> primary
            TimePhase.ASR -> Color(0xFFD4AF6A)
            TimePhase.MAGHRIB -> Color(0xFFF59E0B)
            TimePhase.ISHA -> tertiary
            TimePhase.NIGHT -> tertiary
        },
        animationSpec = tween(700),
        label = "dock_phase_glow"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .pointerInput(Unit) {
                var totalDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        totalDrag += dragAmount
                    },
                    onDragEnd = {
                        if (totalDrag < -55f) {
                            onSwipeUpDrawer()
                        }
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Swipe-up handle & compact page tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val labels = listOf("التطبيقات", "العبادة", "التحكم")
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                labels.forEachIndexed { idx, label ->
                    val active = currentPage == idx
                    val pillWidth by animateDpAsState(
                        targetValue = if (active) 20.dp else 6.dp,
                        animationSpec = spring(dampingRatio = 0.7f),
                        label = "pager_dot_w"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (active) glowColor else MaterialTheme.colorScheme.outlineVariant,
                        animationSpec = tween(220),
                        label = "pager_dot_c"
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectPage(idx) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("pager_tab_$idx")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(pillColor)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) glowColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, glowColor.copy(alpha = 0.25f)),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSwipeUpDrawer)
                    .testTag("open_folders_drawer_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = "فتح درج المجلدات",
                        tint = glowColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "المجلدات",
                        style = MaterialTheme.typography.labelSmall,
                        color = glowColor
                    )
                }
            }
        }

        // Floating animated glass dock container
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        glowColor.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.14f),
                        glowColor.copy(alpha = 0.28f)
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = glowColor.copy(alpha = 0.25f),
                    spotColor = glowColor.copy(alpha = 0.30f)
                )
                .testTag("home_dock_bar")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                glowColor.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (dockApps.isEmpty()) {
                        DockActionButton("الهاتف", Icons.Outlined.Call, glowColor, onOpenDialer)
                        DockActionButton("الرسائل", Icons.Outlined.Message, glowColor, onOpenMessages)
                        DockActionButton("السكون", Icons.Outlined.NightsStay, glowColor, onEnterIdle)
                        DockActionButton("التحكم", Icons.Outlined.Settings, glowColor) {
                            onSelectPage(2)
                        }
                    } else {
                        dockApps.take(4).forEach { app ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onLongPressApp(app)
                                        }
                                    )
                                    .padding(vertical = 2.dp)
                            ) {
                                LightweightAppBadge(
                                    app = app,
                                    iconMode = iconMode,
                                    appsRepo = appsRepo,
                                    size = 44.dp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .background(accent.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
