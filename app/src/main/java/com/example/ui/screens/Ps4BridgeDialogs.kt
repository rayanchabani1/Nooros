package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ps4.PkgPayloadMode
import com.example.ps4.Ps4DeviceProfile
import com.example.ps4.Ps4ProfileStore
import com.example.ui.theme.JetBrainsMono

@Composable
fun Ps4ProfileEditorDialog(
    initial: Ps4DeviceProfile?,
    prefillIp: String? = null,
    onDismiss: () -> Unit,
    onSave: (Ps4DeviceProfile) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "PS4 الرئيسي") }
    var hostIp by remember(initial, prefillIp) { mutableStateOf(initial?.hostIp ?: prefillIp.orEmpty()) }
    var ftpPort by remember(initial) { mutableStateOf((initial?.ftpPort ?: 2121).toString()) }
    var pkgPort by remember(initial) { mutableStateOf((initial?.pkgApiPort ?: 12800).toString()) }
    var pkgPath by remember(initial) { mutableStateOf(initial?.pkgApiPath ?: "/api/install") }
    var binPort by remember(initial) { mutableStateOf((initial?.binLoaderPort ?: 9090).toString()) }
    var ftpUser by remember(initial) { mutableStateOf(initial?.ftpUsername ?: "anonymous") }
    var ftpPass by remember(initial) { mutableStateOf(initial?.ftpPassword ?: "") }
    var payloadMode by remember(initial) { mutableStateOf(initial?.payloadMode ?: PkgPayloadMode.DIRECT_PACKAGES) }

    val primary = MaterialTheme.colorScheme.primary
    val canSave = name.isNotBlank() && hostIp.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = if (initial == null) "إضافة جهاز PS4" else "تعديل إعدادات الجهاز",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الجهاز") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ps4_profile_name_input")
                )
                OutlinedTextField(
                    value = hostIp,
                    onValueChange = { hostIp = it.trim() },
                    label = { Text("عنوان IP الخاص بـ PS4") },
                    placeholder = { Text("192.168.1.100") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth().testTag("ps4_profile_ip_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ftpPort,
                        onValueChange = { ftpPort = it.filter(Char::isDigit).take(5) },
                        label = { Text("منفذ FTP") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = binPort,
                        onValueChange = { binPort = it.filter(Char::isDigit).take(5) },
                        label = { Text("BinLoader") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "إعدادات Remote PKG Installer:",
                    style = MaterialTheme.typography.labelMedium,
                    color = primary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.ui.components.StatusPill(
                        label = "12800 (القياسي)",
                        active = pkgPort == "12800",
                        onClick = { pkgPort = "12800"; pkgPath = "/api/install" }
                    )
                    com.example.ui.components.StatusPill(
                        label = "9090 (GoldHEN)",
                        active = pkgPort == "9090",
                        onClick = { pkgPort = "9090"; pkgPath = "/api/install" }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pkgPort,
                        onValueChange = { pkgPort = it.filter(Char::isDigit).take(5) },
                        label = { Text("منفذ PKG") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pkgPath,
                        onValueChange = { pkgPath = it },
                        label = { Text("مسار API") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }

                Text(
                    text = "صيغة JSON المرسلة:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PkgPayloadMode.entries.forEach { mode ->
                        com.example.ui.components.StatusPill(
                            label = mode.arabicLabel,
                            active = payloadMode == mode,
                            onClick = { payloadMode = mode }
                        )
                    }
                }

                Text(
                    text = "بيانات FTP (اختيارية لـ GoldHEN):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ftpUser,
                        onValueChange = { ftpUser = it },
                        label = { Text("المستخدم") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ftpPass,
                        onValueChange = { ftpPass = it },
                        label = { Text("كلمة المرور") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    val saved = Ps4DeviceProfile(
                        id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                        name = name.trim(),
                        hostIp = hostIp.trim(),
                        ftpPort = (ftpPort.toIntOrNull() ?: 2121).coerceIn(1, 65535),
                        pkgApiPort = (pkgPort.toIntOrNull() ?: 12800).coerceIn(1, 65535),
                        pkgApiPath = Ps4ProfileStore.normalizeApiPath(pkgPath),
                        binLoaderPort = (binPort.toIntOrNull() ?: 9090).coerceIn(1, 65535),
                        ftpUsername = ftpUser.trim().ifBlank { "anonymous" },
                        ftpPassword = ftpPass,
                        payloadMode = payloadMode
                    )
                    onSave(saved)
                },
                modifier = Modifier.testTag("ps4_profile_save_button")
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun Ps4ConfirmDialog(
    title: String,
    body: String,
    codePreview: String? = null,
    warning: String? = null,
    confirmLabel: String = "تأكيد وإرسال",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                if (!warning.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                if (!codePreview.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = codePreview,
                            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = if (isDestructive) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                else ButtonDefaults.buttonColors(),
                onClick = onConfirm
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun Ps4TextInputDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(enabled = text.isNotBlank(), onClick = { onConfirm(text.trim()) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
