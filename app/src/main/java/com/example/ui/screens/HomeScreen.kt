package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Storage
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.launcher.InstalledApp
import com.example.launcher.InstalledAppsRepository
import com.example.prayer.PrayerEntry
import com.example.prayer.PrayerName
import com.example.prayer.PrayerTimeCalculator
import com.example.prayer.TimePhase
import com.example.radio.RadioPlaybackStatus
import com.example.system.NetworkKind
import com.example.system.RootBridgeManager
import com.example.system.SystemTelemetryProvider
import com.example.ui.NoorRoute
import com.example.ui.NoorUiState
import com.example.ui.SmartFolderUi
import com.example.ui.components.DarkModeRecommendationCard
import com.example.ui.components.LightweightAppBadge
import com.example.ui.components.NoorGeometricEmblem
import com.example.ui.components.OledCard
import com.example.ui.components.SmartFolderPreviewCard
import com.example.ui.components.StatusPill
import com.example.ui.components.phaseAccentBrush
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.launch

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
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val primary = MaterialTheme.colorScheme.primary

    // Back press on secondary pager pages returns smoothly to Page 0 (All Apps)
    BackHandler(enabled = pagerState.currentPage != 0) {
        scope.launch { pagerState.animateScrollToPage(0) }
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
            // ── 3 SWIPEABLE SMART PAGES (Home Apps · Worship & Tasbih · System Control Hub) ──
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
                        onEnterIdle = { onNavigate(NoorRoute.IDLE_DHIKR) },
                        onToggleRadio = onToggleRadio,
                        onNotify = onNotify
                    )
                    else -> ControlHubPage(
                        state = state,
                        quickNotes = quickNotes,
                        onSaveNote = onSaveNote,
                        onDeleteNote = onDeleteNote,
                        onNavigate = onNavigate,
                        onPreviewAzan = onPreviewAzan,
                        onNotify = onNotify
                    )
                }
            }

            // ── SLEEK PAGE INDICATOR & DOCK ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Page Dots
                val labels = listOf("التطبيقات", "العبادة", "التحكم")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    labels.forEachIndexed { idx, label ->
                        val active = pagerState.currentPage == idx
                        val pillWidth by animateDpAsState(
                            targetValue = if (active) 22.dp else 6.dp,
                            animationSpec = tween(220),
                            label = "pager_dot_w"
                        )
                        val pillColor by animateColorAsState(
                            targetValue = if (active) primary else MaterialTheme.colorScheme.outlineVariant,
                            animationSpec = tween(220),
                            label = "pager_dot_c"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("pager_tab_$idx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(pillWidth)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(pillColor)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                // Compact Bottom Glass Dock
                val haptic = LocalHapticFeedback.current
                OledCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_dock_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.dockApps.isEmpty()) {
                            DockFallbackButton("الهاتف", Icons.Outlined.Call, onOpenDialer)
                            DockFallbackButton("الرسائل", Icons.Outlined.Message, onOpenMessages)
                            DockFallbackButton("السكون", Icons.Outlined.NightsStay) {
                                onNavigate(NoorRoute.IDLE_DHIKR)
                            }
                            DockFallbackButton("التحكم", Icons.Outlined.Settings) {
                                scope.launch { pagerState.animateScrollToPage(2) }
                            }
                        } else {
                            state.dockApps.take(4).forEach { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onLongPressApp(app)
                                            }
                                        )
                                        .padding(vertical = 2.dp)
                                ) {
                                    LightweightAppBadge(
                                        app = app,
                                        iconMode = state.settings.iconRenderMode,
                                        appsRepo = appsRepo,
                                        size = 44.dp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AllAppsHomePage(
    state: NoorUiState,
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
    onNotify: (String) -> Unit
) {
    var expandSchedule by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val phase = state.nextPrayer?.currentPhase ?: TimePhase.MORNING
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val next = state.nextPrayer
    val tel = state.telemetry

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_all_apps_grid"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Compact Smoked Glass Header
            item(span = { GridItemSpan(maxLineSpan) }) {
                OledCard(
                    modifier = Modifier
                        .fillMaxWidth()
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
                                        if (state.settings.showSeconds) {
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
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { expandSchedule = !expandSchedule }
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

            // 1.5 Dark Mode Recommendation Banner (visible whenever system is in Light Mode)
            item(span = { GridItemSpan(maxLineSpan) }) {
                val context = androidx.compose.ui.platform.LocalContext.current
                if (!RootBridgeManager.isSystemDarkMode(context)) {
                    DarkModeRecommendationCard(onNotify = onNotify)
                }
            }

            // 2. Real Live System Status Strip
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

            // 3. Customizable Smart Folders Row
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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

            // 4. Active Quran Radio bar & Focus Mode Pill
            if (state.radioState.status != RadioPlaybackStatus.STOPPED) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (state.radioState.status == RadioPlaybackStatus.BUFFERING) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = primary)
                                } else {
                                    Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = state.radioState.station.arabicName,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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

            // 5. Search Bar + Instant Safe Calculator Result Card + Sort Pills
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OledCard(
                        highlighted = state.searchQuery.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (state.calcResult != null) Icons.Outlined.Calculate else Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.content_desc_search),
                                tint = if (state.calcResult != null) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        text = "ابحث أو احسب (مثال: 125×4)…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

                    // Instant Calculator Result Glass Card
                    val calc = state.calcResult
                    AnimatedVisibility(visible = calc != null) {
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

            // 6. 5-COLUMN COMPACT CIRCULAR OFFICIAL APP ICONS GRID
            if (state.visibleApps.isEmpty() && state.calcResult == null) {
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactCircularAppTile(
    app: InstalledApp,
    iconMode: com.example.data.prefs.IconRenderMode,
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
            size = 48.dp
        )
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
private fun DockFallbackButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
