package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.prefs.IconRenderMode
import com.example.data.prefs.IconShapeStyle
import com.example.launcher.AppCategory
import com.example.launcher.InstalledApp
import com.example.launcher.InstalledAppsRepository
import com.example.prayer.TimePhase
import com.example.ui.SmartFolderUi
import com.example.ui.theme.LocalNoorVisualConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NoorGeometricEmblem(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    subtle: Boolean = false
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = minOf(w, h) * 0.42f
        val alpha = if (subtle) 0.28f else 0.9f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = if (subtle) 0.10f else 0.20f), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius * 1.45f
            ),
            radius = radius * 1.45f,
            center = Offset(cx, cy)
        )

        drawCircle(
            color = accentColor.copy(alpha = alpha * 0.35f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.2.dp.toPx())
        )

        val path = Path()
        val points = 16
        val outerR = radius * 0.74f
        val innerR = radius * 0.48f
        for (i in 0 until points) {
            val angle = (i * 2.0 * PI / points) - PI / 2.0
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path = path,
            color = accentColor.copy(alpha = alpha),
            style = Stroke(width = if (subtle) 1.dp.toPx() else 1.8.dp.toPx())
        )

        drawCircle(
            color = accentColor.copy(alpha = alpha * 0.85f),
            radius = radius * 0.14f,
            center = Offset(cx, cy)
        )
    }
}

@Composable
fun OledCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val visual = LocalNoorVisualConfig.current
    val glowFactor = (if (visual.softGlassEnabled) visual.glowIntensity else 0.15f) *
        (if (visual.nightDimOverlay) 0.55f else 1.0f)
    val duration = if (visual.animationsEnabled) 220 else 0

    val topTarget = if (highlighted) {
        primary.copy(alpha = (0.28f + 0.42f * glowFactor).coerceIn(0.15f, 0.78f))
    } else if (visual.softGlassEnabled) {
        Color.White.copy(alpha = (0.08f + 0.14f * glowFactor).coerceIn(0.06f, 0.24f))
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val bottomTarget = if (highlighted) {
        primary.copy(alpha = (0.08f + 0.16f * glowFactor).coerceIn(0.04f, 0.28f))
    } else {
        Color.White.copy(alpha = 0.03f * glowFactor.coerceAtLeast(0.4f))
    }
    val topHighlight by animateColorAsState(
        targetValue = topTarget,
        animationSpec = tween(duration),
        label = "oled_glass_top"
    )
    val bottomEdge by animateColorAsState(
        targetValue = bottomTarget,
        animationSpec = tween(duration),
        label = "oled_glass_bottom"
    )
    val bgColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(
            alpha = if (visual.softGlassEnabled) 0.30f + 0.08f * glowFactor else 0.24f
        )
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(
            alpha = if (visual.softGlassEnabled) 0.84f else 0.96f
        )
    }
    val glassBorder = Brush.linearGradient(
        colors = listOf(topHighlight, bottomEdge)
    )
    val shape = RoundedCornerShape(22.dp)

    Surface(
        modifier = if (onClick != null) modifier.clip(shape).clickable(onClick = onClick) else modifier,
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (highlighted && visual.softGlassEnabled) 1.2.dp else 1.dp, glassBorder),
        content = content
    )
}

fun categoryIcon(category: AppCategory): ImageVector = when (category) {
    AppCategory.ESSENTIAL -> Icons.Outlined.Call
    AppCategory.RELIGION -> Icons.Outlined.AutoStories
    AppCategory.MAPS -> Icons.Outlined.Map
    AppCategory.WORK -> Icons.Outlined.WorkOutline
    AppCategory.SOCIAL -> Icons.Outlined.Forum
    AppCategory.GAMES -> Icons.Outlined.SportsEsports
    AppCategory.OTHER -> Icons.Outlined.Apps
}

fun phaseAccentBrush(phase: TimePhase, primary: Color, tertiary: Color): Brush {
    val tint = when (phase) {
        TimePhase.FAJR -> primary.copy(alpha = 0.16f)
        TimePhase.MORNING -> primary.copy(alpha = 0.12f)
        TimePhase.DHUHR -> primary.copy(alpha = 0.10f)
        TimePhase.ASR -> primary.copy(alpha = 0.14f)
        TimePhase.MAGHRIB -> tertiary.copy(alpha = 0.16f)
        TimePhase.ISHA -> primary.copy(alpha = 0.09f)
        TimePhase.NIGHT -> tertiary.copy(alpha = 0.10f)
    }
    return Brush.linearGradient(colors = listOf(tint, Color.Transparent))
}

/**
 * Renders each app's crisp OFFICIAL Android icon by default (cached at 144px in RAM-aware LruCache),
 * with optional fallback to lightweight vector icon mode. Shows a tiny lock badge if the app is locked.
 */
@Composable
fun LightweightAppBadge(
    app: InstalledApp,
    iconMode: IconRenderMode,
    appsRepo: InstalledAppsRepository,
    size: Dp = 52.dp,
    showLockBadge: Boolean = true,
    shapeStyle: IconShapeStyle = IconShapeStyle.CIRCLE,
    modifier: Modifier = Modifier
) {
    val cachedBitmap: Bitmap? by produceState(initialValue = null, app.packageName, iconMode) {
        value = if (iconMode == IconRenderMode.CACHED_SYSTEM) {
            withContext(Dispatchers.IO) { appsRepo.getCachedIcon(app.packageName) }
        } else {
            null
        }
    }

    val shape = when (shapeStyle) {
        IconShapeStyle.SQUIRCLE -> RoundedCornerShape(size * 0.30f)
        IconShapeStyle.CIRCLE, IconShapeStyle.RING_GLOW -> CircleShape
    }
    val ringColor = when {
        shapeStyle == IconShapeStyle.RING_GLOW -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
        app.isPinnedDock -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val borderWidth = if (shapeStyle == IconShapeStyle.RING_GLOW) 1.5.dp else 1.dp

    Box(modifier = modifier.size(size)) {
        if (iconMode == IconRenderMode.CACHED_SYSTEM && cachedBitmap != null) {
            Image(
                bitmap = cachedBitmap!!.asImageBitmap(),
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .size(size)
                    .clip(shape)
                    .border(borderWidth, ringColor, shape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        if (app.isPinnedDock) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    .border(
                        width = borderWidth,
                        color = ringColor,
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(app.category),
                    contentDescription = app.label,
                    tint = if (app.isPinnedDock || app.category.isEssentialInFocus) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    },
                    modifier = Modifier.size(size * 0.46f)
                )
            }
        }

        if (showLockBadge && app.isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "تطبيق مقفل",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

/**
 * Compact OLED Smart Folder preview card displaying a 2×2 grid of real official app icons inside.
 */
@Composable
fun SmartFolderPreviewCard(
    folder: SmartFolderUi,
    iconMode: IconRenderMode,
    appsRepo: InstalledAppsRepository,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewApps = folder.apps.take(4)
    Surface(
        modifier = modifier
            .width(96.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                if (previewApps.isEmpty()) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = folder.entity.name,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            previewApps.getOrNull(0)?.let {
                                LightweightAppBadge(it, iconMode, appsRepo, size = 22.dp, showLockBadge = false)
                            } ?: Spacer(Modifier.size(22.dp))
                            previewApps.getOrNull(1)?.let {
                                LightweightAppBadge(it, iconMode, appsRepo, size = 22.dp, showLockBadge = false)
                            } ?: Spacer(Modifier.size(22.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            previewApps.getOrNull(2)?.let {
                                LightweightAppBadge(it, iconMode, appsRepo, size = 22.dp, showLockBadge = false)
                            } ?: Spacer(Modifier.size(22.dp))
                            previewApps.getOrNull(3)?.let {
                                LightweightAppBadge(it, iconMode, appsRepo, size = 22.dp, showLockBadge = false)
                            } ?: Spacer(Modifier.size(22.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = folder.entity.name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${folder.apps.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    active: Boolean,
    icon: ImageVector? = null,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = if (onClick != null) {
            modifier
                .clip(CircleShape)
                .clickable(onClick = onClick)
        } else modifier,
        shape = CircleShape,
        color = if (active) activeColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) activeColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Clean OLED numeric PIN verification / setup dialog with optional Android device credential trigger.
 */
@Composable
fun PinLockDialog(
    title: String,
    subtitle: String,
    errorMessage: String? = null,
    showDeviceCredentialButton: Boolean = false,
    onDeviceCredentialClick: (() -> Unit)? = null,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    val primary = MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        val filled = idx < pin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) primary else Color.Transparent)
                                .border(1.5.dp, if (filled) primary else MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    }
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { key ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            when (key) {
                                                "CLR" -> pin = ""
                                                "DEL" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                                else -> if (pin.length < 4) {
                                                    val next = pin + key
                                                    pin = next
                                                    if (next.length == 4) {
                                                        onSubmit(next)
                                                        pin = ""
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "DEL") {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                                contentDescription = "حذف",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text(
                                                text = if (key == "CLR") "مسح" else key,
                                                style = if (key == "CLR") MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showDeviceCredentialButton && onDeviceCredentialClick != null) {
                    OutlinedButton(
                        onClick = onDeviceCredentialClick,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("استخدام قفل الجهاز")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
