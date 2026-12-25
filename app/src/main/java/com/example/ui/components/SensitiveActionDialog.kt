package com.example.ui.components

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.RootBridgeManager
import com.example.system.VisualRootBackupStore
import com.example.ui.theme.JetBrainsMono

enum class ActionRiskLevel(val arabicLabel: String) {
    LOW("منخفض"),
    MEDIUM("متوسط"),
    HIGH("حساس")
}

data class PendingSensitiveAction(
    val title: String,
    val impactText: String,
    val commandPreview: String,
    val riskLevel: ActionRiskLevel,
    val confirmButtonLabel: String = "تأكيد وتنفيذ",
    val onConfirm: () -> Unit
)

data class PreFlightSafetyStatus(
    val batteryPercent: Int,
    val batterySafe: Boolean,
    val hasBackup: Boolean,
    val rootLinked: Boolean
) {
    val allOk: Boolean get() = batterySafe && rootLinked
}

fun readPreFlightSafety(context: android.content.Context): PreFlightSafetyStatus {
    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)
    val pct = if (level >= 0) ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100) else 100
    val backup = VisualRootBackupStore(context).load()
    val linked = RootBridgeManager.state.value.isConnected
    return PreFlightSafetyStatus(
        batteryPercent = pct,
        batterySafe = pct >= 15,
        hasBackup = backup.hasSnapshot,
        rootLinked = linked
    )
}

@Composable
fun PreFlightSafetyStrip(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val status = remember { readPreFlightSafety(context) }
    val primary = MaterialTheme.colorScheme.primary
    val warn = MaterialTheme.colorScheme.tertiary

    OledCard(
        highlighted = status.allOk,
        modifier = modifier
            .fillMaxWidth()
            .testTag("preflight_safety_strip")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = if (status.allOk) primary else warn,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "فحص السلامة قبل التعديل (Pre-Flight)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SafetyMiniBadge(
                    label = "بطارية ${status.batteryPercent}%",
                    ok = status.batterySafe,
                    modifier = Modifier.weight(1f)
                )
                SafetyMiniBadge(
                    label = if (status.hasBackup) "نسخة محفوظة" else "بلا نسخة بعد",
                    ok = status.hasBackup,
                    modifier = Modifier.weight(1f)
                )
                SafetyMiniBadge(
                    label = if (status.rootLinked) "uid=0 متصل" else "غير مرتبط",
                    ok = status.rootLinked,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SafetyMiniBadge(
    label: String,
    ok: Boolean,
    modifier: Modifier = Modifier
) {
    val tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tint,
                maxLines = 1
            )
        }
    }
}

/**
 * Unified OLED confirmation modal for every sensitive system or root tweak in NoorOS v0.0.6.
 * Shows the exact shell command, risk level badge, and live Pre-Flight Safety Check.
 */
@Composable
fun SensitiveActionDialog(
    action: PendingSensitiveAction,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val safety = remember(action) { readPreFlightSafety(context) }
    val primary = MaterialTheme.colorScheme.primary
    val warn = MaterialTheme.colorScheme.tertiary
    val err = MaterialTheme.colorScheme.error

    val riskColor = when (action.riskLevel) {
        ActionRiskLevel.LOW -> primary
        ActionRiskLevel.MEDIUM -> warn
        ActionRiskLevel.HIGH -> err
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        modifier = Modifier.testTag("sensitive_action_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (action.riskLevel == ActionRiskLevel.HIGH) {
                            Icons.Outlined.Security
                        } else {
                            Icons.Outlined.Shield
                        },
                        contentDescription = null,
                        tint = riskColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = action.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = riskColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, riskColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = action.riskLevel.arabicLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = riskColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = action.impactText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "الأمر الحقيقي الذي سيُنفّذ:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$ ${action.commandPreview}",
                            style = TextStyle(
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = primary
                        )
                    }
                }

                // Live Pre-Flight Safety Checks
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "فحص السلامة قبل التنفيذ:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SafetyCheckLine(
                        icon = if (safety.batterySafe) Icons.Outlined.BatteryStd else Icons.Outlined.BatteryAlert,
                        text = if (safety.batterySafe) "البطارية آمنة (${safety.batteryPercent}%)" else "تحذير: البطارية منخفضة (${safety.batteryPercent}%)",
                        ok = safety.batterySafe
                    )
                    SafetyCheckLine(
                        icon = if (safety.hasBackup) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                        text = if (safety.hasBackup) "توجد نسخة احتياطية محفوظة للاسترجاع" else "ستُحفظ القيمة الأصلية تلقائياً قبل التنفيذ",
                        ok = true
                    )
                    SafetyCheckLine(
                        icon = if (safety.rootLinked) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                        text = if (safety.rootLinked) "اتصال الروت (uid=0) نشط وجاهز" else "الروت غير مرتبط — قد يفشل التنفيذ",
                        ok = safety.rootLinked
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    action.onConfirm()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (action.riskLevel == ActionRiskLevel.HIGH) err else primary,
                    contentColor = if (action.riskLevel == ActionRiskLevel.HIGH) {
                        MaterialTheme.colorScheme.onError
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                ),
                modifier = Modifier.testTag("sensitive_action_confirm_button")
            ) {
                Text(action.confirmButtonLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("sensitive_action_cancel_button")
            ) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
private fun SafetyCheckLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    ok: Boolean
) {
    val tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (ok) MaterialTheme.colorScheme.onSurfaceVariant else tint
        )
    }
}
