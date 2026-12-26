package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.ps4.NoorHubCapabilityReport
import com.example.ps4.NoorHubCatalog
import com.example.ps4.NoorHubConsoleModel
import com.example.ps4.NoorHubDeviceMeta
import com.example.ps4.NoorHubHtmlGenerator
import com.example.ps4.NoorHubLocalWebServer
import com.example.ps4.NoorHubSessionDuration
import com.example.ps4.NoorHubStackMode
import com.example.ps4.NoorHubWebBookmark
import com.example.ps4.Ps4QueueController
import com.example.ps4.Ps4TransferStore
import com.example.system.SystemControlsHelper
import com.example.ui.components.LtrCodeBlock
import com.example.ui.components.LtrContainer
import com.example.ui.components.OledCard
import com.example.ui.components.StatusPill
import com.example.ui.components.XmbCategoryItem
import com.example.ui.components.XmbHorizontalRibbon
import com.example.ui.components.XmbOledWaveBackground
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.launch

/**
 * NoorHub (/noorhub) — Classic PlayStation XMB-styled unified OLED control hub
 * supporting both GoldHEN and the open-source modular stack (ps4-payload-dev:
 * elfldr 9021/9020, ftpsrv 2121, websrv 8080, NoorOS Companion 9095) across all
 * PS4 models (Fat / Slim / Pro) with safe Temporary Session Mode (/data/noorhub/).
 */
@Composable
fun NoorHubScreen(
    queueController: Ps4QueueController,
    animationsEnabled: Boolean,
    onOpenFullPs4Bridge: () -> Unit,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    val profileStore = queueController.profileStore
    val hubStore = queueController.hubStore
    val hubProbe = queueController.hubProbe
    val hubSessionManager = queueController.hubSessionManager
    val queueJobs by queueController.jobs.collectAsStateWithLifecycle()
    val transferSettings by queueController.settings.collectAsStateWithLifecycle()
    val logs by queueController.logs.collectAsStateWithLifecycle()
    val readiness by queueController.hubReadiness.collectAsStateWithLifecycle()
    val storageSummary by queueController.hubStorageSummary.collectAsStateWithLifecycle()
    val companionMonitor by queueController.companionMonitor.collectAsStateWithLifecycle()
    val sessionHistory by queueController.hubSessionHistory.collectAsStateWithLifecycle()

    var profiles by remember { mutableStateOf(profileStore.loadProfiles()) }
    var selectedProfileId by remember { mutableStateOf(profileStore.getLastSelectedId() ?: profiles.firstOrNull()?.id) }
    val activeProfile = remember(profiles, selectedProfileId) {
        profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()
    }
    var metaMap by remember { mutableStateOf(hubStore.loadDeviceMetaMap()) }
    val activeMeta = remember(activeProfile, metaMap) {
        activeProfile?.let { metaMap[it.id] ?: NoorHubDeviceMeta(profileId = it.id) }
    }

    var selectedTab by remember { mutableStateOf("devices") }
    var compact by remember { mutableStateOf(hubStore.isCompactDensity()) }
    var busy by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<NoorHubCapabilityReport?>(null) }
    var tempSession by remember { mutableStateOf(hubStore.loadTempSession()) }
    var selectedDuration by remember { mutableStateOf(tempSession.duration) }
    var bookmarks by remember { mutableStateOf(hubStore.loadBookmarks()) }

    var qrShareData by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var dualQrUrls by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showImportQr by remember { mutableStateOf(false) }
    var showAddBookmark by remember { mutableStateOf(false) }
    var browserBookmark by remember { mutableStateOf<NoorHubWebBookmark?>(null) }
    var previewHtml by remember { mutableStateOf<String?>(null) }
    var diagDialogPair by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showWebRunner by remember { mutableStateOf(false) }
    val webServerState by NoorHubLocalWebServer.state.collectAsStateWithLifecycle()
    var firmwareDraft by remember(activeMeta?.profileId) { mutableStateOf(activeMeta?.firmwareNote.orEmpty()) }
    var batchScanSummary by remember { mutableStateOf<String?>(null) }

    val lowBattery = remember(busy) { hubProbe.isBatteryLowForBigTransfer() }
    val stagingBytes = storageSummary.localStagingBytes

    DisposableEffect(Unit) {
        onDispose { queueController.stopCompanionMonitor() }
    }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null && activeProfile != null && activeMeta != null) {
            val html = NoorHubHtmlGenerator.buildSettingsStyledHtml(activeProfile, activeMeta, report, selectedDuration)
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(html.toByteArray(Charsets.UTF_8)) }
            }.onSuccess { onNotify("تم تصدير صفحة NoorHub المؤقتة (HTML)") }
                .onFailure { onNotify("تعذّر تصدير الصفحة") }
        }
    }

    val exportBundleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val json = hubStore.exportFullBundleJson(profiles, metaMap, bookmarks)
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }.onSuccess { onNotify("تم تصدير حزمة NoorHub الآمنة (بدون كلمات سر)") }
                .onFailure { onNotify("تعذّر تصدير الحزمة") }
        }
    }

    val exportDiagJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && activeProfile != null && activeMeta != null) {
            val json = hubProbe.formatDiagnosticsJson(activeProfile, activeMeta, report, readiness, storageSummary)
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }.onSuccess { onNotify("تم حفظ تقرير التشخيص JSON لـ GitHub Issues") }
                .onFailure { onNotify("تعذّر حفظ تقرير التشخيص") }
        }
    }

    fun runProbeNow() {
        val p = activeProfile ?: return
        val m = activeMeta ?: return
        scope.launch {
            busy = true
            val r = hubProbe.probeAllCapabilities(p, m) { hubSessionManager.checkRemoteSessionInstalled(it) }
            report = r
            queueController.updateReadinessFromReport(r)
            if (r.ftpOpen) queueController.refreshFtpStorage(p)
            busy = false
            SystemControlsHelper.vibrateTick(context, strong = false)
            onNotify("اكتمل فحص 7 منافذ: ${r.openCount}/${r.ports.size} متاحة")
        }
    }

    // Auto-probe active device once on open
    LaunchedEffect(activeProfile?.id) {
        if (activeProfile != null && activeMeta != null && report?.hostIp != activeProfile.hostIp) {
            runProbeNow()
        }
    }

    val activeQueueCount = queueJobs.count { it.status.isActive || it.status == com.example.ps4.TransferJobStatus.QUEUED }
    val xmbItems = remember(activeQueueCount) {
        listOf(
            XmbCategoryItem("devices", "الأجهزة", Icons.Outlined.SportsEsports),
            XmbCategoryItem("stack", "المكدّس", Icons.Outlined.Hub),
            XmbCategoryItem("session", "الجلسة", Icons.Outlined.PowerSettingsNew),
            XmbCategoryItem("sources", "مصادر PKG", Icons.Outlined.CloudDownload),
            XmbCategoryItem("queue", "الطابور", Icons.Outlined.Speed, badgeCount = activeQueueCount),
            XmbCategoryItem("security", "الأمان", Icons.Outlined.Security),
            XmbCategoryItem("faq", "دليل FAQ", Icons.Outlined.HelpOutline)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("noorhub_screen")
    ) {
        XmbOledWaveBackground(
            accentColor = primary,
            animationsEnabled = animationsEnabled
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Compact Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("noorhub_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "NoorHub • 0.1.4",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                    Text(
                        activeProfile?.let { "${it.name} • ${activeMeta?.model?.arabicLabel ?: "PS4"} • ${it.hostIp}" }
                            ?: "مركز تحكم موحّد لكل أجهزة PS4",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                IconButton(onClick = { showWebRunner = true }, modifier = Modifier.testTag("noorhub_open_web_runner")) {
                    Icon(
                        Icons.Outlined.Public,
                        contentDescription = "تشغيل موقع NoorHub Web",
                        tint = if (webServerState.running && webServerState.lanVisible) primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = { runProbeNow() }, enabled = activeProfile != null && !busy) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "فحص سريع", tint = primary)
                }
                IconButton(onClick = onOpenFullPs4Bridge, modifier = Modifier.testTag("noorhub_open_ps4_full")) {
                    Icon(Icons.Outlined.Folder, contentDescription = "واجهة /ps4 الكاملة")
                }
            }

            // Classic PlayStation XMB Ribbon
            XmbHorizontalRibbon(
                items = xmbItems,
                selectedId = selectedTab,
                onSelect = {
                    selectedTab = it
                    SystemControlsHelper.vibrateTick(context, strong = false)
                }
            )

            // Live LAN web server status strip
            if (webServerState.running && webServerState.lanVisible) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = primary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.4f)),
                    onClick = { showWebRunner = true },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            LtrContainer {
                                Text(
                                    "Web LAN: ${webServerState.lanUrl ?: webServerState.localUrl}",
                                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp, color = primary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(onClick = {
                            NoorHubLocalWebServer.stop()
                            onNotify("تم إيقاف خادم Wi-Fi لموقع NoorHub Web")
                        }) {
                            Text("إيقاف", color = errorColor, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Low battery warning banner
            if (lowBattery) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = errorColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, errorColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = errorColor, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("بطارية الهاتف منخفضة (< 15%) — يُنصح بالشحن قبل رفع حزم PKG الضخمة", style = MaterialTheme.typography.labelSmall, color = errorColor)
                    }
                }
            }

            when (selectedTab) {
                "devices" -> {
                    val pad = if (compact) 11.dp else 15.dp
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            OledCard(highlighted = report?.openCount ?: 0 > 0, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(pad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("ملخص التوافق ودرجة الجاهزية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        StatusPill(
                                            label = "${readiness.score}/100",
                                            active = readiness.score >= 60,
                                            activeColor = if (readiness.score >= 60) primary else errorColor
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { readiness.score / 100f },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = if (readiness.score >= 60) primary else errorColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                    Text(
                                        readiness.gradeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (readiness.score >= 60) primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    report?.let { r ->
                                        LtrContainer {
                                            Text(
                                                "${r.openCount}/${r.ports.size} ONLINE • AVG ${r.averageMs}ms • JITTER ${r.jitterMs}ms • ${r.detectedStack.shortTag}" +
                                                    (r.phoneIp?.let { " • Phone $it" } ?: ""),
                                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (r.subnetMatches == false) {
                                            Text(
                                                "تحذير: نطاق شبكة الهاتف يختلف عن نطاق PS4 — تأكد أن كلاهما على نفس Wi-Fi.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = errorColor
                                            )
                                        }
                                    }
                                    if (!compact) {
                                        readiness.tips.forEach { tip ->
                                            Text("• $tip", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(enabled = activeProfile != null && !busy, onClick = { runProbeNow() }) {
                                            Text("اتصال سريع وفحص")
                                        }
                                        OutlinedButton(
                                            onClick = { showWebRunner = true },
                                            modifier = Modifier.testTag("noorhub_launch_web_button")
                                        ) {
                                            Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تشغيل NoorHub Web")
                                        }
                                        OutlinedButton(enabled = profiles.isNotEmpty() && !busy, onClick = {
                                            scope.launch {
                                                busy = true
                                                var onlineDevs = 0
                                                profiles.forEach { p ->
                                                    val m = metaMap[p.id] ?: NoorHubDeviceMeta(p.id)
                                                    if (hubProbe.probeAllCapabilities(p, m) { false }.openCount > 0) onlineDevs++
                                                }
                                                batchScanSummary = "فُحص ${profiles.size} جهاز: $onlineDevs متصل"
                                                busy = false
                                                onNotify(batchScanSummary ?: "")
                                            }
                                        }) {
                                            Text("فحص كل الأجهزة")
                                        }
                                        OutlinedButton(onClick = {
                                            compact = !compact
                                            hubStore.setCompactDensity(compact)
                                        }) {
                                            Text(if (compact) "كثافة: مدمجة" else "كثافة: واسعة")
                                        }
                                    }
                                    batchScanSummary?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = primary) }
                                }
                            }
                        }

                        if (activeProfile != null && activeMeta != null) {
                            item {
                                OledCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(pad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("موديل الجهاز والوضع المفضّل", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            NoorHubConsoleModel.entries.forEach { model ->
                                                StatusPill(
                                                    label = model.arabicLabel,
                                                    active = activeMeta.model == model,
                                                    onClick = {
                                                        val updated = activeMeta.copy(model = model)
                                                        hubStore.saveDeviceMeta(updated)
                                                        metaMap = metaMap + (activeProfile.id to updated)
                                                    }
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            NoorHubStackMode.entries.forEach { mode ->
                                                StatusPill(
                                                    label = mode.arabicLabel,
                                                    active = activeMeta.preferredStack == mode,
                                                    onClick = {
                                                        val updated = activeMeta.copy(preferredStack = mode)
                                                        hubStore.saveDeviceMeta(updated)
                                                        metaMap = metaMap + (activeProfile.id to updated)
                                                    }
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = firmwareDraft,
                                                onValueChange = { firmwareDraft = it.take(16) },
                                                label = { Text("مرجع إصدار النظام (اختياري)") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = {
                                                val updated = activeMeta.copy(firmwareNote = firmwareDraft.trim())
                                                hubStore.saveDeviceMeta(updated)
                                                metaMap = metaMap + (activeProfile.id to updated)
                                                onNotify("تم حفظ مرجع الجهاز")
                                            }) { Text("حفظ") }
                                        }
                                    }
                                }
                            }
                        }

                        items(profiles, key = { it.id }) { p ->
                            val isSel = p.id == activeProfile?.id
                            val m = metaMap[p.id] ?: NoorHubDeviceMeta(p.id)
                            OledCard(
                                highlighted = isSel,
                                onClick = {
                                    selectedProfileId = p.id
                                    profileStore.setLastSelectedId(p.id)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(pad), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.SportsEsports, contentDescription = null, tint = if (isSel) primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${p.name} (${m.model.arabicLabel})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        LtrContainer {
                                            Text(
                                                "${p.hostIp} • FTP:${p.ftpPort} • RPI:${p.pkgApiPort} • elf:${m.elfldrPort}",
                                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        val share = hubStore.encodeProfileShareUri(p, m)
                                        qrShareData = Triple("مشاركة ${p.name}", "امسح الرمز أو انسخ الكود (بدون كلمات سر)", share)
                                    }) {
                                        Icon(Icons.Outlined.QrCode2, contentDescription = "QR")
                                    }
                                }
                            }
                        }

                        if (profiles.isEmpty()) {
                            item {
                                OledCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("لا توجد أجهزة PS4 محفوظة بعد.", style = MaterialTheme.typography.bodyMedium)
                                        Button(onClick = onOpenFullPs4Bridge) { Text("إضافة جهاز أو مسح الشبكة /24") }
                                    }
                                }
                            }
                        }
                    }
                }

                "stack" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text("مصفوفة الـ 7 منافذ الحية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        items(report?.ports.orEmpty(), key = { it.port }) { ps ->
                            OledCard(highlighted = ps.open, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (ps.open) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (ps.open) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ps.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(ps.hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    LtrContainer {
                                        Text(
                                            ":${ps.port} " + if (ps.open) "${ps.avgMs}ms" else "OFF",
                                            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                            color = if (ps.open) primary else errorColor
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            OledCard(
                                highlighted = companionMonitor.online || companionMonitor.disconnectAlert,
                                modifier = Modifier.fillMaxWidth().testTag("noorhub_companion_monitor_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "مراقب NoorOS Companion (9095)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (companionMonitor.disconnectAlert) errorColor else primary
                                        )
                                        StatusPill(
                                            label = when {
                                                companionMonitor.disconnectAlert -> "انقطع!"
                                                companionMonitor.online -> "حي"
                                                companionMonitor.running -> "يفحص..."
                                                else -> "متوقف"
                                            },
                                            active = companionMonitor.online || companionMonitor.disconnectAlert,
                                            activeColor = if (companionMonitor.disconnectAlert) errorColor else primary
                                        )
                                    }
                                    Text(
                                        companionMonitor.statusMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (companionMonitor.disconnectAlert) errorColor else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val liveJson = companionMonitor.latestJson ?: report?.companionJson
                                    if (!liveJson.isNullOrBlank()) {
                                        LtrCodeBlock(text = liveJson)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (companionMonitor.running) {
                                            OutlinedButton(onClick = { queueController.stopCompanionMonitor() }) {
                                                Text("إيقاف المراقبة")
                                            }
                                        } else {
                                            Button(enabled = activeProfile != null && activeMeta != null, onClick = {
                                                if (activeProfile != null && activeMeta != null) {
                                                    queueController.startCompanionMonitor(activeProfile.hostIp, activeMeta.companionPort)
                                                }
                                            }) {
                                                Text("بدء مراقبة 9095")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text("المكدّس المفتوح المصدر على GitHub (ps4-payload-dev)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        items(NoorHubCatalog.openSourceComponents, key = { it.name }) { comp ->
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(comp.name, style = MaterialTheme.typography.titleSmall, color = primary, fontWeight = FontWeight.Bold)
                                        LtrContainer {
                                            Text(comp.defaultPort, style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    LtrContainer {
                                        Text(comp.repo, style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(comp.replacesRole, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(comp.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                "session" -> {
                    NoorHubSessionTab(
                        profile = activeProfile,
                        meta = activeMeta,
                        report = report,
                        tempSession = tempSession,
                        selectedDuration = selectedDuration,
                        storageSummary = storageSummary,
                        sessionHistory = sessionHistory,
                        busy = busy,
                        bookmarks = bookmarks,
                        compact = compact,
                        onSelectDuration = { selectedDuration = it },
                        onDeploySession = {
                            val p = activeProfile ?: return@NoorHubSessionTab
                            val m = activeMeta ?: return@NoorHubSessionTab
                            scope.launch {
                                busy = true
                                val res = hubSessionManager.deployTempSession(p, m, report, selectedDuration)
                                busy = false
                                res.onSuccess { (sess, history) ->
                                    tempSession = sess
                                    queueController.updateSessionHistory(history)
                                    val updated = m.copy(sessionCount = m.sessionCount + 1)
                                    hubStore.saveDeviceMeta(updated)
                                    metaMap = metaMap + (p.id to updated)
                                    queueController.refreshFtpStorage(p)
                                    onNotify("فُعّلت جلسة NoorHub المؤقتة داخل /data/noorhub/")
                                }.onFailure { err ->
                                    onNotify("تعذّر التفعيل (تأكد من فتح FTP 2121): ${err.message}")
                                }
                            }
                        },
                        onRemoveSession = {
                            val p = activeProfile ?: return@NoorHubSessionTab
                            scope.launch {
                                busy = true
                                val res = hubSessionManager.removeTempSession(p)
                                busy = false
                                val cleared = tempSession.copy(active = false, startedAtMs = 0L)
                                tempSession = cleared
                                res.onSuccess { history ->
                                    queueController.updateSessionHistory(history)
                                    queueController.refreshFtpStorage(p)
                                    onNotify("تم إنهاء الجلسة وحذف /data/noorhub/ بنظافة")
                                }.onFailure {
                                    onNotify("تصفير الحالة محلياً؛ تأكد من فتح FTP لحذف المجلد عن بُعد")
                                }
                            }
                        },
                        onRefreshStorage = {
                            activeProfile?.let { queueController.refreshFtpStorage(it) }
                        },
                        onCleanCache = {
                            val freed = queueController.cleanupStagingCacheAndRefresh()
                            onNotify("تم تنظيف ${FileManagerEngine.formatSize(freed)} من الكاش المؤقت")
                        },
                        onRestoreHistoryEntry = { entry ->
                            selectedDuration = entry.duration
                            activeProfile?.let { p ->
                                val updated = (metaMap[p.id] ?: NoorHubDeviceMeta(p.id)).copy(
                                    model = entry.model,
                                    preferredStack = entry.stack
                                )
                                hubStore.saveDeviceMeta(updated)
                                metaMap = metaMap + (p.id to updated)
                            }
                            onNotify("استُعيدت إعدادات جلسة ${entry.profileName} الآمنة")
                        },
                        onClearHistory = {
                            queueController.clearSessionHistory()
                            onNotify("تم مسح سجل الجلسات المؤقتة")
                        },
                        onPreviewHtml = {
                            val p = activeProfile ?: return@NoorHubSessionTab
                            val m = activeMeta ?: return@NoorHubSessionTab
                            previewHtml = NoorHubHtmlGenerator.buildSettingsStyledHtml(p, m, report, selectedDuration)
                        },
                        onExportHtml = { exportHtmlLauncher.launch("noorhub-ps4-entry.html") },
                        onOpenDualQr = {
                            val p = activeProfile ?: return@NoorHubSessionTab
                            val m = activeMeta ?: return@NoorHubSessionTab
                            dualQrUrls = hubSessionManager.buildDualLaunchUrls(p.hostIp, m.webUiPort)
                        },
                        onShareProfileQr = {
                            val p = activeProfile ?: return@NoorHubSessionTab
                            val m = activeMeta ?: return@NoorHubSessionTab
                            qrShareData = Triple("QR بروفايل ${p.name}", "بدون أي كلمات سر — قابل للاستيراد من هاتف آخر", hubStore.encodeProfileShareUri(p, m))
                        },
                        onOpenImportQr = { showImportQr = true },
                        onAddBookmark = { showAddBookmark = true },
                        onOpenBookmark = { browserBookmark = it },
                        onDeleteBookmark = { id ->
                            bookmarks = bookmarks.filterNot { it.id == id }
                            hubStore.saveBookmarks(bookmarks)
                        },
                        onOpenFullPs4Bridge = onOpenFullPs4Bridge
                    )
                }

                "sources" -> {
                    PkgSourcesHubTab(
                        queueController = queueController,
                        activeProfile = activeProfile,
                        onJumpToQueue = { selectedTab = "queue" },
                        onNotify = onNotify
                    )
                }

                "queue" -> {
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

                "security" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("حمايات الأمان النشطة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = primary)
                                    Text("• قفل ثلاثي يمنع إرسال PKG JSON إلى 9090 و9020 و9021", style = MaterialTheme.typography.bodySmall)
                                    Text("• قفل مسار FTP للجلسة المؤقتة على /data/noorhub/ فقط (حظر /system)", style = MaterialTheme.typography.bodySmall)
                                    Text("• إخفاء تلقائي لكلمات السر في كل السجلات وتقارير QR/JSON", style = MaterialTheme.typography.bodySmall)
                                    Text("• عميل MCP يظل مقيداً بـ HTTPS فقط", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(enabled = activeProfile != null && activeMeta != null, onClick = {
                                    if (activeProfile != null && activeMeta != null) {
                                        val txt = hubProbe.formatFullDiagnostics(activeProfile, activeMeta, report, readiness)
                                        val json = hubProbe.formatDiagnosticsJson(activeProfile, activeMeta, report, readiness, storageSummary)
                                        diagDialogPair = txt to json
                                    }
                                }) {
                                    Icon(Icons.Outlined.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تقرير Issues")
                                }
                                OutlinedButton(onClick = { exportBundleLauncher.launch("noorhub-bundle-v0.1.4.json") }) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تصدير الحزمة JSON")
                                }
                                OutlinedButton(onClick = {
                                    hubStore.resetSafePreferences()
                                    compact = true
                                    tempSession = hubStore.loadTempSession()
                                    onNotify("تمت استعادة الإعدادات الآمنة دون حذف الأجهزة أو المفضلة")
                                }) {
                                    Text("استعادة الآمنة")
                                }
                                if (stagingBytes > 0L) {
                                    OutlinedButton(onClick = {
                                        val freed = queueController.cleanupStagingCacheAndRefresh()
                                        onNotify("تم تنظيف ${FileManagerEngine.formatSize(freed)} من الكاش المؤقت")
                                    }) {
                                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تنظيف ${FileManagerEngine.formatSize(stagingBytes)}")
                                    }
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("سجل الأحداث (${logs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                TextButton(onClick = { queueController.clearLogs() }) { Text("مسح السجل") }
                            }
                        }
                        items(logs.take(30), key = { it.id }) { entry ->
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    LtrContainer {
                                        Text(
                                            "[${entry.category}] ${entry.target}",
                                            style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = if (entry.success) primary else errorColor
                                        )
                                    }
                                    Text(entry.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                "faq" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(NoorHubCatalog.faqItems) { faq ->
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(faq.question, style = MaterialTheme.typography.titleSmall, color = primary, fontWeight = FontWeight.Bold)
                                    Text(faq.answer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    qrShareData?.let { (title, sub, data) ->
        NoorHubQrShareDialog(
            title = title,
            subtitle = sub,
            payloadText = data,
            onNotify = onNotify,
            onDismiss = { qrShareData = null }
        )
    }

    if (showImportQr) {
        NoorHubQrImportDialog(
            onImport = { raw ->
                val parsed = hubStore.decodeProfileShareUri(raw)
                if (parsed == null) {
                    onNotify("الكود غير صالح — تأكد من نسخ noorhub:// أو JSON سليم")
                } else {
                    val (p, m) = parsed
                    val nextProfiles = profiles.filterNot { it.hostIp == p.hostIp } + p
                    profileStore.saveProfiles(nextProfiles)
                    hubStore.saveDeviceMeta(m)
                    profiles = nextProfiles
                    metaMap = metaMap + (p.id to m)
                    selectedProfileId = p.id
                    onNotify("تم استيراد جهاز «${p.name}» بنجاح")
                    showImportQr = false
                }
            },
            onDismiss = { showImportQr = false }
        )
    }

    if (showAddBookmark) {
        NoorHubBookmarkDialog(
            onAdd = { bm ->
                bookmarks = listOf(bm) + bookmarks
                hubStore.saveBookmarks(bookmarks)
                showAddBookmark = false
                onNotify("تمت إضافة الرابط")
            },
            onDismiss = { showAddBookmark = false }
        )
    }

    browserBookmark?.let { bm ->
        PkgSafeBrowserDialog(
            initialUrl = bm.url,
            sourceName = bm.title,
            onEnqueueUrl = { url ->
                if (activeProfile != null) {
                    queueController.enqueueUrls(listOf(url), activeProfile)
                    browserBookmark = null
                    selectedTab = "queue"
                } else {
                    onNotify("أضف جهاز PS4 أولاً")
                }
            },
            onSaveUrlToCatalog = { url ->
                val item = queueController.sourcesClient.itemFromUrl(url, "noorhub_web", bm.title)
                queueController.addManualCatalogItem(item)
            },
            onNotify = onNotify,
            onDismiss = { browserBookmark = null }
        )
    }

    previewHtml?.let { html ->
        NoorHubHtmlPreviewDialog(html = html, onDismiss = { previewHtml = null })
    }

    dualQrUrls?.let { (browserUrl, webSrvUrl) ->
        NoorHubDualQrDialog(
            browserUrl = browserUrl,
            webSrvUrl = webSrvUrl,
            onNotify = onNotify,
            onDismiss = { dualQrUrls = null }
        )
    }

    diagDialogPair?.let { (txt, json) ->
        NoorHubDiagnosticsDialog(
            reportTxt = txt,
            reportJson = json,
            onCopy = { selected ->
                clipboard.setText(AnnotatedString(selected))
                onNotify("تم نسخ التقرير الجاهز لـ GitHub Issues")
            },
            onExportJson = { exportDiagJsonLauncher.launch("noorhub-diagnostics-v0.1.4.json") },
            onDismiss = { diagDialogPair = null }
        )
    }

    if (showWebRunner) {
        NoorHubWebRunnerDialog(
            onNotify = onNotify,
            onDismiss = { showWebRunner = false }
        )
    }
}
