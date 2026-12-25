package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.prefs.IconRenderMode
import com.example.launcher.AppShortcutItem
import com.example.launcher.InstalledApp
import com.example.launcher.InstalledAppsRepository
import com.example.system.SystemTelemetryProvider
import com.example.ui.SmartFolderUi
import com.example.ui.components.LightweightAppBadge
import com.example.ui.components.StatusPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionsSheet(
    app: InstalledApp,
    shortcuts: List<AppShortcutItem>,
    folders: List<SmartFolderUi>,
    iconMode: IconRenderMode,
    appsRepo: InstalledAppsRepository,
    onDismiss: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onTogglePinDock: () -> Unit,
    onToggleHide: () -> Unit,
    onToggleLock: () -> Unit,
    onAddToFolder: (Int) -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // App Identity Header with official icon & honest system metadata
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                LightweightAppBadge(
                    app = app,
                    iconMode = iconMode,
                    appsRepo = appsRepo,
                    size = 56.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaParts = buildList {
                        if (app.versionName.isNotBlank()) add("v${app.versionName}")
                        if (app.apkSizeBytes > 0L) add(SystemTelemetryProvider.formatBytesGb(app.apkSizeBytes))
                        if (app.systemUsageTodayMs > 0L) {
                            add("اليوم: ${SystemTelemetryProvider.formatDurationArabic(app.systemUsageTodayMs)}")
                        } else if (app.launchCount > 0) {
                            add("${app.launchCount} فتح")
                        }
                    }
                    if (metaParts.isNotEmpty()) {
                        Text(
                            text = metaParts.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = primary
                        )
                    }
                }
            }

            if (app.firstInstallTime > 0L) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "التثبيت: ${dateFormat.format(Date(app.firstInstallTime))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (app.lastUpdateTime > 0L) {
                            Text(
                                text = "آخر تحديث: ${dateFormat.format(Date(app.lastUpdateTime))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Official Android LauncherApps shortcuts (when available)
            if (shortcuts.isNotEmpty()) {
                Text(
                    text = "اختصارات التطبيق الرسمية",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    shortcuts.forEach { sc ->
                        StatusPill(
                            label = sc.label,
                            active = true,
                            icon = Icons.Outlined.Bolt,
                            onClick = { onLaunchShortcut(sc) }
                        )
                    }
                }
            }

            // Assign to Smart Folder
            if (folders.isNotEmpty()) {
                Text(
                    text = "إضافة إلى مجلد ذكي",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    folders.forEach { folder ->
                        val inside = folder.apps.any { it.packageName == app.packageName }
                        StatusPill(
                            label = folder.entity.name,
                            active = inside,
                            icon = Icons.Outlined.CreateNewFolder,
                            onClick = { onAddToFolder(folder.entity.id) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Action Rows
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SheetActionRow(
                    icon = Icons.Outlined.PushPin,
                    label = if (app.isPinnedDock) "إزالة من الشريط السفلي" else "تثبيت في الشريط السفلي",
                    onClick = onTogglePinDock
                )
                SheetActionRow(
                    icon = if (app.isLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                    label = if (app.isLocked) "إلغاء قفل التطبيق" else "قفل التطبيق برمز الحماية",
                    onClick = onToggleLock
                )
                SheetActionRow(
                    icon = if (app.isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    label = if (app.isHidden) "إظهار التطبيق في الرئيسية" else "إخفاء التطبيق في الخزينة",
                    onClick = onToggleHide
                )
                SheetActionRow(
                    icon = Icons.Outlined.Info,
                    label = "معلومات التطبيق في النظام",
                    onClick = onOpenAppInfo
                )
                if (!app.isSystemApp) {
                    SheetActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "إلغاء التثبيت",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onUninstall
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}
