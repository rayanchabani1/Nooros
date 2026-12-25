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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.files.FileManagerEngine
import com.example.ps4.Ps4TransferStore
import com.example.ps4.TransferJob
import com.example.ps4.TransferJobStatus
import com.example.ps4.TransferSettings
import com.example.ui.components.LtrContainer
import com.example.ui.components.OledCard
import com.example.ui.components.SpeedEtaChart
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEta
import com.example.ui.components.formatSpeedMb
import com.example.ui.theme.JetBrainsMono

@Composable
fun Ps4SmartQueueTab(
    jobs: List<TransferJob>,
    settings: TransferSettings,
    onUpdateSettings: (TransferSettings) -> Unit,
    onPauseJob: (String) -> Unit,
    onResumeOrRetryJob: (String) -> Unit,
    onCancelJob: (String) -> Unit,
    onRemoveJob: (String) -> Unit,
    onClearFinished: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val activeJob = remember(jobs) { jobs.firstOrNull { it.status.isActive } }
    val stagingBytes = remember(jobs) { Ps4TransferStore.stagingSizeBytes(context) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Speed & ETA Chart
        item {
            if (activeJob != null) {
                SpeedEtaChart(
                    samplesBytesPerSec = activeJob.speedSamples,
                    currentBytesPerSec = activeJob.speedBytesPerSec,
                    etaSeconds = activeJob.etaSeconds,
                    label = "${activeJob.status.arabicLabel}: ${activeJob.chosenRoute.shortBadge}",
                    modifier = Modifier.testTag("ps4_speed_eta_chart")
                )
            } else {
                SpeedEtaChart(
                    samplesBytesPerSec = jobs.firstOrNull()?.speedSamples.orEmpty(),
                    currentBytesPerSec = 0L,
                    etaSeconds = null,
                    label = "مراقب السرعة والزمن المتبقي (جاهز)"
                )
            }
        }

        // Queue Header & Staging Temp Cleanup
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "طابور النقل الدائم (${jobs.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (stagingBytes > 0L) {
                        TextButton(onClick = {
                            val (cnt, freed) = Ps4TransferStore.clearStaging(context)
                            onNotify("تم تنظيف $cnt ملف مؤقت (${FileManagerEngine.formatSize(freed)})")
                        }) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تنظيف ${FileManagerEngine.formatSize(stagingBytes)}")
                        }
                    }
                    if (jobs.any { it.status.isTerminal }) {
                        TextButton(onClick = onClearFinished) {
                            Text("مسح المكتمل")
                        }
                    }
                }
            }
        }

        if (jobs.isEmpty()) {
            item {
                OledCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "الطابور فارغ حالياً. أضف روابط .pkg من تبويب «PKG وPayload» أو ارفع ملفاً من مدير الملفات وسيتم حفظ المهام تلقائياً لاستكمالها في أي وقت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(jobs, key = { it.id }) { job ->
                OledCard(
                    highlighted = job.status.isActive,
                    modifier = Modifier.fillMaxWidth().testTag("ps4_queue_item_${job.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val icon = when (job.status) {
                                TransferJobStatus.COMPLETED -> Icons.Outlined.CheckCircle
                                TransferJobStatus.FAILED -> Icons.Outlined.ErrorOutline
                                else -> Icons.Outlined.Tune
                            }
                            val tint = when (job.status) {
                                TransferJobStatus.FAILED -> errorColor
                                TransferJobStatus.COMPLETED, TransferJobStatus.DOWNLOADING, TransferJobStatus.UPLOADING -> primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    job.fileName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${job.profileName} • ${job.status.arabicLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.35f))
                            ) {
                                LtrContainer {
                                    Text(
                                        job.chosenRoute.shortBadge,
                                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        if (job.totalBytes > 0L || job.status.isActive) {
                            LinearProgressIndicator(
                                progress = { job.progressFraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                            LtrContainer {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${FileManagerEngine.formatSize(job.bytesDone)} / ${FileManagerEngine.formatSize(job.totalBytes)} (${(job.progressFraction * 100).toInt()}%)",
                                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (job.status.isActive) {
                                        Text(
                                            "${formatSpeedMb(job.speedBytesPerSec)} • ETA ${formatEta(job.etaSeconds)}",
                                            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                            color = primary
                                        )
                                    }
                                }
                            }
                        }

                        if (job.routeReason.isNotBlank() || job.segmentCount > 1 || job.ftpFallbackUsed) {
                            val partsInfo = if (job.segmentCount > 1) "تقسيم x${job.segmentCount}" else "بث x1"
                            val ftpInfo = "FTP ${job.ftpBufferKb}KB" + if (job.ftpFallbackUsed) " (تراجع تلقائي)" else ""
                            Text(
                                listOfNotNull(
                                    job.routeReason.takeIf { it.isNotBlank() },
                                    "$partsInfo • $ftpInfo"
                                ).joinToString(" | "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (job.stagedFileDeleted) {
                            Text(
                                "تم حذف الملف المؤقت تلقائياً لتوفير مساحة الهاتف ✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = primary
                            )
                        }
                        job.sha256?.let { hash ->
                            LtrContainer {
                                Text(
                                    "SHA-256: ${hash.take(28)}...",
                                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        job.errorMessage?.let { err ->
                            Text(err, style = MaterialTheme.typography.labelSmall, color = errorColor)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (job.status.isActive || job.status == TransferJobStatus.QUEUED) {
                                IconButton(onClick = { onPauseJob(job.id) }) {
                                    Icon(Icons.Outlined.Pause, contentDescription = "إيقاف مؤقت", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onCancelJob(job.id) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "إلغاء", tint = errorColor, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (job.status == TransferJobStatus.PAUSED || job.status == TransferJobStatus.FAILED || job.status == TransferJobStatus.CANCELLED) {
                                IconButton(onClick = { onResumeOrRetryJob(job.id) }) {
                                    Icon(
                                        imageVector = if (job.status == TransferJobStatus.PAUSED) Icons.Outlined.PlayArrow else Icons.Outlined.Refresh,
                                        contentDescription = if (job.status == TransferJobStatus.PAUSED) "استئناف" else "إعادة المحاولة",
                                        tint = primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (!job.status.isActive) {
                                IconButton(onClick = { onRemoveJob(job.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف المهمة", tint = errorColor, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Smart Transfer Preferences Card (v0.1.1 Smart Accelerator)
        item {
            OledCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("إعدادات محرك النقل الذكي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    QueueSettingSwitch(
                        title = "إبقاء الشبكة نشطة (WakeLock)",
                        subtitle = "يمنع انقطاع الواي فاي أثناء رفع الملفات الضخمة",
                        checked = settings.keepWakeLock,
                        onCheckedChange = { onUpdateSettings(settings.copy(keepWakeLock = it)) }
                    )
                    QueueSettingSwitch(
                        title = "وضع البث المباشر (Ghost Stream)",
                        subtitle = "بث HTTP → FTP مباشرة دون كتابة ملف مؤقت على الهاتف",
                        checked = settings.preferGhostStream,
                        onCheckedChange = { onUpdateSettings(settings.copy(preferGhostStream = it)) }
                    )
                    QueueSettingSwitch(
                        title = "فحص قدرات FTP للاستئناف (REST/APPE)",
                        subtitle = "يعود تلقائياً لبث واحد آمن إذا رفضه خادم GoldHEN",
                        checked = settings.trySegmentedFtp,
                        onCheckedChange = { onUpdateSettings(settings.copy(trySegmentedFtp = it)) }
                    )
                    QueueSettingSwitch(
                        title = "التحقق من بصمة SHA-256",
                        subtitle = "يحسب بصمة سلامة الملف المؤقت قبل رفعه",
                        checked = settings.computeSha256,
                        onCheckedChange = { onUpdateSettings(settings.copy(computeSha256 = it)) }
                    )
                    QueueSettingSwitch(
                        title = "نبضة اهتزاز عند الاكتمال أو الخطأ",
                        subtitle = "تغذية راجعة لمسية هادئة",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { onUpdateSettings(settings.copy(hapticFeedback = it)) }
                    )

                    Text("محدد السرعة (Bandwidth Limiter):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0 to "بلا حد",
                            5 * 1024 to "5 MB/s",
                            10 * 1024 to "10 MB/s",
                            20 * 1024 to "20 MB/s"
                        ).forEach { (kbps, label) ->
                            StatusPill(
                                label = label,
                                active = settings.bandwidthLimitKbPerSec == kbps,
                                onClick = { onUpdateSettings(settings.copy(bandwidthLimitKbPerSec = kbps)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueSettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
