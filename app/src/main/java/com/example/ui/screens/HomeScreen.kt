package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PrayerLogEntity
import com.example.data.local.QuickNoteEntity
import com.example.data.prefs.AppSortMode
import com.example.data.prefs.IconRenderMode
import com.example.data.prefs.IconShapeStyle
import com.example.data.prefs.PerformanceProfile
import com.example.launcher.InstalledApp
import com.example.launcher.InstalledAppsRepository
import com.example.prayer.PrayerCities
import com.example.prayer.PrayerEntry
import com.example.prayer.PrayerName
import com.example.prayer.PrayerTimeCalculator
import com.example.prayer.TimePhase
import com.example.radio.RadioPlaybackStatus
import com.example.system.MediaStatusMonitor
import com.example.system.NetworkKind
import com.example.system.RootBridgeManager
import com.example.system.SystemControlsHelper
import com.example.system.SystemTelemetryProvider
import com.example.tools.FeatureCatalog
import com.example.tools.SecurityUtils
import com.example.tools.SlashCommandId
import com.example.tools.SmartSearchEngine
import com.example.ui.NoorRoute
import com.example.ui.NoorUiState
import com.example.ui.SmartFolderUi
import com.example.ui.components.DarkModeRecommendationCard
import com.example.ui.components.FloatingGlassDock
import com.example.ui.components.LightweightAppBadge
import com.example.ui.components.NoorGeometricEmblem
import com.example.ui.components.OledCard
import com.example.ui.components.SmartFolderPreviewCard
import com.example.ps4.TransferJob
import com.example.ps4.TransferJobStatus
import com.example.ui.components.ActiveTransferMiniStrip
import com.example.ui.components.StatusPill
import com.example.ui.components.phaseAccentBrush
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: NoorUiState,
    todayPrayerLog: PrayerLogEntity,
    last7DaysLogs: List<Pair<String, Int>>,
    streakDays: Int,
    lifetimeTasbih: Int,
    quickNotes: List<QuickNoteEntity>,
    focusTimerSecondsLeft: Int,
    focusTimerRunning: Boolean,
    onStartFocusTimer: (Int) -> Unit,
    onStopFocusTimer: () -> Unit,
    onSaveNote: (String, Int) -> Unit,
    onDeleteNote: (Int) -> Unit,
    appsRepo: InstalledAppsRepository,
    onSearchChange: (String) -> Unit,
    onSortChange: (AppSortMode) -> Unit,
    onRefresh: () -> Unit,
    onNavigate: (NoorRoute) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenFolder: (SmartFolderUi) -> Unit,
    onCreateFolderClick: () -> Unit,
    onOpenDialer: () -> Unit,
    onOpenMessages: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleRadio: () -> Unit,
    onPreviewAzan: () -> Unit,
    onTogglePrayer: (PrayerName) -> Unit,
    onTasbihTap: () -> Unit,
    onAddKhatmahPages: (Int) -> Unit,
    onResetKhatmahCycle: () -> Unit,
    onSelectKhatmahGoalDays: (Int) -> Unit,
    onToggleSunnahBit: (Int) -> Unit,
    todayDateKey: String,
    onSelectPerformanceProfile: (PerformanceProfile) -> Unit,
    onCyclePerformanceProfile: () -> Unit,
    onPushRecentSearch: (String) -> Unit,
    ps4Jobs: List<TransferJob> = emptyList(),
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val phase = state.nextPrayer?.currentPhase ?: TimePhase.MORNING

    var showFoldersDrawer by remember { mutableStateOf(false) }
    var showQiblaSheet by remember { mutableStateOf(false) }

    // Back press on secondary pager pages returns smoothly to Page 0 (All Apps)
    BackHandler(enabled = pagerState.currentPage != 0) {
        scope.launch { pagerState.animateScrollToPage(0) }
    }

    val city = remember(state.settings.cityId) { PrayerCities.byId(state.settings.cityId) }
    val qiblaLat = state.settings.customLatitude ?: city.latitude
    val qiblaLng = state.settings.customLongitude ?: city.longitude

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
            // ── 3 SWIPEABLE SMART PAGES ──
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("home_horizontal_pager")
            ) { page ->
                when (page) {
                    0 -> AllAppsHomePage(
                        state = state,
                        todayPrayerLog = todayPrayerLog,
                        appsRepo = appsRepo,
                        onSearchChange = onSearchChange,
                        onSortChange = onSortChange,
                        onRefresh = onRefresh,
                        onNavigate = onNavigate,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onOpenFolder = onOpenFolder,
                        onCreateFolderClick = onCreateFolderClick,
                        onToggleFocus = onToggleFocus,
                        onToggleRadio = onToggleRadio,
                        onPreviewAzan = onPreviewAzan,
                        onOpenQibla = { showQiblaSheet = true },
                        onCyclePerformanceProfile = onCyclePerformanceProfile,
                        onPushRecentSearch = onPushRecentSearch,
                        onOpenWorshipPage = { scope.launch { pagerState.animateScrollToPage(1) } },
                        onNotify = onNotify
                    )
                    1 -> WorshipPage(
                        state = state,
                        todayLog = todayPrayerLog,
                        last7DaysLogs = last7DaysLogs,
                        streakDays = streakDays,
                        lifetimeTasbih = lifetimeTasbih,
                        focusTimerSecondsLeft = focusTimerSecondsLeft,
                        focusTimerRunning = focusTimerRunning,
                        onStartFocusTimer = onStartFocusTimer,
                        onStopFocusTimer = onStopFocusTimer,
                        onTogglePrayer = onTogglePrayer,
                        onTasbihTap = onTasbihTap,
                        onAddKhatmahPages = onAddKhatmahPages,
                        onResetKhatmahCycle = onResetKhatmahCycle,
                        onSelectKhatmahGoalDays = onSelectKhatmahGoalDays,
                        onToggleSunnahBit = onToggleSunnahBit,
                        todayDateKey = todayDateKey,
                        onEnterIdle = { onNavigate(NoorRoute.IDLE_DHIKR) },
                        onToggleRadio = onToggleRadio,
                        onOpenQibla = { showQiblaSheet = true },
                        onNotify = onNotify
                    )
                    else -> ControlHubPage(
                        state = state,
                        quickNotes = quickNotes,
                        onSaveNote = onSaveNote,
                        onDeleteNote = onDeleteNote,
                        onSelectPerformanceProfile = onSelectPerformanceProfile,
                        onNavigate = onNavigate,
                        onPreviewAzan = onPreviewAzan,
                        onNotify = onNotify
                    )
                }
            }

            // Active PS4 Transfer Mini-Strip (visible across Home pages when active/queued)
            val activePs4Jobs = remember(ps4Jobs) {
                ps4Jobs.filter { it.status.isActive || it.status == TransferJobStatus.QUEUED }
            }
            if (activePs4Jobs.isNotEmpty()) {
                val lead = activePs4Jobs.first()
                ActiveTransferMiniStrip(
                    fileName = lead.fileName,
                    phaseLabel = "${lead.status.arabicLabel} • ${lead.chosenRoute.shortBadge}",
                    progressFraction = lead.progressFraction,
                    speedBytesPerSec = lead.speedBytesPerSec,
                    etaSeconds = lead.etaSeconds,
                    activeCount = activePs4Jobs.size,
                    onClick = { onNavigate(NoorRoute.PS4_BRIDGE) },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            // ── FLOATING ANIMATED GLASS DOCK ──
            FloatingGlassDock(
                currentPage = pagerState.currentPage,
                onSelectPage = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                phase = phase,
                dockApps = state.dockApps,
                iconMode = state.settings.iconRenderMode,
                appsRepo = appsRepo,
                onLaunchApp = onLaunchApp,
                onLongPressApp = onLongPressApp,
                onOpenDialer = onOpenDialer,
                onOpenMessages = onOpenMessages,
                onEnterIdle = { onNavigate(NoorRoute.IDLE_DHIKR) },
                onSwipeUpDrawer = { showFoldersDrawer = true }
            )
        }
    }

    if (showFoldersDrawer) {
        QuickFoldersDrawerSheet(
            folders = state.smartFolders,
            hiddenCount = state.hiddenApps.size,
            lockedCount = state.lockedApps.size,
            iconMode = state.settings.iconRenderMode,
            appsRepo = appsRepo,
            onOpenFolder = onOpenFolder,
            onCreateFolder = onCreateFolderClick,
            onOpenVault = { onNavigate(NoorRoute.HIDDEN_VAULT) },
            onDismiss = { showFoldersDrawer = false }
        )
    }

    if (showQiblaSheet) {
        QiblaCompassSheet(
            latitude = qiblaLat,
            longitude = qiblaLng,
            locationName = state.locationName,
            onDismiss = { showQiblaSheet = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AllAppsHomePage(
    state: NoorUiState,
    todayPrayerLog: PrayerLogEntity,
    appsRepo: InstalledAppsRepository,
    onSearchChange: (String) -> Unit,
    onSortChange: (AppSortMode) -> Unit,
    onRefresh: () -> Unit,
    onNavigate: (NoorRoute) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenFolder: (SmartFolderUi) -> Unit,
    onCreateFolderClick: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleRadio: () -> Unit,
    onPreviewAzan: () -> Unit,
    onOpenQibla: () -> Unit,
    onCyclePerformanceProfile: () -> Unit,
    onPushRecentSearch: (String) -> Unit,
    onOpenWorshipPage: () -> Unit,
    onNotify: (String) -> Unit
) {
    var expandSchedule by remember { mutableStateOf(false) }
    var externalAudioPlaying by remember { mutableStateOf(false) }

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val phase = state.nextPrayer?.currentPhase ?: TimePhase.MORNING
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val next = state.nextPrayer
    val tel = state.telemetry
    val refreshRateHz = remember(view.display) {
        view.display?.refreshRate?.toInt()?.takeIf { it > 0 } ?: 60
    }

    // Real external audio detection (shows media bar ONLY when real audio is active)
    LaunchedEffect(Unit) {
        while (true) {
            externalAudioPlaying = MediaStatusMonitor.isExternalAudioActive(context)
            delay(4_000L)
        }
    }

    // Ambient breathing halo animation
    val haloTransition = rememberInfiniteTransition(label = "phase_halo")
    val haloAlpha by haloTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    val slashMatches = remember(state.searchQuery) {
        SmartSearchEngine.matchCommands(state.searchQuery)
    }
    val conversionResult = remember(state.searchQuery) {
        if (state.searchQuery.startsWith("/")) null else SmartSearchEngine.tryConvert(state.searchQuery)
    }
    val contextualApps = remember(state.allApps) {
        val withUsage = state.allApps.filter { it.systemUsageTodayMs > 0L || it.systemUsageWeekMs > 0L }
            .sortedByDescending { it.systemUsageTodayMs + (it.systemUsageWeekMs / 7L) }
        (withUsage + state.allApps).distinctBy { it.packageName }.take(4)
    }
    val totalUsageTodayMs = remember(state.allApps) {
        state.allApps.sumOf { it.systemUsageTodayMs }
    }

    fun focusSearchAndKeyboard() {
        runCatching { searchFocusRequester.requestFocus() }
        keyboard?.show()
    }

    fun executeSlashCommand(id: SlashCommandId) {
        val raw = state.searchQuery.trim()
        if (raw.isNotEmpty()) onPushRecentSearch(raw)
        onSearchChange("")
        keyboard?.hide()
        when (id) {
            SlashCommandId.FILES -> onNavigate(NoorRoute.FILE_MANAGER)
            SlashCommandId.MCP -> onNavigate(NoorRoute.MCP_CLIENT)
            SlashCommandId.PS4 -> onNavigate(NoorRoute.PS4_BRIDGE)
            SlashCommandId.NOORHUB -> onNavigate(NoorRoute.NOORHUB)
            SlashCommandId.EXTENSIONS_HUB -> onNavigate(NoorRoute.EXTENSIONS_HUB)
            SlashCommandId.PERF_PROFILE -> onCyclePerformanceProfile()
            SlashCommandId.KHATMAH -> onOpenWorshipPage()
            SlashCommandId.PASSWORD_GEN -> {
                val pwd = SecurityUtils.generatePassword(16)
                clipboard.setText(AnnotatedString(pwd))
                onNotify("تم توليد كلمة مرور قوية ونسخها للحافظة")
            }
            SlashCommandId.WIFI -> SystemControlsHelper.openWifiSettings(context)
            SlashCommandId.BLUETOOTH -> SystemControlsHelper.openBluetoothSettings(context)
            SlashCommandId.DARK_MODE -> {
                scope.launch {
                    val ok = RootBridgeManager.setSystemDarkMode(true)
                    if (ok) {
                        onNotify("تم تفعيل الوضع الداكن للنظام")
                    } else {
                        SystemControlsHelper.openDisplaySettings(context)
                        onNotify("تم فتح إعدادات الشاشة لتفعيل الوضع الداكن")
                    }
                }
            }
            SlashCommandId.TORCH -> {
                val nextTorch = SystemControlsHelper.toggleTorch(context)
                onNotify(
                    when (nextTorch) {
                        true -> "تم تشغيل الكشّاف"
                        false -> "تم إيقاف الكشّاف"
                        null -> "فلاش الكاميرا غير متاح على هذا الجهاز"
                    }
                )
            }
            SlashCommandId.ROOT_ENGINE -> onNavigate(NoorRoute.VISUAL_ROOT_ENGINE)
            SlashCommandId.QIBLA -> onOpenQibla()
            SlashCommandId.SETTINGS -> onNavigate(NoorRoute.SETTINGS)
            SlashCommandId.SYSTEM_HUB -> onNavigate(NoorRoute.SYSTEM_SETTINGS_HUB)
            SlashCommandId.IDLE -> onNavigate(NoorRoute.IDLE_DHIKR)
            SlashCommandId.RAM_MONITOR -> onNavigate(NoorRoute.SYSTEM_MONITOR)
            SlashCommandId.AZAN_PREVIEW -> onPreviewAzan()
            SlashCommandId.PRIVACY_LOCK -> onNavigate(NoorRoute.HIDDEN_VAULT)
        }
    }

    val showAmbientHalo = state.settings.isFeatureEnabled(FeatureCatalog.AMBIENT_HALO) &&
        state.settings.performanceProfile.animationsEnabled
    val showSecondsEffective = state.settings.showSeconds &&
        !state.settings.performanceProfile.forceHideSeconds

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle Ambient Prayer-Phase Halo Gradient at top
        if (showAmbientHalo) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                primary.copy(alpha = haloAlpha),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(state.settings.gridColumns.coerceIn(4, 5)),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_all_apps_grid"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Smoked Glass Header (Double-tap -> Idle Dhikr, Long-press -> Extensions Hub, Swipe-down -> Search & Keyboard)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OledCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                var dragY = 0f
                                detectVerticalDragGestures(
                                    onDragStart = { dragY = 0f },
                                    onVerticalDrag = { _, amount -> dragY += amount },
                                    onDragEnd = {
                                        if (dragY > 50f) focusSearchAndKeyboard()
                                    }
                                )
                            }
                            .combinedClickable(
                                onClick = { expandSchedule = !expandSchedule },
                                onDoubleClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNavigate(NoorRoute.IDLE_DHIKR)
                                },
                                onLongClick = {
                                    if (state.settings.isFeatureEnabled(FeatureCatalog.LONG_PRESS_CLOCK_HUB)) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onNavigate(NoorRoute.EXTENSIONS_HUB)
                                    }
                                }
                            )
                            .testTag("home_top_status_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(phaseAccentBrush(phase, primary, tertiary))
                                .padding(horizontal = 14.dp, vertical = 11.dp)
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
                                    NoorGeometricEmblem(
                                        modifier = Modifier.size(34.dp),
                                        accentColor = primary
                                    )
                                    Spacer(modifier = Modifier.width(9.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.Bottom) {
                                            Text(
                                                text = state.clock.timeText,
                                                style = TextStyle(
                                                    fontFamily = JetBrainsMono,
                                                    fontSize = 26.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (showSecondsEffective) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = state.clock.secondsText,
                                                    style = TextStyle(
                                                        fontFamily = JetBrainsMono,
                                                        fontSize = 12.sp,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = primary,
                                                    modifier = Modifier.padding(bottom = 4.dp)
                                                )
                                            }
                                            if (state.clock.periodText.isNotEmpty()) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = state.clock.periodText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(bottom = 4.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${state.todaySchedule?.hijriDisplay ?: "…"} · ${state.locationName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onNavigate(NoorRoute.HIDDEN_VAULT) },
                                        modifier = Modifier.testTag("home_vault_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "خزينة التطبيقات المخفية والمقفلة",
                                            tint = if (state.hiddenApps.isNotEmpty() || state.lockedApps.isNotEmpty()) {
                                                primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onNavigate(NoorRoute.IDLE_DHIKR) },
                                        modifier = Modifier.testTag("home_idle_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.NightsStay,
                                            contentDescription = stringResource(R.string.content_desc_idle),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onNavigate(NoorRoute.SETTINGS) },
                                        modifier = Modifier.testTag("home_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = stringResource(R.string.content_desc_settings),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = next?.nextPrayer?.arabicName ?: "الصلاة",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = primary
                                    )
                                    if (next != null) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = PrayerTimeCalculator.formatMinutes(
                                                next.nextPrayerMinutes,
                                                state.settings.use24HourClock
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = PrayerTimeCalculator.formatCountdown(next?.remainingMillis ?: 0L),
                                        style = TextStyle(
                                            fontFamily = JetBrainsMono,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = if (expandSchedule) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = "عرض المواقيت",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { next?.progress ?: 0f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape),
                                color = if (state.isFocusModeActive) tertiary else primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )

                            AnimatedVisibility(visible = expandSchedule && state.todaySchedule != null) {
                                Column(modifier = Modifier.padding(top = 10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        state.todaySchedule?.prayers.orEmpty().forEach { entry ->
                                            PrayerMiniCell(
                                                entry = entry,
                                                isNext = entry.name == next?.nextPrayer,
                                                use24Hour = state.settings.use24HourClock
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(onClick = onPreviewAzan)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 9.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.NotificationsActive,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "معاينة تراكب الأذان",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1.2 Compact Daily Wrap Pill + Mini Khatmah & Performance Profile Chip (v0.0.8)
                if (state.settings.isFeatureEnabled(FeatureCatalog.DAILY_WRAP_PILL)) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_daily_wrap_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = primary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "خلاصة يومك: ${todayPrayerLog.completedCount}/5 صلوات · ${todayPrayerLog.tasbihTotal} تسبيحة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (tel.usageAccessGranted && totalUsageTodayMs > 0L) {
                                    Text(
                                        text = SystemTelemetryProvider.formatDurationArabic(totalUsageTodayMs),
                                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                        color = primary
                                    )
                                } else {
                                    Text(
                                        text = "اسحب ↓ للبحث",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 1.3 Quick v0.0.8 Chips: Performance Profile + Mini Khatmah + Files/MCP/Hub
                if (state.settings.isFeatureEnabled(FeatureCatalog.PERF_CHIP_HOME) ||
                    state.settings.isFeatureEnabled(FeatureCatalog.KHATMAH_HOME_MINI)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (state.settings.isFeatureEnabled(FeatureCatalog.PERF_CHIP_HOME)) {
                                StatusPill(
                                    label = "الأداء: ${state.settings.performanceProfile.arabicName}",
                                    active = state.settings.performanceProfile != PerformanceProfile.BALANCED,
                                    icon = Icons.Outlined.Speed,
                                    onClick = onCyclePerformanceProfile,
                                    modifier = Modifier.testTag("home_perf_cycle_chip")
                                )
                            }
                            if (state.settings.isFeatureEnabled(FeatureCatalog.KHATMAH_HOME_MINI)) {
                                val pct = ((state.settings.khatmahPagesRead / 604f) * 100).toInt()
                                StatusPill(
                                    label = "الختمة: $pct%",
                                    active = state.settings.khatmahPagesRead > 0,
                                    onClick = onOpenWorshipPage
                                )
                            }
                            StatusPill(
                                label = "الملفات",
                                active = false,
                                onClick = { onNavigate(NoorRoute.FILE_MANAGER) }
                            )
                            StatusPill(
                                label = "MCP",
                                active = false,
                                onClick = { onNavigate(NoorRoute.MCP_CLIENT) }
                            )
                            StatusPill(
                                label = "PS4",
                                active = false,
                                onClick = { onNavigate(NoorRoute.PS4_BRIDGE) },
                                modifier = Modifier.testTag("home_ps4_chip")
                            )
                            StatusPill(
                                label = "NoorHub",
                                active = true,
                                onClick = { onNavigate(NoorRoute.NOORHUB) },
                                modifier = Modifier.testTag("home_noorhub_chip")
                            )
                            StatusPill(
                                label = "100 إضافة",
                                active = false,
                                onClick = { onNavigate(NoorRoute.EXTENSIONS_HUB) }
                            )
                        }
                    }
                }

                // 1.5 Dark Mode Recommendation Banner
                item(span = { GridItemSpan(maxLineSpan) }) {
                    if (!RootBridgeManager.isSystemDarkMode(context)) {
                        DarkModeRecommendationCard(onNotify = onNotify)
                    }
                }

                // 2. Real Live System Status Strip (+ Refresh Rate Hz & Battery Temp)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val netIcon = when (tel.networkKind) {
                        NetworkKind.WIFI -> Icons.Outlined.Wifi
                        NetworkKind.CELLULAR -> Icons.Outlined.SignalCellularAlt
                        NetworkKind.ETHERNET -> Icons.Outlined.Wifi
                        NetworkKind.OFFLINE -> Icons.Outlined.WifiOff
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onNavigate(NoorRoute.SYSTEM_MONITOR) }
                            .horizontalScroll(rememberScrollState())
                            .testTag("home_system_strip"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TelemetryChip(
                            icon = if (tel.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                            value = "${tel.batteryPercent}%",
                            highlighted = tel.isCharging
                        )
                        TelemetryChip(
                            icon = Icons.Outlined.Speed,
                            value = "${refreshRateHz}Hz",
                            highlighted = refreshRateHz >= 90
                        )
                        if (tel.batteryTempCelsius > 0f) {
                            TelemetryChip(
                                icon = Icons.Outlined.DeviceThermostat,
                                value = String.format(Locale.US, "%.0f°C", tel.batteryTempCelsius),
                                highlighted = tel.batteryTempCelsius >= 40f
                            )
                        }
                        TelemetryChip(
                            icon = netIcon,
                            value = tel.networkKind.arabicLabel,
                            highlighted = tel.networkKind != NetworkKind.OFFLINE
                        )
                        TelemetryChip(
                            icon = Icons.Outlined.Storage,
                            value = "حر ${SystemTelemetryProvider.formatBytesGb(tel.storageFreeBytes)}"
                        )
                        TelemetryChip(
                            icon = Icons.Outlined.Memory,
                            value = "RAM ${tel.ramFreeMb}MB"
                        )
                    }
                }

                // 3. Smart Floating Media Bar (shown ONLY when real audio/radio is active)
                if (state.radioState.status != RadioPlaybackStatus.STOPPED || externalAudioPlaying) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val isRadio = state.radioState.status != RadioPlaybackStatus.STOPPED
                        OledCard(
                            highlighted = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smart_media_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    if (isRadio && state.radioState.status == RadioPlaybackStatus.BUFFERING) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = primary)
                                    } else {
                                        Icon(
                                            imageVector = if (isRadio) Icons.Outlined.GraphicEq else Icons.Outlined.MusicNote,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isRadio) state.radioState.station.arabicName else "وسائط قيد التشغيل الآن",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!isRadio) {
                                        IconButton(onClick = { MediaStatusMonitor.previous(context) }) {
                                            Icon(Icons.Outlined.SkipPrevious, contentDescription = "السابق", tint = MaterialTheme.colorScheme.onSurface)
                                        }
                                        IconButton(onClick = { MediaStatusMonitor.playPause(context) }) {
                                            Icon(Icons.Outlined.Pause, contentDescription = "إيقاف مؤقت", tint = primary)
                                        }
                                        IconButton(onClick = { MediaStatusMonitor.next(context) }) {
                                            Icon(Icons.Outlined.SkipNext, contentDescription = "التالي", tint = MaterialTheme.colorScheme.onSurface)
                                        }
                                    } else {
                                        IconButton(onClick = onToggleRadio) {
                                            Icon(
                                                imageVector = if (state.radioState.status == RadioPlaybackStatus.ERROR) {
                                                    Icons.Outlined.PlayArrow
                                                } else {
                                                    Icons.Outlined.Stop
                                                },
                                                contentDescription = "تشغيل أو إيقاف الإذاعة",
                                                tint = primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Contextual 4-App Row ("مقترحة الآن") when search is empty
                if (state.settings.isFeatureEnabled(FeatureCatalog.CONTEXTUAL_ROW) &&
                    state.searchQuery.isEmpty() && contextualApps.isNotEmpty()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "مقترحة الآن",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                contextualApps.forEach { app ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .combinedClickable(
                                                onClick = { onLaunchApp(app) },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onLongPressApp(app)
                                                }
                                            )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            LightweightAppBadge(
                                                app = app,
                                                iconMode = state.settings.iconRenderMode,
                                                appsRepo = appsRepo,
                                                size = 40.dp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Customizable Smart Folders Row
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "المجلدات الذكية",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onCreateFolderClick)
                                    .testTag("home_create_folder_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, tint = primary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("مجلد", style = MaterialTheme.typography.labelSmall, color = primary)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.smartFolders.isEmpty()) {
                                Text(
                                    text = "اضغط «مجلد» لتنظيم تطبيقاتك بسهولة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            } else {
                                state.smartFolders.forEach { folder ->
                                    SmartFolderPreviewCard(
                                        folder = folder,
                                        iconMode = state.settings.iconRenderMode,
                                        appsRepo = appsRepo,
                                        onClick = { onOpenFolder(folder) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.isFocusModeActive) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            shape = CircleShape,
                            color = tertiary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, tertiary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .clickable(onClick = onToggleFocus)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.DoNotDisturbOn, contentDescription = null, tint = tertiary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "وضع التركيز · أُخفي ${state.hiddenFocusCount} تطبيقاً مشتتاً",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tertiary
                                    )
                                }
                                Text("إيقاف", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // 6. Smart Search Bar (Slash Commands · Unit/Currency Converter · Calculator · Apps)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OledCard(
                            highlighted = state.searchQuery.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val leadingIcon = when {
                                    slashMatches.isNotEmpty() -> Icons.Outlined.Terminal
                                    conversionResult != null -> Icons.Outlined.SwapHoriz
                                    state.calcResult != null -> Icons.Outlined.Calculate
                                    else -> Icons.Outlined.Search
                                }
                                Icon(
                                    imageVector = leadingIcon,
                                    contentDescription = stringResource(R.string.content_desc_search),
                                    tint = if (state.searchQuery.isNotEmpty()) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (state.searchQuery.isEmpty()) {
                                        Text(
                                            text = "ابحث، أو جرّب /ps4 · /files · /mcp · /hub",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = state.searchQuery,
                                        onValueChange = onSearchChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(searchFocusRequester)
                                            .testTag("home_search_input")
                                    )
                                }
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.content_desc_clear),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Recent Search History Chips (v0.0.8)
                        if (state.settings.isFeatureEnabled(FeatureCatalog.SEARCH_HISTORY) &&
                            state.searchQuery.isEmpty() &&
                            state.settings.recentSearchItems.isNotEmpty()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.settings.recentSearchItems.forEach { term ->
                                    StatusPill(
                                        label = term,
                                        active = false,
                                        onClick = { onSearchChange(term) }
                                    )
                                }
                            }
                        }

                        // Slash Commands Results
                        AnimatedVisibility(visible = slashMatches.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                slashMatches.take(6).forEach { cmd ->
                                    OledCard(
                                        highlighted = true,
                                        onClick = { executeSlashCommand(cmd.id) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("slash_cmd_${cmd.id.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Outlined.Terminal, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(cmd.title, style = MaterialTheme.typography.titleSmall)
                                                    Text(cmd.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Text(
                                                text = cmd.trigger,
                                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                color = primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Unit & Reference Currency Conversion Result
                        AnimatedVisibility(visible = conversionResult != null) {
                            if (conversionResult != null) {
                                OledCard(
                                    highlighted = true,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(conversionResult.outputValue))
                                        onNotify("تم نسخ الناتج: ${conversionResult.outputValue}")
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("smart_conversion_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = "${conversionResult.categoryLabel} · ${conversionResult.inputLabel}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = "= ${conversionResult.outputValue}",
                                                        style = TextStyle(fontFamily = JetBrainsMono, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                                                        color = primary
                                                    )
                                                }
                                            }
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ", tint = primary, modifier = Modifier.size(18.dp))
                                        }
                                        conversionResult.note?.let { note ->
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tertiary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Instant Calculator Result Glass Card
                        val calc = state.calcResult
                        AnimatedVisibility(visible = calc != null && conversionResult == null && slashMatches.isEmpty()) {
                            if (calc != null) {
                                OledCard(
                                    highlighted = true,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(calc.formattedResult))
                                        onNotify("تم نسخ الناتج: ${calc.formattedResult}")
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("instant_calc_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Calculate, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = calc.expression,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "= ${calc.formattedResult}",
                                                    style = TextStyle(
                                                        fontFamily = JetBrainsMono,
                                                        fontSize = 22.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = primary
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "نسخ الناتج",
                                            tint = primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppSortMode.entries.forEach { mode ->
                                StatusPill(
                                    label = mode.arabicLabel,
                                    active = state.settings.appSortMode == mode,
                                    onClick = { onSortChange(mode) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "كل التطبيقات (${state.visibleApps.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (tel.usageAccessGranted) {
                                    "إحصائيات النظام الرسمية"
                                } else {
                                    "سجل محلي · اضغط للإذن"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (tel.usageAccessGranted) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { onNavigate(NoorRoute.SYSTEM_MONITOR) }
                            )
                        }
                    }
                }

                // 7. 5-COLUMN COMPACT CIRCULAR OFFICIAL APP ICONS GRID
                if (state.visibleApps.isEmpty() && state.calcResult == null && conversionResult == null && slashMatches.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (state.allApps.isEmpty()) {
                                    "جاري جلب التطبيقات المثبتة من النظام…"
                                } else {
                                    "لا توجد تطبيقات مطابقة للبحث"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(state.visibleApps, key = { it.packageName }) { app ->
                        CompactCircularAppTile(
                            app = app,
                            iconMode = state.settings.iconRenderMode,
                            shapeStyle = state.settings.iconShapeStyle,
                            showLabel = state.settings.showAppLabels,
                            appsRepo = appsRepo,
                            onClick = { onLaunchApp(app) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressApp(app)
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactCircularAppTile(
    app: InstalledApp,
    iconMode: IconRenderMode,
    shapeStyle: IconShapeStyle,
    showLabel: Boolean,
    appsRepo: InstalledAppsRepository,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp, horizontal = 1.dp)
            .testTag("app_grid_tile_${app.packageName}")
    ) {
        LightweightAppBadge(
            app = app,
            iconMode = iconMode,
            appsRepo = appsRepo,
            size = 48.dp,
            shapeStyle = shapeStyle
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TelemetryChip(
    icon: ImageVector,
    value: String,
    highlighted: Boolean = false
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        shape = CircleShape,
        color = if (highlighted) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
        border = BorderStroke(
            1.dp,
            if (highlighted) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = if (highlighted) accent else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PrayerMiniCell(
    entry: PrayerEntry,
    isNext: Boolean,
    use24Hour: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = entry.name.arabicName,
            style = MaterialTheme.typography.labelSmall,
            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = PrayerTimeCalculator.formatMinutes(entry.minutesFromMidnight, use24Hour).substringBefore(" "),
            style = TextStyle(
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                fontFeatureSettings = "tnum",
                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (isNext) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
