package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.system.RootBridgeManager
import com.example.system.RootLinkStatus
import com.example.system.SystemControlsHelper
import kotlinx.coroutines.launch

/**
 * Recommends System Dark Mode for the best OLED experience and provides an instant "تفعيل" button.
 * Uses real RootBridgeManager command when linked with root, or safely opens Display Settings otherwise.
 */
@Composable
fun DarkModeRecommendationCard(
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val primary = MaterialTheme.colorScheme.primary
    val rootState by RootBridgeManager.state.collectAsState()
    val isDark = RootBridgeManager.isSystemDarkMode(context)

    OledCard(
        highlighted = !isDark,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dark_mode_recommendation_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = primary.copy(alpha = 0.16f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DarkMode,
                        contentDescription = "الوضع الداكن",
                        tint = primary,
                        modifier = Modifier.padding(9.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "لأفضل تجربة، يُنصح بالوضع الداكن",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isDark) {
                            "الوضع الداكن مفعّل الآن على النظام"
                        } else if (rootState.isConnected) {
                            "اضغط تفعيل لتطبيق الوضع الداكن فوراً عبر الروت"
                        } else {
                            "اضغط تفعيل لفتح إعدادات الشاشة وضبط الوضع الداكن"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isDark) {
                Surface(
                    shape = CircleShape,
                    color = primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "مفعّل",
                            tint = primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "مفعّل",
                            style = MaterialTheme.typography.labelMedium,
                            color = primary
                        )
                    }
                }
            } else {
                Button(
                    onClick = {
                        if (rootState.isConnected) {
                            scope.launch {
                                val ok = RootBridgeManager.setSystemDarkMode(true)
                                onNotify(
                                    if (ok) "تم تفعيل الوضع الداكن للنظام بنجاح"
                                    else "تعذر التبديل تلقائياً — تم فتح إعدادات الشاشة"
                                )
                                if (!ok) SystemControlsHelper.openDisplaySettings(context)
                            }
                        } else {
                            onNotify("لأفضل تجربة فعّل الوضع الداكن من إعدادات الشاشة")
                            SystemControlsHelper.openDisplaySettings(context)
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("enable_dark_mode_button")
                ) {
                    Text("تفعيل", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Real Root (su) link card with genuine uid=0 verification and strictly whitelisted system controls.
 */
@Composable
fun RootLinkCard(
    onNotify: (String) -> Unit,
    showQuickTogglesWhenConnected: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val rootState by RootBridgeManager.state.collectAsState()
    val isChecking = rootState.status == RootLinkStatus.CHECKING

    OledCard(
        highlighted = rootState.isConnected,
        modifier = modifier
            .fillMaxWidth()
            .testTag("root_link_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = (if (rootState.isConnected) primary else tertiary).copy(alpha = 0.16f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = "الربط بروت",
                            tint = if (rootState.isConnected) primary else tertiary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ربط بروت (تحكم شامل بالنظام)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = rootState.status.arabicLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (rootState.status) {
                                RootLinkStatus.CONNECTED -> primary
                                RootLinkStatus.DENIED, RootLinkStatus.UNAVAILABLE -> tertiary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            Text(
                text = rootState.detailMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (rootState.isConnected) {
                    OutlinedButton(
                        onClick = {
                            RootBridgeManager.disconnect()
                            onNotify("تم قطع الربط بالروت داخل NoorOS")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("root_disconnect_button")
                    ) {
                        Icon(Icons.Outlined.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("قطع الربط بالروت")
                    }
                } else {
                    Button(
                        onClick = {
                            scope.launch {
                                val res = RootBridgeManager.requestRootLink(context)
                                onNotify(res.status.arabicLabel)
                            }
                        },
                        enabled = !isChecking,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("root_connect_button")
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isChecking) "جاري طلب صلاحية الروت…" else "ربط بروت لتحكم نظام شامل")
                    }
                }
            }

            if (rootState.isConnected && showQuickTogglesWhenConnected) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RootQuickActionChip("الوضع الداكن", Icons.Outlined.DarkMode, Modifier.weight(1f)) {
                            scope.launch {
                                val ok = RootBridgeManager.setSystemDarkMode(true)
                                onNotify(if (ok) "تم تفعيل الوضع الداكن" else "فشل تنفيذ الأمر")
                            }
                        }
                        RootQuickActionChip("سطوع تلقائي", Icons.Outlined.BrightnessAuto, Modifier.weight(1f)) {
                            scope.launch {
                                val ok = RootBridgeManager.setAutoBrightness(true)
                                onNotify(if (ok) "تم تفعيل السطوع التلقائي" else "فشل تنفيذ الأمر")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RootQuickActionChip("تشغيل Wi-Fi", Icons.Outlined.Wifi, Modifier.weight(1f)) {
                            scope.launch {
                                val ok = RootBridgeManager.setWifiEnabled(true)
                                onNotify(if (ok) "تم تشغيل Wi-Fi" else "فشل تنفيذ الأمر")
                            }
                        }
                        RootQuickActionChip("توفير الطاقة", Icons.Outlined.BatterySaver, Modifier.weight(1f)) {
                            scope.launch {
                                val ok = RootBridgeManager.setPowerSaveMode(true)
                                onNotify(if (ok) "تم تفعيل توفير الطاقة" else "فشل تنفيذ الأمر")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RootQuickActionChip("بلوتوث", Icons.Outlined.Bluetooth, Modifier.weight(1f)) {
                            scope.launch {
                                val ok = RootBridgeManager.setBluetoothEnabled(true)
                                onNotify(if (ok) "تم تشغيل البلوتوث" else "فشل تنفيذ الأمر")
                            }
                        }
                        RootQuickActionChip("بيانات الهاتف", Icons.Outlined.CellTower, Modifier.weight(1f)) {
                            scope.launch {
                                val ok = RootBridgeManager.setMobileDataEnabled(true)
                                onNotify(if (ok) "تم تفعيل بيانات الهاتف" else "فشل تنفيذ الأمر")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RootQuickActionChip(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, primary.copy(alpha = 0.3f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = primary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
