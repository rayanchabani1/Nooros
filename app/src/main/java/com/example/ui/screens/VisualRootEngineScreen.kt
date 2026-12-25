package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.DisplayScaleState
import com.example.system.MagiskExportResult
import com.example.system.MagiskModuleExporter
import com.example.system.MagiskModuleSpec
import com.example.system.OverlayState
import com.example.system.RootBridgeManager
import com.example.system.RootLinkStatus
import com.example.system.RroOverlayItem
import com.example.system.SuCommandResult
import com.example.system.SystemUiTweaksState
import com.example.system.ThemeSyncReport
import com.example.system.VisualRootBackupStore
import com.example.system.VisualRootEngine
import com.example.ui.components.ActionRiskLevel
import com.example.ui.components.OledCard
import com.example.ui.components.PendingSensitiveAction
import com.example.ui.components.PreFlightSafetyStrip
import com.example.ui.components.RootLinkCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SensitiveActionDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NoorThemePack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class VisualRootTab(val arabicTitle: String) {
    OVERLAYS("التراكبات"),
    SCALING("المقاييس"),
    SYSTEM_UI("SystemUI"),
    THEME_MAGISK("الثيم وMagisk"),
    LOG("السجل")
}

private enum class PendingRevertKind {
    DENSITY,
    FONT_SCALE
}

@Composable
fun VisualRootEngineScreen(
    activeThemePack: NoorThemePack,
    onSelectTheme: (NoorThemePack) -> Unit,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error

    val backupStore = remember { VisualRootBackupStore(context) }
    val rootState by RootBridgeManager.state.collectAsState()
    val commandLogs by RootBridgeManager.commandLogs.collectAsState()

    var selectedTab by remember { mutableStateOf(VisualRootTab.OVERLAYS) }
    var busy by remember { mutableStateOf(false) }

    // Overlays state
    var overlays by remember { mutableStateOf<List<RroOverlayItem>>(emptyList()) }
    var overlayFilter by remember { mutableIntStateOf(0) } // 0=all, 1=theme, 2=enabled
    var overlaySearch by remember { mutableStateOf("") }
    var lastOverlayBanner by remember { mutableStateOf<String?>(null) }

    // Display scale & fonts state
    var scaleState by remember { mutableStateOf(DisplayScaleState()) }
    var pendingDensity by remember { mutableFloatStateOf(400f) }
    var pendingFontScale by remember { mutableFloatStateOf(1.0f) }

    // 15-second auto-revert timer
    var activeRevertKind by remember { mutableStateOf<PendingRevertKind?>(null) }
    var revertSecondsLeft by remember { mutableIntStateOf(0) }
    var revertPreviousFont by remember { mutableFloatStateOf(1.0f) }

    // SystemUI state & unified v0.0.6 confirmation dialog
    var sysUiState by remember { mutableStateOf(SystemUiTweaksState()) }
    var pendingAction by remember { mutableStateOf<PendingSensitiveAction?>(null) }

    // Theme Sync & Magisk Module state
    var themeSyncReport by remember { mutableStateOf<ThemeSyncReport?>(null) }
    var customBootAnimUri by remember { mutableStateOf<Uri?>(null) }
    var customSoundUri by remember { mutableStateOf<Uri?>(null) }
    var magiskExportResult by remember { mutableStateOf<MagiskExportResult?>(null) }
    var detectedBootPath by remember { mutableStateOf("/system/media/bootanimation.zip") }
    var backupSnapshot by remember { mutableStateOf(backupStore.load()) }

    val bootAnimPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            customBootAnimUri = uri
            onNotify("تم اختيار ملف bootanimation.zip مخصص")
        }
    }

    val soundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            customSoundUri = uri
            onNotify("تم اختيار ملف صوت نظام مخصص")
        }
    }

    val exportModuleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { destUri ->
        if (destUri != null) {
            scope.launch {
                busy = true
                val res = MagiskModuleExporter.exportToUri(
                    context = context,
                    destUri = destUri,
                    spec = MagiskModuleSpec(
                        themePack = activeThemePack,
                        fontScale = pendingFontScale,
                        targetDensityDpi = pendingDensity.toInt().takeIf { scaleState.overrideDensity != null },
                        customBootAnimUri = customBootAnimUri,
                        customSoundUri = customSoundUri,
                        enableDarkModeOnBoot = true
                    )
                )
                magiskExportResult = res
                detectedBootPath = res.checkedMediaPath
                busy = false
                onNotify(res.message)
            }
        }
    }

    fun refreshOverlays() {
        scope.launch {
            busy = true
            val (list, res) = VisualRootEngine.listOverlays(allowUnverifiedRead = true)
            overlays = list
            lastOverlayBanner = if (res.success) {
                "تم فحص ${list.size} تراكب (exit=0 · ${res.durationMs}ms)"
            } else {
                "exit=${res.exitCode}: ${res.stderr.ifBlank { res.stdout }}"
            }
            busy = false
        }
    }

    fun refreshScaleState() {
        scope.launch {
            val s = VisualRootEngine.readDisplayScaleState(context)
            scaleState = s
            pendingDensity = (s.overrideDensity ?: s.physicalDensity ?: 400).toFloat()
            pendingFontScale = s.fontScale
            backupSnapshot = backupStore.load()
        }
    }

    fun refreshSystemUi() {
        scope.launch {
            sysUiState = VisualRootEngine.readSystemUiTweaks()
        }
    }

    fun executeAutoRevert(kind: PendingRevertKind) {
        scope.launch {
            when (kind) {
                PendingRevertKind.DENSITY -> {
                    val res = VisualRootEngine.resetDensity()
                    onNotify(
                        if (res.success) "انتهت الـ 15 ثانية — تم إرجاع الكثافة تلقائياً (reset)"
                        else "فشل التراجع التلقائي (exit=${res.exitCode})"
                    )
                }
                PendingRevertKind.FONT_SCALE -> {
                    val res = VisualRootEngine.applyFontScale(backupStore, revertPreviousFont, revertPreviousFont)
                    onNotify(
                        if (res.success) "انتهت الـ 15 ثانية — تم إرجاع حجم الخط تلقائياً"
                        else "فشل إرجاع الخط (exit=${res.exitCode})"
                    )
                }
            }
            activeRevertKind = null
            revertSecondsLeft = 0
            refreshScaleState()
        }
    }

    // Real 15-second auto-rollback ticker
    LaunchedEffect(activeRevertKind) {
        val kind = activeRevertKind ?: return@LaunchedEffect
        revertSecondsLeft = 15
        while (revertSecondsLeft > 0 && activeRevertKind == kind) {
            delay(1_000L)
            revertSecondsLeft--
        }
        if (activeRevertKind == kind && revertSecondsLeft == 0) {
            executeAutoRevert(kind)
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == VisualRootTab.SCALING) refreshScaleState()
        if (selectedTab == VisualRootTab.SYSTEM_UI && rootState.isConnected) refreshSystemUi()
        if (selectedTab == VisualRootTab.THEME_MAGISK) {
            detectedBootPath = MagiskModuleExporter.detectBootAnimationPath()
        }
    }

    val filteredOverlays = remember(overlays, overlayFilter, overlaySearch) {
        val q = overlaySearch.trim().lowercase(Locale.US)
        overlays.filter { item ->
            val matchFilter = when (overlayFilter) {
                1 -> item.isThemeOrDarkCandidate
                2 -> item.state == OverlayState.ENABLED
                else -> true
            }
            val matchSearch = q.isEmpty() ||
                item.packageName.lowercase(Locale.US).contains(q) ||
                item.targetPackage.lowercase(Locale.US).contains(q)
            matchFilter && matchSearch
        }
    }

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
                .widthIn(max = 780.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("visual_root_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        Text("محرك الروت البصري", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "NoorOS v0.0.6 · تغيير بصري حقيقي عبر su (uid=0)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = (if (rootState.isConnected) primary else tertiary).copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        (if (rootState.isConnected) primary else tertiary).copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(CircleShape)
                        .clickable {
                            scope.launch {
                                val res = RootBridgeManager.requestRootLink(context)
                                onNotify(res.status.arabicLabel)
                            }
                        }
                ) {
                    Text(
                        text = if (rootState.isConnected) "uid=0" else "ربط su",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (rootState.isConnected) primary else tertiary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Tab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VisualRootTab.entries.forEach { tab ->
                    StatusPill(
                        label = if (tab == VisualRootTab.LOG && commandLogs.isNotEmpty()) {
                            "${tab.arabicTitle} (${commandLogs.size})"
                        } else tab.arabicTitle,
                        active = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.testTag("visual_root_tab_${tab.name.lowercase()}")
                    )
                }
            }

            // Main Content
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PreFlightSafetyStrip()
                }
                if (!rootState.isConnected && selectedTab != VisualRootTab.LOG && selectedTab != VisualRootTab.THEME_MAGISK) {
                    item {
                        RootLinkCard(
                            onNotify = onNotify,
                            showQuickTogglesWhenConnected = false
                        )
                    }
                }

                when (selectedTab) {
                    VisualRootTab.OVERLAYS -> {
                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Layers, contentDescription = null, tint = primary)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text("إدارة تراكبات النظام (RRO)", style = MaterialTheme.typography.titleMedium)
                                                Text("فحص وتفعيل via cmd overlay list", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Button(
                                            onClick = { refreshOverlays() },
                                            enabled = !busy,
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("scan_overlays_button")
                                        ) {
                                            if (busy) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            } else {
                                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("فحص")
                                        }
                                    }

                                    lastOverlayBanner?.let { banner ->
                                        Text(
                                            text = banner,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                            color = if (banner.contains("exit=0")) primary else tertiary
                                        )
                                    }

                                    // Search box
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth().height(42.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (overlaySearch.isEmpty()) {
                                                    Text("ابحث باسم التراكب (dark / navbar / systemui)…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                BasicTextField(
                                                    value = overlaySearch,
                                                    onValueChange = { overlaySearch = it },
                                                    singleLine = true,
                                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                                    cursorBrush = SolidColor(primary),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            if (overlaySearch.isNotEmpty()) {
                                                IconButton(onClick = { overlaySearch = "" }) {
                                                    Icon(Icons.Outlined.Close, contentDescription = "مسح", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusPill("الكل (${overlays.size})", overlayFilter == 0, onClick = { overlayFilter = 0 })
                                        StatusPill("مقترحة للثيم", overlayFilter == 1, onClick = { overlayFilter = 1 })
                                        StatusPill("مفعّلة", overlayFilter == 2, onClick = { overlayFilter = 2 })
                                    }
                                }
                            }
                        }

                        if (filteredOverlays.isEmpty()) {
                            item {
                                OledCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = if (overlays.isEmpty()) {
                                            "اضغط «فحص» لتشغيل cmd overlay list الحقيقي وعرض الحزم الموجودة على هذا الجهاز."
                                        } else {
                                            "لا توجد تراكبات مطابقة للفلتر الحالي."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(filteredOverlays.take(80), key = { it.packageName }) { item ->
                                OledCard(
                                    highlighted = item.state == OverlayState.ENABLED,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(
                                                text = item.packageName,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "الهدف: ${item.targetPackage}" +
                                                    if (item.isThemeOrDarkCandidate) " · متوافق ثيم" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (item.isThemeOrDarkCandidate) primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (item.state == OverlayState.UNAVAILABLE) {
                                            Text("غير متاح", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            Switch(
                                                checked = item.state == OverlayState.ENABLED,
                                                onCheckedChange = { enable ->
                                                    val actionWord = if (enable) "enable" else "disable"
                                                    pendingAction = PendingSensitiveAction(
                                                        title = if (enable) "تفعيل تراكب النظام؟" else "تعطيل تراكب النظام؟",
                                                        impactText = "سيتم تغيير حالة الحزمة «${item.packageName}» التي تستهدف «${item.targetPackage}».",
                                                        commandPreview = "cmd overlay $actionWord ${item.packageName}",
                                                        riskLevel = ActionRiskLevel.MEDIUM,
                                                        confirmButtonLabel = if (enable) "تفعيل التراكب" else "تعطيل التراكب",
                                                        onConfirm = {
                                                            scope.launch {
                                                                val res = VisualRootEngine.setOverlayEnabled(backupStore, item.packageName, enable)
                                                                backupSnapshot = backupStore.load()
                                                                lastOverlayBanner = "exit=${res.exitCode}: ${res.command}"
                                                                if (res.success) {
                                                                    overlays = overlays.map {
                                                                        if (it.packageName == item.packageName) {
                                                                            it.copy(state = if (enable) OverlayState.ENABLED else OverlayState.DISABLED)
                                                                        } else it
                                                                    }
                                                                    onNotify(if (enable) "تم تفعيل التراكب" else "تم تعطيل التراكب")
                                                                } else {
                                                                    onNotify("فشل (exit=${res.exitCode}): راجع تبويب السجل")
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    VisualRootTab.SCALING -> {
                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.DisplaySettings, contentDescription = null, tint = primary)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text("كثافة العرض (wm density)", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "الفيزيائية: ${scaleState.physicalDensity ?: "—"} dpi · الحالية: ${scaleState.overrideDensity ?: scaleState.physicalDensity ?: "—"} dpi",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { refreshScaleState() }) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = "قراءة حالية", tint = primary)
                                        }
                                    }

                                    Text(
                                        text = scaleState.statusNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primary
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("القيمة المختارة", style = MaterialTheme.typography.bodyMedium)
                                        Text("${pendingDensity.toInt()} dpi", fontFamily = JetBrainsMono, color = primary, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = pendingDensity,
                                        onValueChange = { pendingDensity = it },
                                        valueRange = 220f..560f,
                                        colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(280, 320, 360, 400, 440, 480).forEach { dpi ->
                                            StatusPill("$dpi", pendingDensity.toInt() == dpi, onClick = { pendingDensity = dpi.toFloat() })
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val target = pendingDensity.toInt()
                                                pendingAction = PendingSensitiveAction(
                                                    title = "تطبيق كثافة العرض الجديدة؟",
                                                    impactText = "سيتم تغيير كثافة الشاشة إلى $target dpi مع مؤقت أمان يعيدها تلقائياً خلال 15 ثانية إن لم تؤكد.",
                                                    commandPreview = "wm density $target",
                                                    riskLevel = ActionRiskLevel.MEDIUM,
                                                    confirmButtonLabel = "تطبيق مع مؤقت 15ث",
                                                    onConfirm = {
                                                        scope.launch {
                                                            val res = VisualRootEngine.applyDensity(
                                                                backupStore = backupStore,
                                                                currentDensityForBackup = scaleState.overrideDensity ?: scaleState.physicalDensity,
                                                                targetDpi = target
                                                            )
                                                            backupSnapshot = backupStore.load()
                                                            if (res.success) {
                                                                activeRevertKind = PendingRevertKind.DENSITY
                                                                onNotify("تم تطبيق الكثافة — أكّد خلال 15 ثانية وإلا ستعود تلقائياً")
                                                            } else {
                                                                onNotify("فشل (exit=${res.exitCode}): راجع السجل الحقيقي")
                                                            }
                                                        }
                                                    }
                                                )
                                            },
                                            modifier = Modifier.weight(1f).testTag("apply_density_button")
                                        ) {
                                            Text("تطبيق (مع مؤقت 15ث)")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                pendingAction = PendingSensitiveAction(
                                                    title = "إعادة الكثافة الأصلية؟",
                                                    impactText = "سيعود حجم العرض إلى الكثافة الفيزيائية الافتراضية للمصنع.",
                                                    commandPreview = "wm density reset",
                                                    riskLevel = ActionRiskLevel.LOW,
                                                    confirmButtonLabel = "تنفيذ Reset",
                                                    onConfirm = {
                                                        scope.launch {
                                                            val res = VisualRootEngine.resetDensity()
                                                            onNotify(if (res.success) "تمت إعادة الكثافة للأصل (reset)" else "exit=${res.exitCode}")
                                                            refreshScaleState()
                                                        }
                                                    }
                                                )
                                            },
                                            modifier = Modifier.testTag("reset_density_button")
                                        ) {
                                            Text("Reset")
                                        }
                                    }
                                }
                            }
                        }

                        // Font Scale Card
                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("مقياس الخط (font_scale)", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            String.format(Locale.US, "%.2fx", pendingFontScale),
                                            fontFamily = JetBrainsMono,
                                            color = primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Slider(
                                        value = pendingFontScale,
                                        onValueChange = { pendingFontScale = it },
                                        valueRange = 0.75f..1.50f,
                                        colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(0.85f, 0.95f, 1.00f, 1.15f, 1.30f).forEach { s ->
                                            StatusPill(
                                                String.format(Locale.US, "%.2f", s),
                                                kotlin.math.abs(pendingFontScale - s) < 0.02f,
                                                onClick = { pendingFontScale = s }
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            val formattedScale = String.format(Locale.US, "%.2f", pendingFontScale)
                                            pendingAction = PendingSensitiveAction(
                                                title = "تطبيق مقياس الخط للنظام؟",
                                                impactText = "سيتم ضبط حجم الخط العام إلى ${formattedScale}x مع مؤقت استرجاع تلقائي 15 ثانية.",
                                                commandPreview = "settings put system font_scale $formattedScale",
                                                riskLevel = ActionRiskLevel.MEDIUM,
                                                confirmButtonLabel = "تطبيق الخط",
                                                onConfirm = {
                                                    scope.launch {
                                                        revertPreviousFont = scaleState.fontScale
                                                        val res = VisualRootEngine.applyFontScale(backupStore, scaleState.fontScale, pendingFontScale)
                                                        backupSnapshot = backupStore.load()
                                                        if (res.success) {
                                                            activeRevertKind = PendingRevertKind.FONT_SCALE
                                                            onNotify("تم تغيير الخط — أكّد خلال 15 ثانية وإلا سيعود تلقائياً")
                                                        } else {
                                                            onNotify("فشل (exit=${res.exitCode}): راجع السجل")
                                                        }
                                                    }
                                                }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("apply_font_scale_button")
                                    ) {
                                        Text("تطبيق حجم الخط (مع مؤقت 15ث)")
                                    }
                                }
                            }
                        }

                        // Navigation Bar / Gestures Mode
                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("شريط التنقل والإيماءات", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "الوضع المقروء: ${scaleState.navigationMode} · (${scaleState.navBarHeightHint})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(0 to "3 أزرار", 1 to "زريْن", 2 to "إيماءات").forEach { (mode, label) ->
                                            StatusPill(
                                                label = label,
                                                active = scaleState.navigationMode.contains(label.take(4)),
                                                onClick = {
                                                    pendingAction = PendingSensitiveAction(
                                                        title = "تغيير نمط شريط التنقل؟",
                                                        impactText = "سيتم تبديل شريط التنقل في النظام إلى «$label» عبر إعدادات secure.",
                                                        commandPreview = "settings put secure navigation_mode $mode",
                                                        riskLevel = ActionRiskLevel.MEDIUM,
                                                        confirmButtonLabel = "تطبيق النمط",
                                                        onConfirm = {
                                                            scope.launch {
                                                                val res = VisualRootEngine.setNavigationMode(backupStore, mode)
                                                                backupSnapshot = backupStore.load()
                                                                onNotify(
                                                                    if (res.success) "تم تحديث نمط التنقل إلى $label"
                                                                    else "غير مدعوم على هذا الجهاز (exit=${res.exitCode})"
                                                                )
                                                                refreshScaleState()
                                                            }
                                                        }
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    VisualRootTab.SYSTEM_UI -> {
                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Tune, contentDescription = null, tint = primary)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("إخفاء أيقونات شريط الحالة", style = MaterialTheme.typography.titleMedium)
                                        }
                                        IconButton(onClick = { refreshSystemUi() }) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = "تحديث", tint = primary)
                                        }
                                    }
                                    Text(
                                        "اضغط لإخفاء/إظهار الأيقونة عبر icon_blacklist (يدعم معظم أجهزة AOSP).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val chunks = VisualRootEngine.blacklistableIcons.chunked(3)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        chunks.forEach { rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowItems.forEach { (key, label) ->
                                                    val isHidden = key in sysUiState.iconBlacklist
                                                    StatusPill(
                                                        label = if (isHidden) "مخفي: $label" else label,
                                                        active = isHidden,
                                                        onClick = {
                                                            val next = if (isHidden) sysUiState.iconBlacklist - key else sysUiState.iconBlacklist + key
                                                            scope.launch {
                                                                val res = VisualRootEngine.setIconBlacklist(
                                                                    backupStore,
                                                                    sysUiState.iconBlacklist.joinToString(","),
                                                                    next
                                                                )
                                                                backupSnapshot = backupStore.load()
                                                                if (res.success) sysUiState = sysUiState.copy(iconBlacklist = next)
                                                                onNotify(if (res.success) "تم تحديث شريط الحالة" else "exit=${res.exitCode}: راجع السجل")
                                                            }
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("الإشعارات وشاشة القفل", style = MaterialTheme.typography.titleMedium)

                                    ToggleSettingLine("الإشعارات المنبثقة (Heads-Up)", sysUiState.headsUpEnabled) { enabled ->
                                        scope.launch {
                                            val res = VisualRootEngine.setHeadsUp(backupStore, if (sysUiState.headsUpEnabled) "1" else "0", enabled)
                                            if (res.success) sysUiState = sysUiState.copy(headsUpEnabled = enabled)
                                            onNotify(if (res.success) "تم التحديث" else "exit=${res.exitCode}")
                                        }
                                    }
                                    ToggleSettingLine("إشعارات شاشة القفل", sysUiState.lockScreenShowNotifs) { enabled ->
                                        scope.launch {
                                            val res = VisualRootEngine.setLockScreenNotifs(backupStore, if (sysUiState.lockScreenShowNotifs) "1" else "0", enabled)
                                            if (res.success) sysUiState = sysUiState.copy(lockScreenShowNotifs = enabled)
                                            onNotify(if (res.success) "تم التحديث" else "exit=${res.exitCode}")
                                        }
                                    }
                                    ToggleSettingLine("عرض المحتوى الحساس بالقفل", sysUiState.lockScreenPrivateNotifs) { enabled ->
                                        scope.launch {
                                            val res = VisualRootEngine.setLockScreenPrivateNotifs(backupStore, if (sysUiState.lockScreenPrivateNotifs) "1" else "0", enabled)
                                            if (res.success) sysUiState = sysUiState.copy(lockScreenPrivateNotifs = enabled)
                                            onNotify(if (res.success) "تم التحديث" else "exit=${res.exitCode}")
                                        }
                                    }
                                    ToggleSettingLine("ومضة/نبض ضوء الإشعارات", sysUiState.notifLightPulse) { enabled ->
                                        scope.launch {
                                            val res = VisualRootEngine.setNotifLightPulse(backupStore, if (sysUiState.notifLightPulse) "1" else "0", enabled)
                                            if (res.success) sysUiState = sysUiState.copy(notifLightPulse = enabled)
                                            onNotify(if (res.success) "تم التحديث" else "exit=${res.exitCode}")
                                        }
                                    }

                                    Text("سرعة رسوميات النظام (Animation Scale)", style = MaterialTheme.typography.bodyMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(0.0f to "0.0x فوري", 0.5f to "0.5x سلس", 1.0f to "1.0x قياسي").forEach { (sc, label) ->
                                            StatusPill(
                                                label = label,
                                                active = sysUiState.animatorScale.startsWith(String.format(Locale.US, "%.1f", sc)),
                                                onClick = {
                                                    scope.launch {
                                                        val res = VisualRootEngine.setAnimationScale(backupStore, sysUiState.animatorScale, sc)
                                                        if (res.success) sysUiState = sysUiState.copy(animatorScale = String.format(Locale.US, "%.1f", sc))
                                                        onNotify(if (res.success) "تم ضبط السرعة" else "exit=${res.exitCode}")
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            pendingAction = PendingSensitiveAction(
                                                title = "إعادة تشغيل SystemUI؟",
                                                impactText = "قد تومض الشاشة أو تُغلق الإشعارات لثانية واحدة لتطبيق تغييرات شريط الحالة والألوان.",
                                                commandPreview = "pkill -f com.android.systemui || killall com.android.systemui",
                                                riskLevel = ActionRiskLevel.HIGH,
                                                confirmButtonLabel = "إعادة التشغيل",
                                                onConfirm = {
                                                    scope.launch {
                                                        val res = VisualRootEngine.restartSystemUiSafe()
                                                        onNotify(if (res.success) "تمت إعادة تشغيل SystemUI" else "exit=${res.exitCode}: راجع السجل")
                                                    }
                                                }
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("restart_systemui_button")
                                    ) {
                                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("إعادة تشغيل آمن لـ SystemUI")
                                    }
                                }
                            }
                        }
                    }

                    VisualRootTab.THEME_MAGISK -> {
                        // 5. Theme Sync Card
                        item {
                            OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Palette, contentDescription = null, tint = primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text("مزامنة هوية NoorOS مع النظام (Theme Sync)", style = MaterialTheme.typography.titleMedium)
                                            Text("فرض ألوان الثيم المختار بأمان مع التحقق الحقيقي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        NoorThemePack.entries.forEach { pack ->
                                            StatusPill(
                                                label = pack.arabicName,
                                                active = activeThemePack == pack,
                                                onClick = { onSelectTheme(pack) }
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            pendingAction = PendingSensitiveAction(
                                                title = "مزامنة هوية «${activeThemePack.arabicName}»؟",
                                                impactText = "سيحاول المحرك تطبيق ألوان الثيم المختار ومفاتيح النظام والتراكبات المتوافقة بأمان، مع إظهار أي عنصر غير مدعوم بصدق.",
                                                commandPreview = "settings put secure theme_customization_overlay_packages {…} && cmd overlay enable …",
                                                riskLevel = ActionRiskLevel.MEDIUM,
                                                confirmButtonLabel = "تطبيق الهوية",
                                                onConfirm = {
                                                    scope.launch {
                                                        busy = true
                                                        val report = VisualRootEngine.syncThemeToSystem(backupStore, activeThemePack, overlays)
                                                        themeSyncReport = report
                                                        backupSnapshot = backupStore.load()
                                                        busy = false
                                                        onNotify(report.summaryMessage)
                                                    }
                                                }
                                            )
                                        },
                                        enabled = !busy,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sync_theme_system_button")
                                    ) {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("تطبيق هوية «${activeThemePack.arabicName}» على النظام")
                                    }

                                    themeSyncReport?.let { rep ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(1.dp, (if (rep.overlayJsonApplied || rep.matchedOverlaysSucceeded > 0) primary else tertiary).copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = rep.summaryMessage,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (rep.overlayJsonApplied || rep.matchedOverlaysSucceeded > 0) primary else tertiary,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Magisk Module Generator & Exporter
                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Archive, contentDescription = null, tint = primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text("مولّد وحدة Magisk البصرية (Boot & Sound)", style = MaterialTheme.typography.titleMedium)
                                            Text("تصدير ملف ZIP جاهز للفلاش بدون استبدال نواة Magisk", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text("المحتويات المُضمّنة:", style = MaterialTheme.typography.labelLarge)
                                            Text("• module.prop (nooros_visual_theme v0.0.6)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("• المسار المفحوص للإقلاع: $detectedBootPath", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono), color = primary)
                                            Text("• post-fs-data.sh & service.sh & customize.sh", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("• قالب bootanimation.zip أو ملفك المخصص", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { bootAnimPicker.launch(arrayOf("application/zip")) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (customBootAnimUri != null) "تم اختيار الإقلاع" else "bootanimation", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { soundPicker.launch(arrayOf("audio/*")) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (customSoundUri != null) "تم اختيار صوت" else "صوت نظام", maxLines = 1)
                                        }
                                    }

                                    Button(
                                        onClick = { exportModuleLauncher.launch("nooros-visual-v0.0.6.zip") },
                                        enabled = !busy,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_magisk_module_button")
                                    ) {
                                        Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("تصدير وحدة Magisk (.zip)")
                                    }

                                    magiskExportResult?.let { res ->
                                        Text(
                                            text = res.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (res.success) primary else errorColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VisualRootTab.LOG -> {
                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Terminal, contentDescription = null, tint = primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text("سجل تنفيذ أوامر su الحقيقي", style = MaterialTheme.typography.titleMedium)
                                            Text("${commandLogs.size} عملية مسجلة (exit code + مخرجات)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(RootBridgeManager.formatLogsForExport()))
                                                onNotify("تم نسخ السجل التشخيصي الكامل")
                                            },
                                            modifier = Modifier.testTag("copy_root_logs_button")
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ السجل", tint = primary)
                                        }
                                        IconButton(onClick = {
                                            RootBridgeManager.clearLogs()
                                            onNotify("تم مسح السجل")
                                        }) {
                                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "مسح السجل")
                                        }
                                    }
                                }
                            }
                        }

                        if (commandLogs.isEmpty()) {
                            item {
                                OledCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            "لا توجد أوامر منفّذة بعد.",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            "اضغط أي إجراء (مثل «فحص» في التراكبات أو «تطبيق» في المقاييس) لتظهر هنا المخرجات الحقيقية لـ wm density أو cmd overlay أو رسالة الخطأ الفعلية من النظام.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(commandLogs, key = { it.id }) { entry ->
                                CommandLogCard(entry)
                            }
                        }
                    }
                }
            }

            // Persistent Panic Rollback Footer
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, errorColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حماية واسترجاع فوري (Panic Rollback)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (backupSnapshot.hasSnapshot) {
                                "نسخة محفوظة · ${backupSnapshot.enabledOverlaysByApp.size} تراكب مسجل"
                            } else {
                                "يعيد wm density reset والخط والإعدادات الأصلية"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            pendingAction = PendingSensitiveAction(
                                title = "تفعيل التراجع الطارئ (Panic Rollback)؟",
                                impactText = "سيتم تنفيذ wm density reset وإعادة حجم الخط الافتراضي وتعطيل التراكبات التي فعّلها NoorOS واستعادة النسخة الاحتياطية.",
                                commandPreview = "wm density reset && settings put system font_scale 1.0 && cmd overlay disable …",
                                riskLevel = ActionRiskLevel.HIGH,
                                confirmButtonLabel = "استرجاع فوري",
                                onConfirm = {
                                    scope.launch {
                                        val restored = VisualRootEngine.performPanicRollback(backupStore)
                                        backupSnapshot = backupStore.load()
                                        refreshScaleState()
                                        onNotify("تم تنفيذ التراجع الطارئ ($restored أمر ناجح) — راجع السجل")
                                        selectedTab = VisualRootTab.LOG
                                    }
                                }
                            )
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = errorColor.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("panic_rollback_button")
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تراجع طارئ")
                    }
                }
            }
        }
    }

    // 15-Second Auto-Revert Safety Dialog
    val revertKind = activeRevertKind
    if (revertKind != null) {
        AlertDialog(
            onDismissRequest = { /* Force explicit keep or auto-revert */ },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = tertiary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تأكيد التغيير البصري")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = when (revertKind) {
                            PendingRevertKind.DENSITY -> "هل تبدو كثافة العرض (wm density) مريحة وواضحة؟ سيعود النظام تلقائياً إلى reset عند انتهاء المؤقت."
                            PendingRevertKind.FONT_SCALE -> "هل حجم الخط مريح؟ سيعود تلقائياً إلى الحجم السابق عند انتهاء المؤقت."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "$revertSecondsLeft ثانية",
                        fontFamily = JetBrainsMono,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                    LinearProgressIndicator(
                        progress = { (revertSecondsLeft / 15f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        activeRevertKind = null
                        revertSecondsLeft = 0
                        onNotify("تم تثبيت التغيير بنجاح")
                        refreshScaleState()
                    },
                    modifier = Modifier.testTag("confirm_keep_change_button")
                ) {
                    Text("تثبيت التغيير")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { executeAutoRevert(revertKind) },
                    modifier = Modifier.testTag("revert_now_button")
                ) {
                    Text("تراجع الآن")
                }
            }
        )
    }

    pendingAction?.let { action ->
        SensitiveActionDialog(
            action = action,
            onDismiss = { pendingAction = null }
        )
    }
}

@Composable
private fun ToggleSettingLine(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CommandLogCard(entry: SuCommandResult) {
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val statusColor = if (entry.success) primary else errorColor
    val timeText = remember(entry.timestampMs) {
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(entry.timestampMs))
    }

    OledCard(
        highlighted = entry.success,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (entry.success) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "exit=${entry.exitCode} · ${entry.durationMs}ms",
                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = statusColor
                    )
                }
                Text(
                    text = timeText,
                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$ su -c \"${entry.command}\"",
                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = entry.combinedSummary,
                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}
