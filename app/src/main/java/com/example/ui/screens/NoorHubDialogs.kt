package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ps4.NoorHubQrHelper
import com.example.ps4.NoorHubWebBookmark
import com.example.ui.components.LtrCodeBlock
import com.example.ui.components.LtrContainer
import com.example.ui.theme.JetBrainsMono

@Composable
fun NoorHubQrShareDialog(
    title: String,
    subtitle: String,
    payloadText: String,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val qrBitmap = remember(payloadText) { NoorHubQrHelper.generateQrBitmap(payloadText, 512) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (qrBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "رمز QR",
                            modifier = Modifier.size(210.dp).padding(10.dp)
                        )
                    }
                }
                LtrCodeBlock(text = payloadText)
            }
        },
        confirmButton = {
            Button(onClick = {
                clipboard.setText(AnnotatedString(payloadText))
                onNotify("تم نسخ الكود/الرابط")
            }) { Text("نسخ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}

@Composable
fun NoorHubQrImportDialog(
    onImport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var raw by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("استيراد بروفايل NoorHub (QR / JSON)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "الصق نص noorhub://profile?data=... أو كائن JSON الخالي من كلمات السر:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LtrContainer {
                    OutlinedTextField(
                        value = raw,
                        onValueChange = { raw = it },
                        label = { Text("noorhub:// أو JSON") },
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 180.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(enabled = raw.isNotBlank(), onClick = { onImport(raw) }) { Text("استيراد") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun NoorHubBookmarkDialog(
    onAdd: (NoorHubWebBookmark) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("http://") }
    var desc by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة رابط WebUI / websrv") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("الاسم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LtrContainer {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it; err = null },
                        label = { Text("الرابط (HTTP محلي أو HTTPS)") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("وصف (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val clean = url.trim()
                if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) {
                    err = "الرابط يجب أن يبدأ بـ http:// أو https://"
                } else {
                    val isLocal = clean.contains("192.168.") || clean.contains("10.") || clean.contains("172.")
                    onAdd(
                        NoorHubWebBookmark(
                            title = title.trim().ifBlank { clean },
                            url = clean,
                            description = desc.trim(),
                            isLocalOnly = isLocal
                        )
                    )
                }
            }) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun NoorHubHtmlPreviewDialog(
    html: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("معاينة قائمة NoorHub المؤقتة") },
        text = {
            androidx.compose.ui.viewinterop.AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp, max = 440.dp)
                    .background(Color.Black),
                factory = { ctx ->
                    android.webkit.WebView(ctx).apply {
                        settings.javaScriptEnabled = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                    }
                }
            )
        },
        confirmButton = { Button(onClick = onDismiss) { Text("إغلاق") } }
    )
}

@Composable
fun NoorHubDualQrDialog(
    browserUrl: String,
    webSrvUrl: String,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var mode by remember { mutableStateOf("websrv") }
    val activeUrl = if (mode == "websrv") webSrvUrl else browserUrl
    val qrBitmap = remember(activeUrl) { NoorHubQrHelper.generateQrBitmap(activeUrl, 512) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("QR مزدوج (متصفح PS4 / websrv)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.ui.components.StatusPill(
                        label = "websrv :8080",
                        active = mode == "websrv",
                        onClick = { mode = "websrv" }
                    )
                    com.example.ui.components.StatusPill(
                        label = "متصفح PS4",
                        active = mode == "browser",
                        onClick = { mode = "browser" }
                    )
                }
                Text(
                    if (mode == "websrv") "يفتح واجهة جلسة NoorHub المؤقتة داخل /data/noorhub/index.html"
                    else "يفتح الصفحة الرئيسية لخادم الويب المحلي على الكونسول",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (qrBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "رمز QR مزدوج",
                            modifier = Modifier.size(210.dp).padding(10.dp)
                        )
                    }
                }
                LtrCodeBlock(text = activeUrl)
            }
        },
        confirmButton = {
            Button(onClick = {
                clipboard.setText(AnnotatedString(activeUrl))
                onNotify("تم نسخ الرابط")
            }) { Text("نسخ الرابط") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}

@Composable
fun NoorHubDiagnosticsDialog(
    reportTxt: String,
    reportJson: String,
    onCopy: (String) -> Unit,
    onExportJson: () -> Unit,
    onDismiss: () -> Unit
) {
    var asJson by remember { mutableStateOf(false) }
    val activeText = if (asJson) reportJson else reportTxt
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تقرير تشخيص GitHub Issues") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.ui.components.StatusPill(
                        label = "TXT / Markdown",
                        active = !asJson,
                        onClick = { asJson = false }
                    )
                    com.example.ui.components.StatusPill(
                        label = "JSON",
                        active = asJson,
                        onClick = { asJson = true }
                    )
                }
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    LtrCodeBlock(text = activeText)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCopy(activeText) }) { Text("نسخ") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onExportJson) { Text("حفظ JSON") }
                TextButton(onClick = onDismiss) { Text("إغلاق") }
            }
        }
    )
}
