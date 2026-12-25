package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.launcher.InstalledApp
import com.example.launcher.InstalledAppsRepository
import com.example.security.AppLockHelper
import com.example.ui.NoorUiState
import com.example.ui.components.LightweightAppBadge
import com.example.ui.components.OledCard
import com.example.ui.components.PinLockDialog
import com.example.ui.components.SectionHeader

@Composable
fun HiddenVaultScreen(
    state: NoorUiState,
    appsRepo: InstalledAppsRepository,
    onBack: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onUnhideApp: (InstalledApp) -> Unit,
    onUnlockApp: (InstalledApp) -> Unit,
    onSavePin: (String) -> Unit,
    onRequestDisablePin: () -> Unit,
    onToggleDeviceCredential: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val deviceLockAvailable = remember { AppLockHelper.isDeviceLockAvailable(context) }
    var showCreatePinDialog by remember { mutableStateOf(false) }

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
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "خزينة الخصوصية والقفل",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "التطبيقات المخفية والمقفلة وحماية رمز PIN",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Security Controls Card
                item {
                    OledCard(highlighted = state.settings.hasAppLockConfigured, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Security, contentDescription = null, tint = primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (state.settings.hasAppLockConfigured) {
                                            "الحماية مفعّلة (تشفير SHA-256 محلي)"
                                        } else {
                                            "لم يتم تعيين رمز حماية بعد"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "يُستخدم لقفل التطبيقات الحساسة وفتح هذه الخزينة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showCreatePinDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        if (state.settings.lockPinHash.isNullOrBlank()) "تعيين رمز PIN" else "تغيير الرمز"
                                    )
                                }
                                if (state.settings.hasAppLockConfigured) {
                                    OutlinedButton(
                                        onClick = onRequestDisablePin,
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("إزالة")
                                    }
                                }
                            }

                            if (deviceLockAvailable) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = "السماح بقفل شاشة الجهاز",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "استخدام بصمة أو رمز الهاتف الرسمي لفتح التطبيقات المقفلة",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.settings.useDeviceCredential,
                                        onCheckedChange = onToggleDeviceCredential
                                    )
                                }
                            }
                        }
                    }
                }

                // Hidden Apps Section
                item {
                    SectionHeader(
                        title = "التطبيقات المخفية (${state.hiddenApps.size})",
                        subtitle = "اضغط مطولاً على أي تطبيق في الرئيسية لإخفائه"
                    )
                }

                if (state.hiddenApps.isEmpty()) {
                    item {
                        OledCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "لا توجد تطبيقات مخفية حالياً.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(state.hiddenApps, key = { "hidden_${it.packageName}" }) { app ->
                        OledCard(onClick = { onLaunchApp(app) }, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LightweightAppBadge(app, state.settings.iconRenderMode, appsRepo, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "مخفي من الشاشة الرئيسية",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onUnhideApp(app) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Visibility,
                                        contentDescription = "إظهار التطبيق",
                                        tint = primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Locked Apps Section
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeader(
                        title = "التطبيقات المقفلة (${state.lockedApps.size})",
                        subtitle = "تطلب التحقق قبل الفتح"
                    )
                }

                if (state.lockedApps.isEmpty()) {
                    item {
                        OledCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "لا توجد تطبيقات مقفلة حالياً.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(state.lockedApps, key = { "locked_${it.packageName}" }) { app ->
                        OledCard(onClick = { onLaunchApp(app) }, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LightweightAppBadge(app, state.settings.iconRenderMode, appsRepo, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = primary, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "محمي برمز القفل",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = primary
                                        )
                                    }
                                }
                                IconButton(onClick = { onUnlockApp(app) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.LockOpen,
                                        contentDescription = "إلغاء القفل",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePinDialog) {
        PinLockDialog(
            title = "تعيين رمز PIN",
            subtitle = "اختر 4 أرقام لحماية التطبيقات المخفية والمقفلة",
            onSubmit = { pin ->
                onSavePin(pin)
                showCreatePinDialog = false
            },
            onDismiss = { showCreatePinDialog = false }
        )
    }
}
