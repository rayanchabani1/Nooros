package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.files.FileManagerEngine
import com.example.ps4.Ps4DeviceProfile
import com.example.ps4.Ps4DiscoveredDevice
import com.example.ps4.Ps4FtpDiagnostics
import com.example.ps4.Ps4FtpEntry
import com.example.ps4.Ps4LogEntry
import com.example.ps4.Ps4PkgHeadInfo
import com.example.ps4.Ps4PkgHistoryItem
import com.example.ps4.Ps4ProbeResult
import com.example.ps4.Ps4QueueController
import com.example.ps4.Ps4TransferStore
import com.example.ps4.SmartRouteDecision
import com.example.ps4.TransferRoute
import com.example.system.SystemControlsHelper
import com.example.ui.PendingPs4Transfer
import com.example.ui.components.LtrCodeBlock
import com.example.ui.components.LtrContainer
import com.example.ui.components.OledCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Ps4Tab(val label: String) {
    DEVICES("الأجهزة"),
    SOURCES("مصادر PKG"),
    QUEUE("الطابور الذكي"),
    PKG("PKG وPayload"),
    FTP("ملفات FTP"),
    LOGS("السجل")
}

private data class SelectedPayloadSource(
    val label: String,
    val sizeBytes: Long,
    val localFile: File? = null,
    val uri: Uri? = null
)

@Composable
fun Ps4BridgeScreen(
    queueController: Ps4QueueController,
    pendingTransfer: PendingPs4Transfer?,
    onClearPendingTransfer: () -> Unit,
    onOpenNoorHub: () -> Unit = {},
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    val store = queueController.profileStore
    val client = queueController.bridgeClient
    val engine = queueController.engine

    val queueJobs by queueController.jobs.collectAsStateWithLifecycle()
    val transferSettings by queueController.settings.collectAsStateWithLifecycle()
    val logs by queueController.logs.collectAsStateWithLifecycle()
    val ftpRefreshTick by queueController.ftpRefreshTick.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(Ps4Tab.DEVICES) }
    var profiles by remember { mutableStateOf(store.loadProfiles()) }
    var selectedProfileId by remember { mutableStateOf(store.getLastSelectedId() ?: profiles.firstOrNull()?.id) }
    val activeProfile = remember(profiles, selectedProfileId) {
        profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()
    }

    var probeResult by remember { mutableStateOf<Ps4ProbeResult?>(null) }
    var routeDecision by remember { mutableStateOf<SmartRouteDecision?>(null) }
    var probing by remember { mutableStateOf(false) }

    var lanPrefix by remember { mutableStateOf(client.detectLocalIpv4Prefix() ?: "192.168.1") }
    var scanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableIntStateOf(0) }
    var discoveredDevices by remember { mutableStateOf<List<Ps4DiscoveredDevice>>(emptyList()) }

    var showProfileDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<Ps4DeviceProfile?>(null) }
    var prefillIp by remember { mutableStateOf<String?>(null) }
    var deleteProfileTarget by remember { mutableStateOf<Ps4DeviceProfile?>(null) }

    // FTP state
    var ftpPath by remember { mutableStateOf("/data/pkg") }
    var ftpEntries by remember { mutableStateOf<List<Ps4FtpEntry>>(emptyList()) }
    var ftpLoading by remember { mutableStateOf(false) }
    var ftpDiagnostics by remember { mutableStateOf<Ps4FtpDiagnostics?>(null) }
    var ftpError by remember { mutableStateOf<String?>(null) }
    var transferringBytes by remember { mutableLongStateOf(-1L) }
    var ftpNewFolderOpen by remember { mutableStateOf(false) }
    var ftpRenameTarget by remember { mutableStateOf<Ps4FtpEntry?>(null) }
    var ftpDeleteTarget by remember { mutableStateOf<Ps4FtpEntry?>(null) }

    // PKG & BinLoader state
    var pkgUrlsText by remember { mutableStateOf("") }
    var pkgChecking by remember { mutableStateOf(false) }
    var pkgHeadResults by remember { mutableStateOf<List<Triple<Ps4PkgHeadInfo, Boolean, String>>>(emptyList()) }
    var showSendPkgConfirm by remember { mutableStateOf(false) }

    var selectedPayload by remember { mutableStateOf<SelectedPayloadSource?>(null) }
    var payloadSending by remember { mutableStateOf(false) }
    var showSendPayloadConfirm by remember { mutableStateOf(false) }

    var history by remember { mutableStateOf(store.loadHistory()) }

    fun selectProfile(p: Ps4DeviceProfile) {
        selectedProfileId = p.id
        store.setLastSelectedId(p.id)
        probeResult = null
        routeDecision = null
        ftpDiagnostics = null
        ftpError = null
        ftpEntries = emptyList()
    }

    fun saveProfilesList(next: List<Ps4DeviceProfile>, selectId: String? = null) {
        profiles = next
        store.saveProfiles(next)
        if (selectId != null) {
            selectedProfileId = selectId
            store.setLastSelectedId(selectId)
        } else if (next.none { it.id == selectedProfileId }) {
            selectedProfileId = next.firstOrNull()?.id
            store.setLastSelectedId(selectedProfileId)
        }
    }

    fun refreshFtp(path: String = ftpPath) {
        val prof = activeProfile ?: return
        ftpPath = com.example.ps4.Ps4BridgeClient.normalizeFtpPath(path)
        ftpLoading = true
        ftpError = null
        scope.launch {
            val res = client.ftpList(prof, ftpPath)
            queueController.appendLog(res.log)
            ftpLoading = false
            if (res.data != null) ftpEntries = res.data
            else ftpError = res.error ?: "تعذّر تصفح FTP"
        }
    }

    fun runSmartProbe(prof: Ps4DeviceProfile) {
        probing = true
        scope.launch {
            val decision = engine.decideBestRoute(prof, expectedSizeBytes = 0L, settings = transferSettings)
            routeDecision = decision
            probeResult = decision.probe
            probing = false
            queueController.appendLog(
                Ps4LogEntry(
                    category = "SMART PROBE",
                    target = prof.hostIp,
                    success = decision.route != TransferRoute.UNAVAILABLE,
                    latencyMs = listOf(decision.probe.ftp.latencyMs, decision.probe.pkgApi.latencyMs).filter { it > 0 }.minOrNull() ?: 0L,
                    summary = "${decision.route.shortBadge}: ${decision.reason}"
                )
            )
            if (transferSettings.hapticFeedback && decision.probe.anyOnline) {
                SystemControlsHelper.vibrateTick(context, strong = false)
            }
        }
    }

    // Auto-refresh FTP folder whenever queued FTP transfer completes
    LaunchedEffect(ftpRefreshTick) {
        if (ftpRefreshTick > 0L && activeProfile != null && activeTab == Ps4Tab.FTP) {
            refreshFtp(ftpPath)
        }
    }

    // Handle incoming file from File Manager
    LaunchedEffect(pendingTransfer) {
        if (pendingTransfer != null) {
            if (pendingTransfer.asPayload) {
                val f = File(pendingTransfer.localFilePath)
                selectedPayload = SelectedPayloadSource(pendingTransfer.fileName, f.length().coerceAtLeast(0L), localFile = f)
                activeTab = Ps4Tab.PKG
            } else {
                activeTab = Ps4Tab.FTP
            }
        }
    }

    val exportProfilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = Ps4TransferStore.exportProfilesJson(profiles, includePasswords = false)
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            onNotify("تم تصدير ${profiles.size} جهاز (دون كلمات مرور)")
        }.onFailure {
            onNotify("فشل التصدير: ${it.message}")
        }
    }

    val importProfilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val imported = Ps4TransferStore.importProfilesJson(txt)
            if (imported.isEmpty()) {
                onNotify("الملف لا يحتوي أجهزة PS4 صالحة")
            } else {
                saveProfilesList(profiles + imported, imported.first().id)
                onNotify("تم استيراد ${imported.size} جهاز بنجاح")
            }
        }.onFailure {
            onNotify("فشل الاستيراد: ${it.message}")
        }
    }

    val uploadFtpLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val prof = activeProfile ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        val fileName = resolveDisplayName(context, uri) ?: "upload_${System.currentTimeMillis()}"
        transferringBytes = 0L
        scope.launch {
            val res = client.ftpUploadFromUri(prof, ftpPath, fileName, context.contentResolver, uri) { transferringBytes = it }
            transferringBytes = -1L
            queueController.appendLog(res.log)
            if (res.error == null) {
                onNotify("تم رفع «$fileName» إلى $ftpPath")
                refreshFtp(ftpPath)
            } else {
                onNotify(res.error)
            }
        }
    }

    val pickPayloadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val meta = resolveDisplayNameAndSize(context, uri)
        selectedPayload = SelectedPayloadSource(meta.first ?: "payload.bin", meta.second, uri = uri)
    }

    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize()
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ps4_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("جسر PS4 الذكي • 0.1.4", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = activeProfile?.let { "${it.name} • ${it.hostIp}" }
                            ?: "أضف جهاز PS4 أو امسح الشبكة المحلية",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (probeResult?.anyOnline == true) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                routeDecision?.let { d ->
                    StatusPill(
                        label = d.route.shortBadge,
                        active = d.route != TransferRoute.UNAVAILABLE,
                        activeColor = if (d.route != TransferRoute.UNAVAILABLE) primary else errorColor
                    )
                }
                IconButton(
                    onClick = onOpenNoorHub,
                    modifier = Modifier.testTag("ps4_open_noorhub_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Hub,
                        contentDescription = "فتح NoorHub",
                        tint = primary
                    )
                }
            }

            // Tabs
            val activeCount = queueJobs.count { it.status.isActive || it.status == com.example.ps4.TransferJobStatus.QUEUED }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Ps4Tab.entries.forEach { tab ->
                    val label = if (tab == Ps4Tab.QUEUE && activeCount > 0) "${tab.label} ($activeCount)" else tab.label
                    StatusPill(
                        label = label,
                        active = activeTab == tab,
                        onClick = { activeTab = tab },
                        modifier = Modifier.testTag("ps4_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when (activeTab) {
                Ps4Tab.DEVICES -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            if (activeProfile == null) {
                                OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.SportsEsports, contentDescription = null, tint = primary)
                                            Spacer(Modifier.width(8.dp))
                                            Text("لا يوجد جهاز PS4 محفوظ بعد", style = MaterialTheme.typography.titleMedium)
                                        }
                                        Text(
                                            "أضف IP الخاص بـ PS4 ليعمل محرك النقل الذكي بين RPI (12800) وFTP (2121) مع إبقاء المنفذ 9090 محمياً لملفات البايلود فقط.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { editingProfile = null; prefillIp = null; showProfileDialog = true },
                                            modifier = Modifier.fillMaxWidth().testTag("ps4_add_first_profile_btn")
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("إضافة جهاز PS4")
                                        }
                                    }
                                }
                            } else {
                                OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(activeProfile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                LtrContainer {
                                                    Text(
                                                        "${activeProfile.hostIp} • FTP:${activeProfile.ftpPort} • PKG:${activeProfile.pkgApiPort} • BIN:${activeProfile.binLoaderPort}",
                                                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Row {
                                                IconButton(onClick = { editingProfile = activeProfile; prefillIp = null; showProfileDialog = true }) {
                                                    Icon(Icons.Outlined.Edit, contentDescription = "تعديل", tint = primary, modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(onClick = { deleteProfileTarget = activeProfile }) {
                                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = errorColor, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { runSmartProbe(activeProfile) },
                                            enabled = !probing,
                                            modifier = Modifier.fillMaxWidth().testTag("ps4_probe_button")
                                        ) {
                                            if (probing) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                                Spacer(Modifier.width(8.dp))
                                                Text("جارٍ فحص المنافذ...")
                                            } else {
                                                Icon(Icons.Outlined.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("فحص ذكي واختيار أسرع مسار")
                                            }
                                        }

                                        probeResult?.let { pr ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                StatusPill(
                                                    label = "FTP ${pr.ftp.port}: ${if (pr.ftp.online) "ONLINE ${pr.ftp.latencyMs}ms" else "OFF"}",
                                                    active = pr.ftp.online,
                                                    activeColor = if (pr.ftp.online) primary else errorColor
                                                )
                                                StatusPill(
                                                    label = "PKG ${pr.pkgApi.port}: ${if (pr.pkgApi.online) "ONLINE ${pr.pkgApi.latencyMs}ms" else "OFF"}",
                                                    active = pr.pkgApi.online,
                                                    activeColor = if (pr.pkgApi.online) primary else errorColor
                                                )
                                                StatusPill(
                                                    label = "BIN ${pr.binLoader.port}: ${if (pr.binLoader.online) "ONLINE ${pr.binLoader.latencyMs}ms" else "OFF"}",
                                                    active = pr.binLoader.online,
                                                    activeColor = if (pr.binLoader.online) primary else errorColor
                                                )
                                            }
                                        }

                                        routeDecision?.let { dec ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainer,
                                                border = BorderStroke(1.dp, (if (dec.route == TransferRoute.UNAVAILABLE) errorColor else primary).copy(alpha = 0.4f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        "المسار المختار: ${dec.route.arabicLabel}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (dec.route == TransferRoute.UNAVAILABLE) errorColor else primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(dec.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            dec.rpiClosedHint?.let { hint ->
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                                    border = BorderStroke(1.dp, errorColor.copy(alpha = 0.4f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = errorColor, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // LAN Auto-Scanner + Auto IP Change Re-Scan
                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Radar, contentDescription = null, tint = primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text("ماسح الشبكة المحلية لاكتشاف PS4", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = lanPrefix,
                                            onValueChange = { lanPrefix = it },
                                            label = { Text("بادئة /24") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            enabled = !scanning,
                                            onClick = {
                                                scanning = true
                                                scanProgress = 0
                                                discoveredDevices = emptyList()
                                                scope.launch {
                                                    val ports = listOf(2121, 9090, 12800, activeProfile?.pkgApiPort ?: 12800).distinct()
                                                    val found = client.scanLanForPs4(lanPrefix, ports) { done, _ -> scanProgress = done }
                                                    discoveredDevices = found
                                                    scanning = false
                                                    if (found.isNotEmpty() && transferSettings.hapticFeedback) {
                                                        SystemControlsHelper.vibrateTick(context, strong = false)
                                                    }
                                                    queueController.appendLog(
                                                        Ps4LogEntry("SCAN", "$lanPrefix.1-254", found.isNotEmpty(), 0L, "اكتُشف ${found.size} جهاز بمنافذ GoldHEN")
                                                    )
                                                    onNotify(if (found.isEmpty()) "لم يُكتشف جهاز بمنافذ مفتوحة" else "اكتُشف ${found.size} جهاز")
                                                }
                                            },
                                            modifier = Modifier.testTag("ps4_lan_scan_button")
                                        ) {
                                            Text(if (scanning) "مسح..." else "مسح الآن")
                                        }
                                    }
                                    if (scanning) {
                                        LinearProgressIndicator(progress = { (scanProgress / 254f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                        Text("جارٍ فحص $scanProgress / 254 عنواناً...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    discoveredDevices.forEach { dev ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    LtrContainer {
                                                        Text(dev.ip, style = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                                                    }
                                                    Text("منافذ: ${dev.openPorts.joinToString(", ")} • ${dev.bestLatencyMs}ms", style = MaterialTheme.typography.labelSmall, color = primary)
                                                }
                                                TextButton(onClick = { editingProfile = null; prefillIp = dev.ip; showProfileDialog = true }) { Text("إضافة") }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Saved Profiles + JSON Export/Import
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("البروفايلات (${profiles.size})", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(onClick = { exportProfilesLauncher.launch("nooros-ps4-profiles.json") }, enabled = profiles.isNotEmpty()) {
                                        Icon(Icons.Outlined.Upload, contentDescription = "تصدير الأجهزة JSON", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { importProfilesLauncher.launch(arrayOf("application/json", "*/*")) }) {
                                        Icon(Icons.Outlined.Download, contentDescription = "استيراد الأجهزة JSON", modifier = Modifier.size(18.dp))
                                    }
                                    OutlinedButton(onClick = { editingProfile = null; prefillIp = null; showProfileDialog = true }) {
                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("جديد")
                                    }
                                }
                            }
                        }
                        items(profiles, key = { it.id }) { prof ->
                            val isSel = prof.id == activeProfile?.id
                            OledCard(highlighted = isSel, onClick = { selectProfile(prof) }, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isSel) Icons.Outlined.CheckCircle else Icons.Outlined.SportsEsports,
                                        contentDescription = null,
                                        tint = if (isSel) primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prof.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        LtrContainer {
                                            Text(
                                                "${prof.hostIp} • FTP:${prof.ftpPort} • PKG:${prof.pkgApiPort}",
                                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Ps4Tab.SOURCES -> {
                    PkgSourcesHubTab(
                        queueController = queueController,
                        activeProfile = activeProfile,
                        onJumpToQueue = { activeTab = Ps4Tab.QUEUE },
                        onNotify = onNotify
                    )
                }

                Ps4Tab.QUEUE -> {
                    Ps4SmartQueueTab(
                        jobs = queueJobs,
                        settings = transferSettings,
                        onUpdateSettings = queueController::updateSettings,
                        onPauseJob = queueController::pauseJob,
                        onResumeOrRetryJob = queueController::resumeOrRetryJob,
                        onCancelJob = queueController::cancelJob,
                        onRemoveJob = queueController::removeJob,
                        onClearFinished = queueController::clearFinished,
                        onNotify = onNotify
                    )
                }

                Ps4Tab.PKG -> {
                    val analysis = remember(pkgUrlsText) { engine.extractUrlsFromText(pkgUrlsText) }
                    val urls = analysis.validUrls
                    val localWarnings = urls.mapNotNull { client.checkUrlForPs4Warning(it) }
                    val payloadPreview = if (activeProfile != null && urls.isNotEmpty()) {
                        client.buildInstallPayloadJson(urls, activeProfile.payloadMode)
                    } else ""
                    val pkgOn9090 = activeProfile != null && (activeProfile.pkgApiPort == 9090 || activeProfile.pkgApiPort == activeProfile.binLoaderPort)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("محرك تثبيت ونقل PKG الذكي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (activeProfile != null) {
                                        LtrContainer {
                                            Text(
                                                "RPI: http://${activeProfile.hostIp}:${activeProfile.pkgApiPort}${activeProfile.pkgApiPath}  |  FTP Fallback: :${activeProfile.ftpPort}/data/pkg",
                                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                                color = primary
                                            )
                                        }
                                        if (pkgOn9090) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = errorColor.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, errorColor.copy(alpha = 0.45f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    "قفل أمان المنفذ 9090: تم منع إرسال PKG JSON إلى BinLoader لتفادي Warning: Invalid payload format. سيُحوَّل النقل تلقائياً لمسار FTP 2121.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = errorColor,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Text("أضف جهاز PS4 من تبويب «الأجهزة» أولاً.", style = MaterialTheme.typography.bodySmall, color = errorColor)
                                    }

                                    LtrContainer {
                                        OutlinedTextField(
                                            value = pkgUrlsText,
                                            onValueChange = { pkgUrlsText = it; pkgHeadResults = emptyList() },
                                            label = { Text("روابط .pkg (رابط واحد أو عدة روابط في سطر واحد)") },
                                            placeholder = { Text("http://192.168.1.50:8000/game.pkg") },
                                            minLines = 2,
                                            maxLines = 5,
                                            modifier = Modifier.fillMaxWidth().testTag("ps4_pkg_urls_input")
                                        )
                                    }

                                    if (pkgUrlsText.isNotBlank()) {
                                        Text(
                                            "تم استخراج ${urls.size} رابط صالح" +
                                                (if (analysis.duplicatesRemoved > 0) " • أُزيل ${analysis.duplicatesRemoved} مكرر" else "") +
                                                (if (analysis.invalidEntries.isNotEmpty()) " • ${analysis.invalidEntries.size} غير صالح" else ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (analysis.invalidEntries.isEmpty()) primary else errorColor
                                        )
                                    }

                                    localWarnings.firstOrNull()?.let { warn ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = errorColor.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, errorColor.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = errorColor, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(warn, style = MaterialTheme.typography.labelSmall, color = errorColor)
                                            }
                                        }
                                    }

                                    if (payloadPreview.isNotBlank()) {
                                        LtrCodeBlock(text = payloadPreview)
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            enabled = urls.isNotEmpty() && !pkgChecking,
                                            onClick = {
                                                pkgChecking = true
                                                scope.launch {
                                                    val res = urls.map { engine.inspectPkgUrl(it) }
                                                    pkgHeadResults = res
                                                    pkgChecking = false
                                                }
                                            },
                                            modifier = Modifier.weight(1f).testTag("ps4_pkg_head_btn")
                                        ) {
                                            Text(if (pkgChecking) "فحص..." else "فحص الروابط (HEAD)")
                                        }
                                        Button(
                                            enabled = activeProfile != null && urls.isNotEmpty(),
                                            onClick = { showSendPkgConfirm = true },
                                            modifier = Modifier.weight(1f).testTag("ps4_pkg_send_btn")
                                        ) {
                                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("إرسال ذكي")
                                        }
                                    }

                                    pkgHeadResults.forEach { (info, ranges, inferredName) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = if (info.reachable) "متاح ✓ (HTTP ${info.httpCode}) • $inferredName" else "غير متاح (${info.httpCode ?: "خطأ"})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (info.reachable) primary else errorColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    "الحجم: ${info.contentLengthBytes?.let { FileManagerEngine.formatSize(it) } ?: "غير معروف"} • Range: ${if (ranges) "مدعوم ✓" else "لا"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                info.warning?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = errorColor) }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // BinLoader Payload ONLY (Port 9090)
                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Memory, contentDescription = null, tint = primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text("BinLoader: ملفات .bin / .elf فقط", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    LtrContainer {
                                        Text(
                                            activeProfile?.let { "RAW TCP -> ${it.hostIp}:${it.binLoaderPort}" } ?: "أضف جهاز PS4 أولاً",
                                            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    selectedPayload?.let { p ->
                                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(p.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                                    Text(FileManagerEngine.formatSize(p.sizeBytes), style = MaterialTheme.typography.labelSmall, color = primary)
                                                }
                                                TextButton(onClick = { selectedPayload = null; onClearPendingTransfer() }) { Text("إزالة") }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { pickPayloadLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                                            Text("اختيار ملف .bin")
                                        }
                                        Button(
                                            enabled = activeProfile != null && selectedPayload != null && !payloadSending,
                                            onClick = { showSendPayloadConfirm = true },
                                            modifier = Modifier.weight(1f).testTag("ps4_bin_send_btn")
                                        ) {
                                            Text(if (payloadSending) "إرسال..." else "إرسال Payload")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Ps4Tab.FTP -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeProfile == null) {
                            item {
                                OledCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("أضف جهاز PS4 أولاً لاستخدام متصفح FTP.", style = MaterialTheme.typography.bodyMedium)
                                        Button(onClick = { activeTab = Ps4Tab.DEVICES }) { Text("إعداد الأجهزة") }
                                    }
                                }
                            }
                        } else {
                            if (pendingTransfer != null && !pendingTransfer.asPayload) {
                                item {
                                    OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("ملف جاهز من مدير الملفات", style = MaterialTheme.typography.titleSmall, color = primary)
                                            LtrContainer {
                                                Text("${pendingTransfer.fileName} -> $ftpPath", style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp))
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = {
                                                    val f = File(pendingTransfer.localFilePath)
                                                    onClearPendingTransfer()
                                                    queueController.enqueueLocalFile(f, activeProfile, ftpPath)
                                                    activeTab = Ps4Tab.QUEUE
                                                }) {
                                                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("إضافة للطابور الذكي")
                                                }
                                                TextButton(onClick = onClearPendingTransfer) { Text("إلغاء") }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                LtrContainer {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("/data/pkg", "/data", "/user/app", "/user/home", "/").forEach { dir ->
                                            StatusPill(label = dir, active = ftpPath == dir, onClick = { refreshFtp(dir) })
                                        }
                                    }
                                }
                            }

                            item {
                                OledCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = {
                                                val parent = ftpPath.substringBeforeLast('/', "").ifEmpty { "/" }
                                                refreshFtp(parent)
                                            }) {
                                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "لأعلى")
                                            }
                                            LtrContainer {
                                                Text(
                                                    text = ftpPath,
                                                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { refreshFtp(ftpPath) }, modifier = Modifier.testTag("ps4_ftp_refresh_button")) {
                                                Icon(Icons.Outlined.Refresh, contentDescription = "تحديث")
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(onClick = { ftpNewFolderOpen = true }) {
                                                Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("مجلد")
                                            }
                                            Button(onClick = { uploadFtpLauncher.launch(arrayOf("*/*")) }) {
                                                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("رفع ملف")
                                            }
                                            OutlinedButton(onClick = {
                                                scope.launch {
                                                    val res = client.ftpDiagnostics(activeProfile)
                                                    queueController.appendLog(res.log)
                                                    if (res.data != null) ftpDiagnostics = res.data
                                                    else onNotify(res.error ?: "فشل الفحص")
                                                }
                                            }) {
                                                Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("تشخيص FTP")
                                            }
                                        }
                                        ftpDiagnostics?.let { d ->
                                            Text("RTT: ${d.rttMs}ms • النظام: ${d.systemType} • مساحة الهاتف: ${FileManagerEngine.formatSize(d.phoneFreeBytes)}", style = MaterialTheme.typography.labelSmall, color = primary)
                                        }
                                        if (transferringBytes >= 0L) {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                            Text("جارٍ النقل: ${FileManagerEngine.formatSize(transferringBytes)}...", style = MaterialTheme.typography.labelSmall, color = primary)
                                        }
                                        ftpError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = errorColor) }
                                    }
                                }
                            }

                            if (ftpLoading) {
                                item {
                                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                                }
                            } else if (ftpEntries.isEmpty() && ftpError == null) {
                                item {
                                    OledCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("اضغط «تحديث» لعرض ملفات $ftpPath عبر FTP (${activeProfile.ftpPort}).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                                    }
                                }
                            } else {
                                items(ftpEntries, key = { it.fullPath }) { entry ->
                                    OledCard(onClick = { if (entry.isDirectory) refreshFtp(entry.fullPath) }, modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (entry.isDirectory) Icons.Outlined.Folder else Icons.AutoMirrored.Outlined.InsertDriveFile,
                                                contentDescription = entry.name,
                                                tint = if (entry.isDirectory) primary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                LtrContainer {
                                                    Text(entry.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Text(if (entry.isDirectory) "مجلد" else FileManagerEngine.formatSize(entry.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (!entry.isDirectory) {
                                                IconButton(onClick = {
                                                    transferringBytes = 0L
                                                    scope.launch {
                                                        val res = client.ftpDownloadToWorkspace(context, activeProfile, entry.fullPath, entry.name) { transferringBytes = it }
                                                        transferringBytes = -1L
                                                        queueController.appendLog(res.log)
                                                        onNotify(res.error ?: "تم تنزيل «${entry.name}» إلى مدير الملفات")
                                                    }
                                                }) {
                                                    Icon(Icons.Outlined.CloudDownload, contentDescription = "تنزيل لمدير الملفات", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            IconButton(onClick = { ftpRenameTarget = entry }) {
                                                Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "إعادة تسمية", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { ftpDeleteTarget = entry }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = errorColor, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Ps4Tab.LOGS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.History, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تاريخ الروابط (${history.size})", style = MaterialTheme.typography.titleSmall)
                                }
                                if (history.isNotEmpty()) {
                                    TextButton(onClick = { history = emptyList(); store.saveHistory(emptyList()) }) { Text("مسح", color = errorColor) }
                                }
                            }
                        }
                        if (history.isEmpty()) {
                            item {
                                OledCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("لا توجد روابط PKG مرسلة بعد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(14.dp))
                                }
                            }
                        } else {
                            items(history, key = { it.id }) { item ->
                                OledCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${item.deviceName} • ${if (item.success) "مُضاف" else "فشل"}", style = MaterialTheme.typography.labelMedium, color = if (item.success) primary else errorColor, fontWeight = FontWeight.Bold)
                                            Text(formatTime(item.timestampMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        LtrCodeBlock(text = item.urls.joinToString("\n"))
                                        Text(item.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        TextButton(onClick = { pkgUrlsText = item.urls.joinToString("\n"); activeTab = Ps4Tab.PKG }) { Text("إعادة الاستخدام") }
                                    }
                                }
                            }
                        }

                        item {
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("سجل التشخيص والأخطاء (${logs.size})", style = MaterialTheme.typography.titleSmall)
                                if (logs.isNotEmpty()) {
                                    Row {
                                        IconButton(onClick = {
                                            val dump = logs.joinToString("\n") {
                                                "[${formatTime(it.timestampMs)}] [${it.category}] ${if (it.success) "OK" else "FAIL"} ${it.target} (${it.latencyMs}ms): ${it.summary}"
                                            }
                                            clipboard.setText(AnnotatedString(dump))
                                            onNotify("تم نسخ تقرير الأخطاء والسجل")
                                        }) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ السجل", modifier = Modifier.size(18.dp))
                                        }
                                        TextButton(onClick = queueController::clearLogs) { Text("مسح") }
                                    }
                                }
                            }
                        }
                        items(logs, key = { it.id }) { log ->
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = if (log.success) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (log.success) primary else errorColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        LtrContainer {
                                            Text("[${log.category}] ${log.target} • ${log.latencyMs}ms", style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                        }
                                        Text(log.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showProfileDialog) {
        Ps4ProfileEditorDialog(
            initial = editingProfile,
            prefillIp = prefillIp,
            onDismiss = { showProfileDialog = false },
            onSave = { saved ->
                showProfileDialog = false
                val exists = profiles.any { it.id == saved.id }
                val next = if (exists) profiles.map { if (it.id == saved.id) saved else it } else profiles + saved
                saveProfilesList(next, saved.id)
                onNotify("تم حفظ جهاز «${saved.name}»")
            }
        )
    }

    deleteProfileTarget?.let { target ->
        Ps4ConfirmDialog(
            title = "حذف الجهاز",
            body = "هل تريد حذف البروفايل «${target.name}» (${target.hostIp})؟",
            confirmLabel = "حذف",
            isDestructive = true,
            onConfirm = {
                deleteProfileTarget = null
                saveProfilesList(profiles.filterNot { it.id == target.id })
                onNotify("تم حذف الجهاز")
            },
            onDismiss = { deleteProfileTarget = null }
        )
    }

    if (ftpNewFolderOpen && activeProfile != null) {
        Ps4TextInputDialog(
            title = "إنشاء مجلد على PS4",
            label = "اسم المجلد الجديد",
            initialValue = "",
            confirmLabel = "إنشاء",
            onConfirm = { name ->
                ftpNewFolderOpen = false
                val cleanName = name.replace("/", "")
                val full = if (ftpPath == "/") "/$cleanName" else "$ftpPath/$cleanName"
                scope.launch {
                    val res = client.ftpCreateDirectory(activeProfile, full)
                    queueController.appendLog(res.log)
                    onNotify(res.error ?: "تم إنشاء المجلد")
                    if (res.error == null) refreshFtp(ftpPath)
                }
            },
            onDismiss = { ftpNewFolderOpen = false }
        )
    }

    ftpRenameTarget?.let { entry ->
        if (activeProfile != null) {
            Ps4TextInputDialog(
                title = "إعادة التسمية على PS4",
                label = "الاسم الجديد",
                initialValue = entry.name,
                confirmLabel = "تحديث",
                onConfirm = { newName ->
                    ftpRenameTarget = null
                    val parent = entry.fullPath.substringBeforeLast('/', "").ifEmpty { "/" }
                    val target = if (parent == "/") "/$newName" else "$parent/$newName"
                    scope.launch {
                        val res = client.ftpRename(activeProfile, entry.fullPath, target)
                        queueController.appendLog(res.log)
                        onNotify(res.error ?: "تمت إعادة التسمية")
                        if (res.error == null) refreshFtp(ftpPath)
                    }
                },
                onDismiss = { ftpRenameTarget = null }
            )
        }
    }

    ftpDeleteTarget?.let { entry ->
        if (activeProfile != null) {
            Ps4ConfirmDialog(
                title = "حذف عنصر من PS4",
                body = "سيتم حذف «${entry.fullPath}» نهائياً عبر FTP.",
                confirmLabel = "حذف",
                isDestructive = true,
                onConfirm = {
                    ftpDeleteTarget = null
                    scope.launch {
                        val res = client.ftpDelete(activeProfile, entry.fullPath, entry.isDirectory)
                        queueController.appendLog(res.log)
                        onNotify(res.error ?: "تم الحذف")
                        if (res.error == null) refreshFtp(ftpPath)
                    }
                },
                onDismiss = { ftpDeleteTarget = null }
            )
        }
    }

    if (showSendPkgConfirm && activeProfile != null) {
        val urls = engine.extractUrlsFromText(pkgUrlsText).validUrls
        val json = client.buildInstallPayloadJson(urls, activeProfile.payloadMode)
        val warn = urls.mapNotNull { client.checkUrlForPs4Warning(it) }.firstOrNull()
        Ps4ConfirmDialog(
            title = "إضافة ${urls.size} رابط إلى محرك النقل الذكي",
            body = "سيفحص NoorOS المنافذ (${activeProfile.pkgApiPort} و${activeProfile.ftpPort}) تلقائياً ويختار أسرع مسار حقيقي متاح مع حماية المنفذ 9090.",
            codePreview = json,
            warning = warn,
            confirmLabel = "بدء النقل الذكي",
            onConfirm = {
                showSendPkgConfirm = false
                queueController.enqueueUrls(urls, activeProfile, targetDir = "/data/pkg")
                val hist = Ps4PkgHistoryItem(
                    deviceName = activeProfile.name,
                    endpoint = "SMART -> ${activeProfile.hostIp}",
                    urls = urls,
                    success = true,
                    summary = "أُضيفت إلى طابور النقل الذكي (RPI/FTP)"
                )
                val updated = (listOf(hist) + history).take(30)
                history = updated
                store.saveHistory(updated)
                activeTab = Ps4Tab.QUEUE
            },
            onDismiss = { showSendPkgConfirm = false }
        )
    }

    if (showSendPayloadConfirm && activeProfile != null && selectedPayload != null) {
        val payload = selectedPayload!!
        Ps4ConfirmDialog(
            title = "إرسال Payload عبر BinLoader",
            body = "سيتم إرسال «${payload.label}» (${FileManagerEngine.formatSize(payload.sizeBytes)}) حصراً إلى ${activeProfile.hostIp}:${activeProfile.binLoaderPort}.",
            confirmLabel = "إرسال Payload",
            onConfirm = {
                showSendPayloadConfirm = false
                payloadSending = true
                onClearPendingTransfer()
                scope.launch {
                    val res = client.sendBinPayload(
                        profile = activeProfile,
                        payloadStreamProvider = {
                            when {
                                payload.localFile != null -> runCatching { FileInputStream(payload.localFile) }.getOrNull()
                                payload.uri != null -> runCatching { context.contentResolver.openInputStream(payload.uri) }.getOrNull()
                                else -> null
                            }
                        },
                        label = payload.label,
                        expectedBytes = payload.sizeBytes
                    )
                    payloadSending = false
                    queueController.appendLog(res.log)
                    if (transferSettings.hapticFeedback) {
                        SystemControlsHelper.vibrateTick(context, strong = res.error != null)
                    }
                    onNotify(res.error ?: "تم إرسال Payload بنجاح")
                }
            },
            onDismiss = { showSendPayloadConfirm = false }
        )
    }
}

private fun formatTime(epochMs: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(epochMs))

private fun resolveDisplayName(context: Context, uri: Uri): String? =
    resolveDisplayNameAndSize(context, uri).first

private fun resolveDisplayNameAndSize(context: Context, uri: Uri): Pair<String?, Long> {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val n = c.getString(0)
                val s = if (c.isNull(1)) 0L else c.getLong(1)
                n to s
            } else null to 0L
        } ?: (null to 0L)
    } catch (_: Exception) {
        null to 0L
    }
}
