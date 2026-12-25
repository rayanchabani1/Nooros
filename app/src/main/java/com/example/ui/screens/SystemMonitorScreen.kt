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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.InstalledAppsRepository
import com.example.system.NetworkKind
import com.example.system.SystemTelemetryProvider
import com.example.ui.NoorUiState
import com.example.ui.components.LightweightAppBadge
import com.example.ui.components.OledCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import java.util.Locale

@Composable
fun SystemMonitorScreen(
    state: NoorUiState,
    appsRepo: InstalledAppsRepository,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSetWeekly: (Boolean) -> Unit,
    onOpenUsageAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tel = state.telemetry
    val primary = MaterialTheme.colorScheme.primary
    val netIcon = when (tel.networkKind) {
        NetworkKind.WIFI -> Icons.Outlined.Wifi
        NetworkKind.CELLULAR -> Icons.Outlined.SignalCellularAlt
        NetworkKind.ETHERNET -> Icons.Outlined.Wifi
        NetworkKind.OFFLINE -> Icons.Outlined.WifiOff
    }

    val rankedApps = if (tel.usageAccessGranted) {
        state.allApps
            .map { app -> app to if (state.monitorWeekly) app.systemUsageWeekMs else app.systemUsageTodayMs }
            .filter { it.second > 0L }
            .sortedByDescending { it.second }
            .take(20)
    } else {
        state.allApps
            .filter { it.launchCount > 0 }
            .sortedByDescending { it.launchCount }
            .take(15)
            .map { it to (it.launchCount * 60_000L) }
    }

    val maxUsageVal = rankedApps.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L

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
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            text = "مراقب النظام والاستخدام الرسمي",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "قراءات مباشرة وحقيقية من خدمات أندرويد",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "تحديث",
                        tint = primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Battery & Network Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OledCard(highlighted = tel.isCharging, modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (tel.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                                    contentDescription = null,
                                    tint = primary
                                )
                                Text(
                                    text = "${tel.batteryPercent}%",
                                    style = TextStyle(
                                        fontFamily = JetBrainsMono,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${tel.chargeSourceLabel} · ${String.format(Locale.US, "%.1f°C", tel.batteryTempCelsius)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "الحالة: ${tel.batteryHealthLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OledCard(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = netIcon,
                                    contentDescription = null,
                                    tint = if (tel.networkKind != NetworkKind.OFFLINE) primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = tel.networkKind.arabicLabel,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        tel.networkKind == NetworkKind.OFFLINE -> "لا يوجد اتصال نشط"
                                        tel.isNetworkMetered -> "شبكة محدودة (Metered)"
                                        else -> "شبكة غير محدودة"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "التطبيقات المثبتة: ${state.allApps.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primary
                                )
                            }
                        }
                    }
                }

                // Storage & RAM Real Bars
                item {
                    OledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Internal Storage
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("مساحة التخزين الداخلية", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        text = "حر ${SystemTelemetryProvider.formatBytesGb(tel.storageFreeBytes)} / ${SystemTelemetryProvider.formatBytesGb(tel.storageTotalBytes)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { tel.storageUsedRatio },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    color = primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }

                            // Device RAM
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Memory, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("الذاكرة العشوائية (RAM)", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        text = "${tel.ramUsedMb} / ${tel.ramTotalMb} MB",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { tel.ramUsedRatio },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    color = primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("ذاكرة اللانشر الفعلية", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${tel.appHeapUsedMb} / ${tel.appHeapMaxMb} MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Official UsageStatsManager Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = if (tel.usageAccessGranted) "إحصائيات الاستخدام الرسمية" else "سجل اللانشر المحلي",
                            subtitle = if (tel.usageAccessGranted) {
                                "البيانات قادمة مباشرة من UsageStatsManager"
                            } else {
                                "فعّل إذن الوصول للاستخدام لعرض الوقت الحقيقي لكل تطبيق"
                            }
                        )
                    }
                }

                if (!tel.usageAccessGranted) {
                    item {
                        OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "منح إذن إحصائيات الاستخدام الرسمي",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "حتى يمنح المستخدم هذا الإذن من إعدادات أندرويد، يعرض التطبيق بصدق عدد مرات الفتح من داخل NoorOS فقط دون أي أرقام تقريبية.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onOpenUsageAccess,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("فتح إعدادات إذن الاستخدام")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                label = "اليوم",
                                active = !state.monitorWeekly,
                                onClick = { onSetWeekly(false) }
                            )
                            StatusPill(
                                label = "آخر 7 أيام",
                                active = state.monitorWeekly,
                                onClick = { onSetWeekly(true) }
                            )
                        }
                    }
                }

                if (rankedApps.isEmpty()) {
                    item {
                        OledCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "لا توجد جلسات استخدام مسجلة بعد.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(rankedApps, key = { it.first.packageName }) { (app, valueMs) ->
                        val ratio = (valueMs.toFloat() / maxUsageVal.toFloat()).coerceIn(0f, 1f)
                        OledCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LightweightAppBadge(app, state.settings.iconRenderMode, appsRepo, size = 40.dp, showLockBadge = false)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (tel.usageAccessGranted) {
                                                SystemTelemetryProvider.formatDurationArabic(valueMs)
                                            } else {
                                                "${app.launchCount} فتح"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                        color = primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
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
