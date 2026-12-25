package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ps4.PkgCatalogItem
import com.example.ps4.PkgRegion
import com.example.ps4.PkgSource
import com.example.ps4.PkgSourceType
import com.example.ps4.PkgSourcesClient
import com.example.ps4.PkgSourcesStore
import com.example.ui.components.LtrCodeBlock
import com.example.ui.components.LtrContainer
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono

@Composable
fun PkgSourceEditorDialog(
    existing: PkgSource?,
    onSave: (PkgSource) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var url by remember { mutableStateOf(existing?.url.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var type by remember { mutableStateOf(existing?.type ?: PkgSourceType.WEB_BOOKMARK) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة مصدر PKG" else "تعديل المصدر") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المصدر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LtrContainer {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it; err = null },
                        label = { Text("الرابط (HTTPS)") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PkgSourceType.entries.forEach { t ->
                        StatusPill(
                            label = t.arabicLabel,
                            active = type == t,
                            onClick = { type = t }
                        )
                    }
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("وصف مختصر (اختياري)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val cleanUrl = url.trim()
                if (name.isBlank()) {
                    err = "أدخل اسم المصدر"
                } else if (type == PkgSourceType.JSON_HTTPS && !cleanUrl.startsWith("https://", true)) {
                    err = "مصادر JSON البعيدة يجب أن تبدأ بـ https://"
                } else if (!cleanUrl.startsWith("http://", true) && !cleanUrl.startsWith("https://", true)) {
                    err = "الرابط يجب أن يبدأ بـ https:// أو http://"
                } else {
                    onSave(
                        (existing ?: PkgSource(name = name.trim(), url = cleanUrl)).copy(
                            name = name.trim(),
                            url = cleanUrl,
                            type = type,
                            description = desc.trim()
                        )
                    )
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun PkgManualItemDialog(
    client: PkgSourcesClient,
    onAdd: (PkgCatalogItem) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var titleId by remember { mutableStateOf("") }
    var sizeText by remember { mutableStateOf("") }
    var region by remember { mutableStateOf(PkgRegion.AR) }
    var tagsText by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة حزمة يدوياً") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم الحزمة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LtrContainer {
                    OutlinedTextField(
                        value = url,
                        onValueChange = {
                            url = it
                            err = null
                            if (titleId.isBlank()) titleId = client.extractTitleId(it)
                        },
                        label = { Text("رابط PKG المباشر") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                        LtrContainer {
                            OutlinedTextField(
                                value = titleId,
                                onValueChange = { titleId = it.uppercase().take(9) },
                                label = { Text("Title ID") },
                                placeholder = { Text("CUSA00001") },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                        LtrContainer {
                            OutlinedTextField(
                                value = sizeText,
                                onValueChange = { sizeText = it },
                                label = { Text("الحجم") },
                                placeholder = { Text("2.5 GB") },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PkgRegion.AR, PkgRegion.EUR, PkgRegion.USA, PkgRegion.JPN, PkgRegion.UNKNOWN).forEach { r ->
                        StatusPill(label = r.arabicLabel, active = region == r, onClick = { region = r })
                    }
                }
                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text("وسوم مفصولة بفاصلة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (!client.isValidHttpUrl(url)) {
                    err = "أدخل رابط http:// أو https:// صالح"
                } else {
                    val cleanTitle = title.trim().ifBlank { client.inferNameFromUrl(url) }
                    val tags = tagsText.split(',').map { it.trim() }.filter { it.isNotBlank() }
                    onAdd(
                        PkgCatalogItem(
                            sourceId = "manual",
                            sourceName = "إدخال يدوي",
                            title = cleanTitle,
                            titleId = titleId.trim().ifBlank { client.extractTitleId("$cleanTitle $url") },
                            region = region,
                            sizeBytes = client.parseSizeBytes(sizeText),
                            url = url.trim(),
                            tags = tags
                        )
                    )
                }
            }) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun PkgJsonImportDialog(
    onImportJson: (String) -> Unit,
    onImportBatchUrls: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var rawText by remember { mutableStateOf("") }
    var modeJson by remember { mutableStateOf(true) }
    val template = remember { PkgSourcesStore.sampleJsonTemplate() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("استيراد JSON أو روابط متعددة") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(label = "قالب JSON", active = modeJson, onClick = { modeJson = true })
                    StatusPill(label = "روابط متعددة", active = !modeJson, onClick = { modeJson = false })
                }
                LtrContainer {
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text(if (modeJson) "الصق JSON القياسي" else "الصق رابطاً أو عدة روابط") },
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp)
                    )
                }
                if (modeJson) {
                    Text("نموذج JSON القياسي:", style = MaterialTheme.typography.labelSmall)
                    LtrCodeBlock(text = template)
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(template))
                        onNotify("تم نسخ قالب JSON القياسي")
                    }) {
                        Text("نسخ قالب JSON")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = rawText.isNotBlank(),
                onClick = {
                    if (modeJson) onImportJson(rawText) else onImportBatchUrls(rawText)
                }
            ) { Text("استيراد") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun PkgDiagnosticDialog(
    report: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تقرير تشخيص الرابط") },
        text = {
            Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                LtrCodeBlock(text = report)
            }
        },
        confirmButton = { Button(onClick = onCopy) { Text("نسخ التقرير") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
