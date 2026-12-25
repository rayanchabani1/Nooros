package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LinearProgressIndicator
import com.example.files.FileManagerEngine
import com.example.ps4.NoorHubCapabilityReport
import com.example.ps4.NoorHubDeviceMeta
import com.example.ps4.NoorHubFtpStorageSummary
import com.example.ps4.NoorHubSessionDuration
import com.example.ps4.NoorHubSessionHistoryEntry
import com.example.ps4.NoorHubTempSession
import com.example.ps4.NoorHubWebBookmark
import com.example.ps4.Ps4DeviceProfile
import com.example.ui.components.LtrContainer
import com.example.ui.components.OledCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NoorHubSessionTab(
    profile: Ps4DeviceProfile?,
    meta: NoorHubDeviceMeta?,
    report: NoorHubCapabilityReport?,
    tempSession: NoorHubTempSession,
    selectedDuration: NoorHubSessionDuration,
    storageSummary: NoorHubFtpStorageSummary,
    sessionHistory: List<NoorHubSessionHistoryEntry>,
    busy: Boolean,
    bookmarks: List<NoorHubWebBookmark>,
    compact: Boolean,
    onSelectDuration: (NoorHubSessionDuration) -> Unit,
    onDeploySession: () -> Unit,
    onRemoveSession: () -> Unit,
    onRefreshStorage: () -> Unit,
    onCleanCache: () -> Unit,
    onRestoreHistoryEntry: (NoorHubSessionHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    onPreviewHtml: () -> Unit,
    onExportHtml: () -> Unit,
    onOpenDualQr: () -> Unit,
    onShareProfileQr: () -> Unit,
    onOpenImportQr: () -> Unit,
    onAddBookmark: () -> Unit,
    onOpenBookmark: (NoorHubWebBookmark) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onOpenFullPs4Bridge: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val pad = if (compact) 11.dp else 15.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Temporary PS4 Settings-Styled Session Card
        item {
            OledCard(
                highlighted = tempSession.active,
                modifier = Modifier.fillMaxWidth().testTag("noorhub_temp_session_card")
            ) {
                Column(modifier = Modifier.padding(pad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (tempSession.active) Icons.Outlined.CheckCircle else Icons.Outlined.PowerSettingsNew,
                                contentDescription = null,
                                tint = if (tempSession.active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("جلسة NoorHub المؤقتة (قائمة PS4)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (tempSession.active) primary else MaterialTheme.colorScheme.outlineVariant).copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = when {
                                    tempSession.isExpired -> "انتهت المدة"
                                    tempSession.active -> "نشطة مؤقتاً"
                                    else -> "غير مفعّلة"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (tempSession.active && !tempSession.isExpired) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        "ترفع قائمة index.html بنمط إعدادات PS4 مع config.json خالٍ من كلمات السر إلى مجلد /data/noorhub/ فقط (بدون لمس /system أو SceShellUI).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NoorHubSessionDuration.entries.forEach { d ->
                            StatusPill(
                                label = d.arabicLabel,
                                active = selectedDuration == d,
                                onClick = { onSelectDuration(d) }
                            )
                        }
                    }

                    if (tempSession.active && tempSession.entryUrl.isNotBlank()) {
                        LtrContainer {
                            Text(
                                tempSession.entryUrl,
                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                                color = primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            enabled = profile != null && !busy,
                            onClick = onDeploySession,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("noorhub_deploy_session_btn")
                        ) {
                            Text("تفعيل جلسة مؤقتة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            enabled = profile != null && !busy,
                            onClick = onRemoveSession,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("noorhub_remove_session_btn")
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "إنهاء وتنظيف", tint = errorColor, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إنهاء وحذف")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(enabled = profile != null, onClick = onPreviewHtml) {
                            Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("معاينة القائمة")
                        }
                        OutlinedButton(enabled = profile != null, onClick = onExportHtml) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تصدير HTML")
                        }
                        if (profile != null && meta != null) {
                            OutlinedButton(onClick = onOpenDualQr, modifier = Modifier.testTag("noorhub_dual_qr_btn")) {
                                Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("QR مزدوج")
                            }
                        }
                    }
                }
            }
        }

        // Live FTP /data/pkg Storage Bar + Smart Local Cache Clean
        item {
            OledCard(modifier = Modifier.fillMaxWidth().testTag("noorhub_storage_card")) {
                Column(modifier = Modifier.padding(pad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("مساحة FTP (/data/pkg) والكاش", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill(
                            label = if (storageSummary.sessionInstalled) "/data/noorhub ✓" else "بدون جلسة",
                            active = storageSummary.sessionInstalled
                        )
                    }
                    val totalLocal = storageSummary.localStagingBytes
                    val localProgress = (totalLocal.toFloat() / (512f * 1024f * 1024f)).coerceIn(0f, 1f)
                    LtrContainer {
                        Text(
                            text = "FTP /data/pkg: ${storageSummary.pkgFileCount} ملف (${FileManagerEngine.formatSize(storageSummary.pkgTotalBytes)})" +
                                " • Local Cache: ${FileManagerEngine.formatSize(totalLocal)}",
                            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { localProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    storageSummary.error?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = errorColor)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = profile != null, onClick = onRefreshStorage) {
                            Text("فحص FTP")
                        }
                        OutlinedButton(enabled = totalLocal > 0L, onClick = onCleanCache) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تنظيف الكاش")
                        }
                    }
                }
            }
        }

        // Honest Safety Note on Native Sony Settings
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "ملاحظة تقنية: حقن عنصر فعلي داخل قائمة Settings الأصلية في Sony يتطلب ترقيع SceShellUI بـ offsets خاصة بكل إصدار نظام وهو خطر على الكونسول؛ لذلك يعمل NoorHub بأمان عبر /data/noorhub/ وwebsrv (8080) ومتصفح PS4 فقط.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 6 Phone Connection Methods Quick Hub
        item {
            OledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(pad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("طرق الاتصال الـ 6 من الجوال", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val mList = listOf(
                        "1. فحص LAN وبروفايلات متعددة" to (profile != null),
                        "2. جسر FTP (2121) وRPI (12800)" to (report?.ftpOpen == true || report?.rpiOpen == true),
                        "3. Payload .bin/.elf → 9090 / 9021 / 9020" to (report?.binLoaderOpen == true || report?.elfldrOpen == true),
                        "4. مشاركة QR وJSON آمن بدون كلمات سر" to true,
                        "5. فاحص NoorOS Companion (9095)" to (report?.companionOpen == true),
                        "6. روابط websrv / WebUI بمتصفح آمن" to (report?.webSrvOpen == true || bookmarks.isNotEmpty())
                    )
                    mList.forEach { (label, ok) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(
                                if (ok) "جاهز" else "تحقّق",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ok) primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(enabled = profile != null, onClick = onShareProfileQr) {
                            Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("مشاركة QR البروفايل")
                        }
                        OutlinedButton(onClick = onOpenImportQr) {
                            Text("استيراد QR / JSON")
                        }
                        OutlinedButton(onClick = onOpenFullPs4Bridge) {
                            Text("فتح /ps4 الكامل")
                        }
                    }
                }
            }
        }

        // Session History Log with Safe Restore (Zero Passwords)
        if (sessionHistory.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("سجل الجلسات المؤقتة (${sessionHistory.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onClearHistory) { Text("مسح السجل") }
                }
            }
            items(sessionHistory.take(5), key = { it.id }) { entry ->
                val timeStr = SimpleDateFormat("MM/dd HH:mm", Locale.US).format(Date(entry.startedAtMs))
                OledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${entry.profileName} • ${entry.duration.arabicLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            LtrContainer {
                                Text(
                                    "$timeStr • ${entry.model.id.uppercase(Locale.US)} • ${entry.stack.shortTag}",
                                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(entry.statusLabel, style = MaterialTheme.typography.labelSmall, color = primary)
                        }
                        TextButton(onClick = { onRestoreHistoryEntry(entry) }) {
                            Text("استرجاع")
                        }
                    }
                }
            }
        }

        // WebUI / websrv Bookmarks
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("روابط websrv وWebUI (${bookmarks.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TextButton(onClick = onAddBookmark) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("إضافة رابط")
                }
            }
        }

        if (bookmarks.isEmpty() && profile != null && meta != null) {
            item {
                val wsUrl = "http://${profile.hostIp}:${meta.webUiPort}"
                OledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("خادم websrv الافتراضي", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            LtrContainer {
                                Text(wsUrl, style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        OutlinedButton(onClick = { onOpenBookmark(NoorHubWebBookmark(title = "websrv", url = wsUrl)) }) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("فتح")
                        }
                    }
                }
            }
        } else {
            items(bookmarks, key = { it.id }) { bm ->
                val nonLanHttp = bm.url.startsWith("http://", true) && !bm.isLocalOnly
                OledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bm.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            LtrContainer {
                                Text(bm.url, style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (nonLanHttp) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = errorColor, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("HTTP غير مشفّر خارج الشبكة المحلية", style = MaterialTheme.typography.labelSmall, color = errorColor)
                                }
                            }
                        }
                        IconButton(onClick = { onOpenBookmark(bm) }) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = "فتح", tint = primary)
                        }
                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = errorColor)
                        }
                    }
                }
            }
        }
    }
}
