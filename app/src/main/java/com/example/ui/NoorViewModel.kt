package com.example.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.NoorOsApp
import com.example.data.NoorRepository
import com.example.data.SystemHealthSnapshot
import com.example.data.local.DhikrCategory
import com.example.data.local.DhikrEntity
import com.example.data.local.PrayerLogEntity
import com.example.data.local.QuickNoteEntity
import com.example.data.local.SmartFolderEntity
import com.example.data.prefs.AppSortMode
import com.example.data.prefs.FocusOverrideMode
import com.example.data.prefs.IconRenderMode
import com.example.data.prefs.IconShapeStyle
import com.example.data.prefs.NoorSettings
import com.example.data.prefs.PerformanceProfile
import com.example.launcher.AppCategory
import com.example.launcher.AppShortcutItem
import com.example.launcher.InstalledApp
import com.example.prayer.AzanEventBus
import com.example.prayer.AzanTriggerEvent
import com.example.prayer.CalculationMethod
import com.example.prayer.CityPreset
import com.example.prayer.DailyPrayerSchedule
import com.example.prayer.NextPrayerState
import com.example.prayer.PrayerAlarmScheduler
import com.example.prayer.PrayerName
import com.example.prayer.PrayerTimeCalculator
import com.example.radio.QuranRadioService
import com.example.radio.QuranRadioState
import com.example.radio.QuranRadioStateHolder
import com.example.radio.QuranRadioStations
import com.example.radio.RadioPlaybackStatus
import com.example.security.AppLockHelper
import com.example.system.OfficialAppUsageRecord
import com.example.system.SystemControlsHelper
import com.example.system.SystemTelemetrySnapshot
import com.example.tools.CalcResult
import com.example.tools.InstantCalculator
import com.example.ui.theme.NoorThemePack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

enum class NoorRoute {
    HOME,
    SYSTEM_MONITOR,
    SYSTEM_SETTINGS_HUB,
    VISUAL_ROOT_ENGINE,
    FILE_MANAGER,
    MCP_CLIENT,
    PS4_BRIDGE,
    NOORHUB,
    EXTENSIONS_HUB,
    HIDDEN_VAULT,
    SETTINGS,
    IDLE_DHIKR
}

enum class SettingsTab(val arabicTitle: String) {
    APPEARANCE("المظهر"),
    PRAYERS("المواقيت"),
    IDLE("السكون"),
    DHIKR("الأذكار"),
    MEMORY("الذاكرة")
}

data class SmartFolderUi(
    val entity: SmartFolderEntity,
    val apps: List<InstalledApp>
)

sealed interface PendingUnlockAction {
    data class LaunchApp(val app: InstalledApp) : PendingUnlockAction
    data object OpenHiddenVault : PendingUnlockAction
    data class ToggleAppLock(val app: InstalledApp, val newLocked: Boolean) : PendingUnlockAction
    data object DisablePin : PendingUnlockAction
}

data class PendingPs4Transfer(
    val localFilePath: String,
    val fileName: String,
    val asPayload: Boolean
)

data class ClockDisplay(
    val timeText: String = "00:00",
    val secondsText: String = "00",
    val periodText: String = "",
    val dayPhaseHour: Int = 12
)

data class NoorUiState(
    val route: NoorRoute = NoorRoute.HOME,
    val settingsTab: SettingsTab = SettingsTab.APPEARANCE,
    val settings: NoorSettings = NoorSettings(),
    val locationName: String = "مكة المكرمة",
    val clock: ClockDisplay = ClockDisplay(),
    val todaySchedule: DailyPrayerSchedule? = null,
    val nextPrayer: NextPrayerState? = null,
    val isFocusModeActive: Boolean = false,
    val searchQuery: String = "",
    val isRefreshing: Boolean = false,
    val telemetry: SystemTelemetrySnapshot = SystemTelemetrySnapshot(),
    val allApps: List<InstalledApp> = emptyList(),
    val visibleApps: List<InstalledApp> = emptyList(),
    val hiddenApps: List<InstalledApp> = emptyList(),
    val lockedApps: List<InstalledApp> = emptyList(),
    val dockApps: List<InstalledApp> = emptyList(),
    val smartFolders: List<SmartFolderUi> = emptyList(),
    val hiddenFocusCount: Int = 0,
    val selectedAppForSheet: InstalledApp? = null,
    val selectedAppShortcuts: List<AppShortcutItem> = emptyList(),
    val selectedFolderForSheet: SmartFolderUi? = null,
    val pendingUnlockAction: PendingUnlockAction? = null,
    val pinError: String? = null,
    val dhikrList: List<DhikrEntity> = emptyList(),
    val filteredDhikr: List<DhikrEntity> = emptyList(),
    val currentDhikrIndex: Int = 0,
    val tasbihCount: Int = 0,
    val radioState: QuranRadioState = QuranRadioState(),
    val activeAzan: AzanTriggerEvent? = null,
    val isAzanMuted: Boolean = false,
    val systemHealth: SystemHealthSnapshot? = null,
    val cachedPrayerDaysCount: Int = 0,
    val monitorWeekly: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val calcResult: CalcResult? = null,
    val todayPrayerLog: PrayerLogEntity = PrayerLogEntity(dateKey = ""),
    val last7DaysLogs: List<Pair<String, Int>> = emptyList(),
    val streakDays: Int = 0,
    val lifetimeTasbih: Int = 0
)

class NoorViewModel(
    application: Application,
    private val repository: NoorRepository
) : AndroidViewModel(application) {

    private val _route = MutableStateFlow(NoorRoute.HOME)
    private val _settingsTab = MutableStateFlow(SettingsTab.APPEARANCE)
    private val _searchQuery = MutableStateFlow("")
    private val _isRefreshing = MutableStateFlow(false)
    private val _rawApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val _usageToday = MutableStateFlow<Map<String, OfficialAppUsageRecord>>(emptyMap())
    private val _usageWeek = MutableStateFlow<Map<String, OfficialAppUsageRecord>>(emptyMap())
    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _todaySchedule = MutableStateFlow<DailyPrayerSchedule?>(null)
    private val _tomorrowSchedule = MutableStateFlow<DailyPrayerSchedule?>(null)
    private val _activeAzan = MutableStateFlow<AzanTriggerEvent?>(null)
    private val _isAzanMuted = MutableStateFlow(false)
    private val _dhikrIndex = MutableStateFlow(0)
    private val _tasbihCount = MutableStateFlow(0)
    private val _systemHealth = MutableStateFlow<SystemHealthSnapshot?>(null)
    private val _lastInteractionAt = MutableStateFlow(System.currentTimeMillis())
    private val _selectedAppPackage = MutableStateFlow<String?>(null)
    private val _selectedAppShortcuts = MutableStateFlow<List<AppShortcutItem>>(emptyList())
    private val _selectedFolderId = MutableStateFlow<Int?>(null)
    private val _pendingUnlock = MutableStateFlow<PendingUnlockAction?>(null)
    private val _pinError = MutableStateFlow<String?>(null)
    private val _monitorWeekly = MutableStateFlow(false)
    private val _isDefaultLauncher = MutableStateFlow(false)

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val recentPrayerLogs: StateFlow<List<PrayerLogEntity>> = repository.recentPrayerLogsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val lifetimeTasbihCount: StateFlow<Int> = repository.lifetimeTasbihFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = 0
    )

    val quickNotes: StateFlow<List<QuickNoteEntity>> = repository.quickNotesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    private val _focusTimerSecondsLeft = MutableStateFlow(0)
    val focusTimerSecondsLeft: StateFlow<Int> = _focusTimerSecondsLeft

    private val _focusTimerRunning = MutableStateFlow(false)
    val focusTimerRunning: StateFlow<Boolean> = _focusTimerRunning

    private val _pendingMcpFile = MutableStateFlow<Pair<String, String>?>(null)
    val pendingMcpFile: StateFlow<Pair<String, String>?> = _pendingMcpFile

    private val _pendingPs4Transfer = MutableStateFlow<PendingPs4Transfer?>(null)
    val pendingPs4Transfer: StateFlow<PendingPs4Transfer?> = _pendingPs4Transfer

    val ps4Queue: com.example.ps4.Ps4QueueController by lazy {
        com.example.ps4.Ps4QueueController(
            context = getApplication(),
            scope = viewModelScope,
            onToast = { msg -> _toastMessage.tryEmit(msg) }
        )
    }

    private var focusTimerAutoEnabledFocus = false
    private var vaultLastUnlockedMs: Long = 0L

    private var lastTriggeredPrayerKey: String? = null
    private var lastComputedDateKey: String? = null
    private var lastComputedConfigKey: String? = null
    private var toneGenerator: ToneGenerator? = null
    private var packageReceiver: BroadcastReceiver? = null

    val uiState: StateFlow<NoorUiState> = combine(
        combine(
            _route,
            _settingsTab,
            repository.settingsFlow,
            _nowMillis,
            _searchQuery
        ) { route, tab, settings, now, query ->
            Tuple5(route, tab, settings, now, query)
        },
        combine(
            _rawApps,
            repository.allUsageFlow,
            _usageToday,
            _usageWeek,
            repository.allDhikrFlow
        ) { apps, usage, todayStats, weekStats, dhikr ->
            Tuple5(apps, usage, todayStats, weekStats, dhikr)
        },
        combine(
            repository.allFoldersFlow,
            repository.allFolderAppsFlow,
            _todaySchedule,
            _tomorrowSchedule,
            repository.telemetry.telemetry
        ) { folders, folderApps, today, tomorrow, telemetry ->
            Tuple5(folders, folderApps, today, tomorrow, telemetry)
        },
        combine(
            _activeAzan,
            _isAzanMuted,
            _dhikrIndex,
            _tasbihCount,
            _isRefreshing
        ) { azan, muted, dhikrIdx, tasbih, refreshing ->
            Tuple5(azan, muted, dhikrIdx, tasbih, refreshing)
        },
        combine(
            QuranRadioStateHolder.state,
            _systemHealth,
            repository.cachedPrayerDaysCountFlow,
            combine(_selectedAppPackage, _selectedAppShortcuts, _selectedFolderId) { p, s, f -> Triple(p, s, f) },
            combine(_pendingUnlock, _pinError, _monitorWeekly, _isDefaultLauncher) { u, e, w, d -> Tuple4(u, e, w, d) }
        ) { radio, health, cachedDays, sheetSel, sec ->
            Tuple5(radio, health, cachedDays, sheetSel, sec)
        }
    ) { nav, appData, sysData, overlay, misc ->
        val (route, tab, settings, now, query) = nav
        val (rawApps, usageList, todayStats, weekStats, dhikrList) = appData
        val (folderEntities, folderRefs, today, tomorrow, telemetry) = sysData
        val (azan, muted, dhikrIdx, tasbih, refreshing) = overlay
        val (radio, health, cachedDays, sheetSel, sec) = misc
        val (selectedPkg, selectedShortcuts, selectedFolderId) = sheetSel
        val (pendingUnlock, pinError, monitorWeekly, isDefault) = sec

        val clock = buildClockDisplay(now, settings.use24HourClock)
        val nextPrayer = if (today != null && tomorrow != null) {
            PrayerTimeCalculator.evaluateNextPrayer(
                nowMillis = now,
                todaySchedule = today,
                tomorrowSchedule = tomorrow,
                focusWindowMinutes = settings.focusMinutesBeforeAzan
            )
        } else null

        val isFocusActive = when (settings.focusOverride) {
            FocusOverrideMode.FORCE_ON -> true
            FocusOverrideMode.FORCE_OFF -> false
            FocusOverrideMode.AUTO -> settings.performanceProfile.autoFocusHide ||
                nextPrayer?.isFocusWindowAuto == true
        }

        val usageMap = usageList.associateBy { it.packageName }
        val mergedApps = rawApps.map { app ->
            val u = usageMap[app.packageName]
            val tStat = todayStats[app.packageName]
            val wStat = weekStats[app.packageName]
            app.copy(
                launchCount = u?.launchCount ?: 0,
                morningCount = u?.morningCount ?: 0,
                afternoonCount = u?.afternoonCount ?: 0,
                eveningCount = u?.eveningCount ?: 0,
                lastLaunchedAt = u?.lastLaunchedAt ?: 0L,
                systemUsageTodayMs = tStat?.totalForegroundMs ?: 0L,
                systemUsageWeekMs = wStat?.totalForegroundMs ?: 0L,
                systemLastUsedMs = maxOf(tStat?.lastTimeUsedMs ?: 0L, wStat?.lastTimeUsedMs ?: 0L),
                isPinnedDock = u?.isPinnedDock ?: false,
                isHidden = u?.isHidden ?: false,
                isLocked = u?.isLocked ?: false
            )
        }

        val hiddenApps = mergedApps.filter { it.isHidden }
        val lockedApps = mergedApps.filter { it.isLocked }
        val nonHiddenApps = mergedApps.filterNot { it.isHidden }

        val hiddenFocusCount = if (isFocusActive) {
            nonHiddenApps.count { it.category.isDistractingInFocus }
        } else 0

        val focusFiltered = if (isFocusActive) {
            nonHiddenApps.filterNot { it.category.isDistractingInFocus }
        } else {
            nonHiddenApps
        }

        val queryTrimmed = query.trim().lowercase()
        val queryFiltered = if (queryTrimmed.isEmpty()) {
            focusFiltered
        } else {
            focusFiltered.filter {
                it.label.lowercase().contains(queryTrimmed) ||
                    it.packageName.lowercase().contains(queryTrimmed) ||
                    it.category.arabicLabel.contains(queryTrimmed)
            }
        }

        val sortedVisible = sortApps(queryFiltered, settings.appSortMode, clock.dayPhaseHour)
        val dock = selectDockApps(focusFiltered, clock.dayPhaseHour)

        val appsByPkg = mergedApps.associateBy { it.packageName }
        val refsByFolder = folderRefs.groupBy { it.folderId }
        val smartFolders = folderEntities.map { folder ->
            val resolvedApps = if (folder.autoCategoryId != null && refsByFolder[folder.id].isNullOrEmpty()) {
                mergedApps.filter { it.category.id == folder.autoCategoryId && !it.isHidden }
            } else {
                refsByFolder[folder.id].orEmpty()
                    .mapNotNull { appsByPkg[it.packageName] }
                    .filterNot { it.isHidden }
            }
            SmartFolderUi(
                entity = folder,
                apps = sortApps(resolvedApps, AppSortMode.SMART_TIME, clock.dayPhaseHour)
            )
        }

        val filteredDhikr = if (settings.dhikrCategory == DhikrCategory.ALL) {
            dhikrList
        } else {
            dhikrList.filter { it.category == settings.dhikrCategory.id }.ifEmpty { dhikrList }
        }
        val safeDhikrIdx = if (filteredDhikr.isEmpty()) 0 else dhikrIdx % filteredDhikr.size

        NoorUiState(
            route = route,
            settingsTab = tab,
            settings = settings,
            locationName = repository.resolveLocationName(settings),
            clock = clock,
            todaySchedule = today,
            nextPrayer = nextPrayer,
            isFocusModeActive = isFocusActive,
            searchQuery = query,
            isRefreshing = refreshing,
            telemetry = telemetry,
            allApps = mergedApps,
            visibleApps = sortedVisible,
            hiddenApps = hiddenApps,
            lockedApps = lockedApps,
            dockApps = dock,
            smartFolders = smartFolders,
            hiddenFocusCount = hiddenFocusCount,
            selectedAppForSheet = selectedPkg?.let { appsByPkg[it] },
            selectedAppShortcuts = selectedShortcuts,
            selectedFolderForSheet = selectedFolderId?.let { id -> smartFolders.firstOrNull { it.entity.id == id } },
            pendingUnlockAction = pendingUnlock,
            pinError = pinError,
            dhikrList = dhikrList,
            filteredDhikr = filteredDhikr,
            currentDhikrIndex = safeDhikrIdx,
            tasbihCount = tasbih,
            radioState = radio,
            activeAzan = azan,
            isAzanMuted = muted,
            systemHealth = health?.copy(cachedPrayerDays = cachedDays),
            cachedPrayerDaysCount = cachedDays,
            monitorWeekly = monitorWeekly,
            isDefaultLauncher = isDefault,
            calcResult = InstantCalculator.tryEvaluate(query)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NoorUiState()
    )

    init {
        packageReceiver = repository.appsRepo.registerPackageChangeReceiver {
            refreshAll(silent = true)
        }

        viewModelScope.launch {
            repository.ensureSeeded()
            refreshAll(silent = true)
        }

        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                QuranRadioStateHolder.selectStation(settings.selectedStationId)
                refreshSchedulesIfNeeded(settings)
            }
        }

        viewModelScope.launch {
            AzanEventBus.events.collect { event ->
                showAzanOverlay(event)
            }
        }

        // Crisp 1-second ticker for clock, countdown, automatic idle mode, and in-app Azan trigger
        viewModelScope.launch {
            var tickCount = 0
            while (true) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now

                val state = uiState.value
                refreshSchedulesIfNeeded(state.settings)
                checkInAppAzanTrigger(now, state)
                checkAutoIdleMode(now, state)

                // Periodically refresh real RAM/Storage snapshot every 15s
                tickCount++
                if (tickCount % 15 == 0) {
                    repository.telemetry.refreshSnapshotImmediate()
                }
                if (_focusTimerRunning.value) {
                    val rem = _focusTimerSecondsLeft.value
                    if (rem > 1) {
                        _focusTimerSecondsLeft.value = rem - 1
                    } else {
                        _focusTimerSecondsLeft.value = 0
                        _focusTimerRunning.value = false
                        SystemControlsHelper.vibrateTick(getApplication(), strong = true)
                        _toastMessage.tryEmit("انتهت جلسة التركيز بنجاح!")
                        if (focusTimerAutoEnabledFocus) {
                            focusTimerAutoEnabledFocus = false
                            repository.prefs.setFocusOverride(FocusOverrideMode.AUTO)
                        }
                    }
                }
                delay(1_000L)
            }
        }

        // Smooth Dhikr rotation inside Idle mode
        viewModelScope.launch {
            while (true) {
                val intervalSec = uiState.value.settings.dhikrRotationSeconds.coerceIn(5, 30)
                delay(intervalSec * 1_000L)
                if (_route.value == NoorRoute.IDLE_DHIKR) {
                    val count = uiState.value.filteredDhikr.size
                    if (count > 1) {
                        _dhikrIndex.update { (it + 1) % count }
                    }
                }
            }
        }
    }

    fun refreshAll(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _isRefreshing.value = true
            try {
                repository.telemetry.refreshSnapshotImmediate()
                val apps = repository.appsRepo.loadInstalledApps()
                _rawApps.value = apps
                repository.ensureStarterFoldersIfNeeded(
                    installedApps = apps,
                    alreadySeeded = uiState.value.settings.smartFoldersSeeded
                )
                _usageToday.value = repository.telemetry.queryOfficialUsageStats(weekly = false)
                _usageWeek.value = repository.telemetry.queryOfficialUsageStats(weekly = true)
                _isDefaultLauncher.value = repository.appsRepo.isDefaultLauncher()
                refreshHealth()
                if (!silent) {
                    _toastMessage.tryEmit("تم تحديث ${apps.size} تطبيقاً ومعلومات النظام")
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun refreshSystemAndUsageOnResume() {
        viewModelScope.launch {
            repository.telemetry.refreshSnapshotImmediate()
            _usageToday.value = repository.telemetry.queryOfficialUsageStats(weekly = false)
            _usageWeek.value = repository.telemetry.queryOfficialUsageStats(weekly = true)
            _isDefaultLauncher.value = repository.appsRepo.isDefaultLauncher()
            refreshHealth()
        }
    }

    fun setAppSortMode(mode: AppSortMode) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setAppSortMode(mode) }
    }

    fun setMonitorWeekly(weekly: Boolean) {
        _monitorWeekly.value = weekly
    }

    fun openUsageAccessSettings() {
        repository.telemetry.openUsageAccessSettings()
    }

    // ── App Launch, Long-Press Sheet, Shortcuts, Hide/Lock ──

    fun requestLaunchApp(app: InstalledApp) {
        registerInteraction()
        if (app.isLocked && uiState.value.settings.hasAppLockConfigured) {
            _pinError.value = null
            _pendingUnlock.value = PendingUnlockAction.LaunchApp(app)
        } else {
            performLaunchApp(app)
        }
    }

    private fun performLaunchApp(app: InstalledApp) {
        val ok = repository.appsRepo.launchApp(app.packageName)
        if (ok) {
            viewModelScope.launch { repository.recordAppLaunch(app.packageName) }
        } else {
            _toastMessage.tryEmit("تعذر فتح ${app.label}")
        }
    }

    fun openAppActionsSheet(app: InstalledApp) {
        registerInteraction()
        _selectedAppPackage.value = app.packageName
        _selectedAppShortcuts.value = emptyList()
        viewModelScope.launch {
            val shortcuts = withContext(Dispatchers.IO) {
                repository.appsRepo.getAppShortcuts(app.packageName)
            }
            _selectedAppShortcuts.value = shortcuts
        }
    }

    fun dismissAppActionsSheet() {
        _selectedAppPackage.value = null
        _selectedAppShortcuts.value = emptyList()
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        dismissAppActionsSheet()
        val ok = repository.appsRepo.launchShortcut(shortcut)
        if (!ok) {
            _toastMessage.tryEmit("تعذر تشغيل الاختصار")
        }
    }

    fun openAppInfo(packageName: String) {
        dismissAppActionsSheet()
        repository.appsRepo.openAppInfo(packageName)
    }

    fun uninstallApp(packageName: String) {
        dismissAppActionsSheet()
        repository.appsRepo.uninstallApp(packageName)
    }

    fun setAppHidden(app: InstalledApp, hidden: Boolean) {
        registerInteraction()
        dismissAppActionsSheet()
        viewModelScope.launch {
            repository.setAppHidden(app.packageName, hidden)
            _toastMessage.tryEmit(
                if (hidden) "تم إخفاء ${app.label} في الخزينة" else "تم إظهار ${app.label}"
            )
        }
    }

    fun requestToggleAppLock(app: InstalledApp) {
        registerInteraction()
        val targetLocked = !app.isLocked
        if (!uiState.value.settings.hasAppLockConfigured) {
            if (targetLocked) {
                _toastMessage.tryEmit("أنشئ رمز PIN أولاً من خزينة الخصوصية لقفل التطبيقات")
                dismissAppActionsSheet()
                _route.value = NoorRoute.HIDDEN_VAULT
            }
            return
        }
        dismissAppActionsSheet()
        if (!targetLocked) {
            // Require verification before unlocking an app
            _pinError.value = null
            _pendingUnlock.value = PendingUnlockAction.ToggleAppLock(app, newLocked = false)
        } else {
            viewModelScope.launch {
                repository.setAppLocked(app.packageName, true)
                _toastMessage.tryEmit("تم قفل ${app.label}")
            }
        }
    }

    fun requestOpenHiddenVault() {
        registerInteraction()
        val settings = uiState.value.settings
        val autoLockMs = settings.vaultAutoLockMinutes * 60_000L
        val unlockedStillValid = vaultLastUnlockedMs > 0L &&
            (autoLockMs == 0L || System.currentTimeMillis() - vaultLastUnlockedMs < autoLockMs)
        if (settings.hasAppLockConfigured && !unlockedStillValid) {
            _pinError.value = null
            _pendingUnlock.value = PendingUnlockAction.OpenHiddenVault
        } else {
            _route.value = NoorRoute.HIDDEN_VAULT
        }
    }

    fun requestDisablePin() {
        _pinError.value = null
        _pendingUnlock.value = PendingUnlockAction.DisablePin
    }

    fun dismissUnlockDialog() {
        _pendingUnlock.value = null
        _pinError.value = null
    }

    fun verifyPinForPendingAction(enteredPin: String) {
        val settings = uiState.value.settings
        val hash = settings.lockPinHash.orEmpty()
        val salt = settings.lockPinSalt.orEmpty()
        if (AppLockHelper.verifyPin(enteredPin, salt, hash)) {
            onUnlockSucceeded()
        } else {
            _pinError.value = "رمز PIN غير صحيح، حاول مجدداً"
        }
    }

    fun onUnlockSucceeded() {
        val action = _pendingUnlock.value ?: return
        _pendingUnlock.value = null
        _pinError.value = null
        when (action) {
            is PendingUnlockAction.LaunchApp -> performLaunchApp(action.app)
            is PendingUnlockAction.OpenHiddenVault -> {
                vaultLastUnlockedMs = System.currentTimeMillis()
                _route.value = NoorRoute.HIDDEN_VAULT
            }
            is PendingUnlockAction.ToggleAppLock -> {
                viewModelScope.launch {
                    repository.setAppLocked(action.app.packageName, action.newLocked)
                    _toastMessage.tryEmit(
                        if (action.newLocked) "تم قفل ${action.app.label}" else "تم إلغاء قفل ${action.app.label}"
                    )
                }
            }
            is PendingUnlockAction.DisablePin -> {
                viewModelScope.launch {
                    repository.prefs.clearLockPin()
                    _toastMessage.tryEmit("تم إزالة رمز القفل")
                }
            }
        }
    }

    fun saveNewPin(pin: String) {
        if (pin.length < 4) return
        viewModelScope.launch {
            val salt = AppLockHelper.generateSaltHex()
            val hash = AppLockHelper.hashPin(pin, salt)
            repository.prefs.setLockPin(hash, salt)
            _toastMessage.tryEmit("تم حفظ رمز الحماية بنجاح")
        }
    }

    fun setUseDeviceCredential(enabled: Boolean) {
        viewModelScope.launch {
            repository.prefs.setUseDeviceCredential(enabled)
            _toastMessage.tryEmit(
                if (enabled) "تم تفعيل قفل الجهاز" else "تم تعطيل قفل الجهاز"
            )
        }
    }

    // ── Smart Folders ──

    fun openSmartFolder(folder: SmartFolderUi) {
        registerInteraction()
        _selectedFolderId.value = folder.entity.id
    }

    fun dismissSmartFolder() {
        _selectedFolderId.value = null
    }

    fun createSmartFolder(name: String, autoCategoryId: String?, packages: Set<String>) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val iconKey = autoCategoryId ?: "custom"
            repository.createSmartFolder(name, iconKey, autoCategoryId, packages)
            _toastMessage.tryEmit("تم إنشاء المجلد «$name»")
        }
    }

    fun updateSmartFolder(folder: SmartFolderEntity, newName: String, autoCategoryId: String?, packages: Set<String>) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.updateSmartFolder(
                folder.copy(name = newName.trim(), autoCategoryId = autoCategoryId),
                manualPackages = packages
            )
            _toastMessage.tryEmit("تم تحديث المجلد «$newName»")
        }
    }

    fun deleteSmartFolder(folderId: Int) {
        dismissSmartFolder()
        viewModelScope.launch {
            repository.deleteSmartFolder(folderId)
            _toastMessage.tryEmit("تم حذف المجلد")
        }
    }

    fun addAppToFolder(folderId: Int, app: InstalledApp) {
        viewModelScope.launch {
            repository.addAppToFolder(folderId, app.packageName)
            _toastMessage.tryEmit("أُضيف ${app.label} إلى المجلد")
        }
    }

    fun removeAppFromFolder(folderId: Int, packageName: String) {
        viewModelScope.launch {
            repository.removeAppFromFolder(folderId, packageName)
        }
    }

    // ── Existing NoorOS Core Features ──

    private fun refreshSchedulesIfNeeded(settings: NoorSettings) {
        val cal = Calendar.getInstance()
        val dateKey = String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val configKey = "${settings.cityId}|${settings.customLatitude}|${settings.customLongitude}|${settings.calculationMethod.id}"
        if (dateKey == lastComputedDateKey && configKey == lastComputedConfigKey && _todaySchedule.value != null) {
            return
        }
        lastComputedDateKey = dateKey
        lastComputedConfigKey = configKey

        viewModelScope.launch {
            val today = repository.getDaySchedule(settings, 0)
            val tomorrow = repository.getDaySchedule(settings, 1)
            _todaySchedule.value = today
            _tomorrowSchedule.value = tomorrow

            val now = System.currentTimeMillis()
            val nextEntry = today.prayers.firstOrNull { it.name.isObligatory && it.timeEpochMillis > now }
                ?: tomorrow.prayers.first { it.name == PrayerName.FAJR }
            PrayerAlarmScheduler.scheduleNextPrayer(
                context = getApplication(),
                entry = nextEntry,
                hijriDisplay = today.hijriDisplay,
                use24Hour = settings.use24HourClock
            )
            refreshHealth()
        }
    }

    private fun checkInAppAzanTrigger(nowMillis: Long, state: NoorUiState) {
        val today = state.todaySchedule ?: return
        if (_activeAzan.value != null) return

        val match = today.prayers.firstOrNull { entry ->
            entry.name.isObligatory &&
                nowMillis in entry.timeEpochMillis..(entry.timeEpochMillis + 30_000L)
        } ?: return

        val key = "${today.dateKey}:${match.name.name}"
        if (lastTriggeredPrayerKey == key) return
        lastTriggeredPrayerKey = key

        showAzanOverlay(
            AzanTriggerEvent(
                prayerName = match.name,
                prayerTimeText = PrayerTimeCalculator.formatMinutes(match.minutesFromMidnight, state.settings.use24HourClock),
                hijriDisplay = today.hijriDisplay,
                isPreview = false
            )
        )
    }

    private fun checkAutoIdleMode(nowMillis: Long, state: NoorUiState) {
        val timeoutSec = state.settings.idleTimeoutSeconds
        if (timeoutSec <= 0) return
        if (_route.value != NoorRoute.HOME) return
        if (_activeAzan.value != null) return
        if (_searchQuery.value.isNotEmpty()) return
        if (_selectedAppPackage.value != null || _selectedFolderId.value != null || _pendingUnlock.value != null) return

        val idleElapsed = nowMillis - _lastInteractionAt.value
        if (idleElapsed >= timeoutSec * 1_000L) {
            enterIdleMode()
        }
    }

    fun registerInteraction() {
        _lastInteractionAt.value = System.currentTimeMillis()
    }

    fun navigateTo(route: NoorRoute) {
        registerInteraction()
        if (route == NoorRoute.HIDDEN_VAULT) {
            requestOpenHiddenVault()
            return
        }
        if (route == NoorRoute.IDLE_DHIKR) {
            enterIdleMode()
        } else {
            _route.value = route
            if (route == NoorRoute.SETTINGS || route == NoorRoute.SYSTEM_MONITOR) {
                refreshSystemAndUsageOnResume()
            }
            if (route == NoorRoute.HOME) {
                _searchQuery.value = ""
            }
        }
    }

    fun enterIdleMode() {
        _route.value = NoorRoute.IDLE_DHIKR
        _tasbihCount.value = 0
        if (uiState.value.settings.autoPlayRadioInIdle &&
            uiState.value.radioState.status != RadioPlaybackStatus.PLAYING
        ) {
            toggleRadio()
        }
    }

    fun selectSettingsTab(tab: SettingsTab) {
        registerInteraction()
        _settingsTab.value = tab
        if (tab == SettingsTab.MEMORY) {
            refreshHealth()
        }
    }

    fun updateSearchQuery(query: String) {
        registerInteraction()
        _searchQuery.value = query
    }

    fun openDialer() {
        registerInteraction()
        if (!repository.appsRepo.openSystemDialer()) {
            _toastMessage.tryEmit("تطبيق الهاتف غير متاح على هذا الجهاز")
        }
    }

    fun openMessages() {
        registerInteraction()
        if (!repository.appsRepo.openSystemMessages()) {
            _toastMessage.tryEmit("تطبيق الرسائل غير متاح على هذا الجهاز")
        }
    }

    fun togglePinDock(app: InstalledApp) {
        registerInteraction()
        dismissAppActionsSheet()
        viewModelScope.launch {
            repository.togglePinDock(app.packageName)
            val msg = if (app.isPinnedDock) "تم إلغاء التثبيت في الشريط السفلي" else "تم التثبيت في الشريط السفلي"
            _toastMessage.tryEmit(msg)
        }
    }

    fun toggleFocusMode() {
        registerInteraction()
        viewModelScope.launch {
            val currentlyActive = uiState.value.isFocusModeActive
            val target = if (currentlyActive) FocusOverrideMode.FORCE_OFF else FocusOverrideMode.FORCE_ON
            repository.prefs.setFocusOverride(target)
            _toastMessage.tryEmit(
                if (!currentlyActive) "تم تفعيل وضع التركيز والصلاة"
                else "تم إيقاف وضع التركيز مؤقتاً"
            )
        }
    }

    fun setFocusOverride(mode: FocusOverrideMode) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setFocusOverride(mode) }
    }

    fun setThemePack(pack: NoorThemePack) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setThemePack(pack) }
    }

    fun setIconRenderMode(mode: IconRenderMode) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setIconRenderMode(mode) }
    }

    fun setUse24HourClock(enabled: Boolean) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setUse24HourClock(enabled) }
    }

    fun setShowSeconds(enabled: Boolean) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setShowSeconds(enabled) }
    }

    fun selectCity(city: CityPreset) {
        registerInteraction()
        viewModelScope.launch {
            repository.prefs.setCity(city.id, city.defaultMethod)
            _toastMessage.tryEmit("تم تحديث المواقيت إلى ${city.arabicName}")
        }
    }

    fun setCustomLocation(lat: Double, lng: Double, label: String) {
        registerInteraction()
        viewModelScope.launch {
            repository.prefs.setCustomCoordinates(lat, lng, label)
            _toastMessage.tryEmit("تم اعتماد الموقع الحالي")
        }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setCalculationMethod(method) }
    }

    fun setFocusMinutesBeforeAzan(minutes: Int) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setFocusMinutesBeforeAzan(minutes) }
    }

    fun setAzanSoundEnabled(enabled: Boolean) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setAzanSoundEnabled(enabled) }
    }

    fun setIdleTimeoutSeconds(seconds: Int) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setIdleTimeoutSeconds(seconds) }
    }

    fun setDhikrRotationSeconds(seconds: Int) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setDhikrRotationSeconds(seconds) }
    }

    fun setIdleDimLevel(level: Float) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setIdleDimLevel(level) }
    }

    fun setAutoPlayRadioInIdle(enabled: Boolean) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setAutoPlayRadioInIdle(enabled) }
    }

    fun setHideUnusedApps(hide: Boolean) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setHideUnusedApps(hide) }
    }

    fun selectDhikrCategory(category: DhikrCategory) {
        registerInteraction()
        _dhikrIndex.value = 0
        viewModelScope.launch { repository.prefs.setDhikrCategory(category) }
    }

    fun nextDhikr() {
        registerInteraction()
        val count = uiState.value.filteredDhikr.size
        if (count > 0) {
            _dhikrIndex.update { (it + 1) % count }
            _tasbihCount.value = 0
        }
    }

    fun incrementTasbih() {
        registerInteraction()
        val current = uiState.value.filteredDhikr.getOrNull(uiState.value.currentDhikrIndex)
        val nextCount = _tasbihCount.value + 1
        if (current != null && nextCount >= current.targetCount && uiState.value.filteredDhikr.size > 1) {
            _tasbihCount.value = 0
            _dhikrIndex.update { (it + 1) % uiState.value.filteredDhikr.size }
        } else {
            _tasbihCount.value = nextCount
        }
    }

    fun addCustomDhikr(text: String, category: DhikrCategory, targetCount: Int, reference: String) {
        if (text.isBlank()) return
        registerInteraction()
        viewModelScope.launch {
            repository.addCustomDhikr(text, category, targetCount, reference)
            _toastMessage.tryEmit("تمت إضافة الذكر وحفظه محلياً")
            refreshHealth()
        }
    }

    fun deleteDhikr(id: Int) {
        registerInteraction()
        viewModelScope.launch {
            repository.deleteDhikr(id)
            refreshHealth()
        }
    }

    fun resetDefaultDhikr() {
        registerInteraction()
        viewModelScope.launch {
            repository.resetDefaultDhikr()
            _toastMessage.tryEmit("تمت استعادة الأذكار الأساسية")
            refreshHealth()
        }
    }

    fun selectRadioStation(stationId: String) {
        registerInteraction()
        QuranRadioStateHolder.selectStation(stationId)
        viewModelScope.launch { repository.prefs.setSelectedStationId(stationId) }
        val status = QuranRadioStateHolder.state.value.status
        if (status == RadioPlaybackStatus.PLAYING || status == RadioPlaybackStatus.BUFFERING) {
            QuranRadioService.play(getApplication(), stationId)
        }
    }

    fun toggleRadio() {
        registerInteraction()
        val current = QuranRadioStateHolder.state.value
        val stationId = uiState.value.settings.selectedStationId
        if (current.status == RadioPlaybackStatus.PLAYING || current.status == RadioPlaybackStatus.BUFFERING) {
            QuranRadioService.stop(getApplication())
        } else {
            val station = QuranRadioStations.byId(stationId)
            QuranRadioStateHolder.selectStation(station.id)
            QuranRadioService.play(getApplication(), station.id)
        }
    }

    fun previewAzanOverlay() {
        registerInteraction()
        val state = uiState.value
        val next = state.nextPrayer
        val prayerName = next?.nextPrayer ?: PrayerName.MAGHRIB
        val timeText = if (next != null) {
            PrayerTimeCalculator.formatMinutes(next.nextPrayerMinutes, state.settings.use24HourClock)
        } else {
            "18:05"
        }
        val hijri = state.todaySchedule?.hijriDisplay
            ?: PrayerTimeCalculator.formatHijriDate(Calendar.getInstance())
        showAzanOverlay(
            AzanTriggerEvent(
                prayerName = prayerName,
                prayerTimeText = timeText,
                hijriDisplay = hijri,
                isPreview = true
            )
        )
    }

    private fun showAzanOverlay(event: AzanTriggerEvent) {
        _activeAzan.value = event
        _isAzanMuted.value = !uiState.value.settings.azanSoundEnabled
        if (uiState.value.settings.azanSoundEnabled) {
            playGentleChime()
        }
    }

    fun muteAzan() {
        _isAzanMuted.value = true
        stopGentleChime()
    }

    fun dismissAzan() {
        stopGentleChime()
        _activeAzan.value = null
        registerInteraction()
    }

    private fun playGentleChime() {
        try {
            toneGenerator?.release()
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45).apply {
                startTone(ToneGenerator.TONE_PROP_ACK, 550)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopGentleChime() {
        try {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        } catch (_: Exception) {
        } finally {
            toneGenerator = null
        }
    }

    fun refreshHealth() {
        viewModelScope.launch {
            val exact = PrayerAlarmScheduler.canScheduleExact(getApplication())
            _systemHealth.value = repository.buildSystemHealth(exactAlarmReady = exact)
        }
    }

    fun clearCaches() {
        registerInteraction()
        viewModelScope.launch {
            val freed = repository.clearCaches()
            refreshHealth()
            _toastMessage.tryEmit("تم تنظيف ذاكرة الأيقونات ($freed كيلوبايت)")
        }
    }

    fun refreshMonthlyPrayerCache() {
        registerInteraction()
        viewModelScope.launch {
            val count = repository.refreshMonthlyPrayerCache(uiState.value.settings)
            refreshHealth()
            _toastMessage.tryEmit("تم تحديث وحفظ مواقيت $count يوماً محلياً")
        }
    }

    fun showToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    fun togglePrayerLogged(prayer: PrayerName) {
        registerInteraction()
        viewModelScope.launch { repository.togglePrayerLogged(prayer) }
    }

    fun recordTasbihTap() {
        registerInteraction()
        viewModelScope.launch { repository.recordTasbihTap() }
    }

    fun saveQuickNote(content: String, existingId: Int = 0) {
        registerInteraction()
        viewModelScope.launch {
            repository.saveQuickNote(content, existingId)
            _toastMessage.tryEmit("تم حفظ المذكرة محلياً")
        }
    }

    fun deleteQuickNote(id: Int) {
        registerInteraction()
        viewModelScope.launch {
            repository.deleteQuickNote(id)
        }
    }

    fun startFocusTimer(minutes: Int, enableFocusMode: Boolean = true) {
        registerInteraction()
        val secs = minutes.coerceIn(1, 180) * 60
        _focusTimerSecondsLeft.value = secs
        _focusTimerRunning.value = true
        if (enableFocusMode && !uiState.value.isFocusModeActive) {
            focusTimerAutoEnabledFocus = true
            viewModelScope.launch { repository.prefs.setFocusOverride(FocusOverrideMode.FORCE_ON) }
        }
        _toastMessage.tryEmit("بدأت جلسة التركيز ($minutes دقيقة)")
    }

    fun stopFocusTimer() {
        registerInteraction()
        _focusTimerRunning.value = false
        _focusTimerSecondsLeft.value = 0
        if (focusTimerAutoEnabledFocus) {
            focusTimerAutoEnabledFocus = false
            viewModelScope.launch { repository.prefs.setFocusOverride(FocusOverrideMode.AUTO) }
        }
    }

    fun todayDateKey(): String = repository.todayDateKey()

    // ── v0.0.8 Extensions, Performance Profiles, Khatmah, Sunnah, SAF & MCP Bridge ──

    fun sendFileToMcp(fileName: String, content: String) {
        registerInteraction()
        _pendingMcpFile.value = fileName to content
        _route.value = NoorRoute.MCP_CLIENT
    }

    fun clearPendingMcpFile() {
        _pendingMcpFile.value = null
    }

    fun sendFileToPs4(localFile: java.io.File, asPayload: Boolean) {
        registerInteraction()
        _pendingPs4Transfer.value = PendingPs4Transfer(
            localFilePath = localFile.absolutePath,
            fileName = localFile.name,
            asPayload = asPayload
        )
        _route.value = NoorRoute.PS4_BRIDGE
    }

    fun clearPendingPs4Transfer() {
        _pendingPs4Transfer.value = null
    }

    fun setPerformanceProfile(profile: PerformanceProfile) {
        registerInteraction()
        viewModelScope.launch {
            repository.prefs.setPerformanceProfile(profile)
            _toastMessage.tryEmit("تم تفعيل ملف الأداء: ${profile.arabicName}")
        }
    }

    fun cyclePerformanceProfile() {
        val entries = PerformanceProfile.entries
        val currentIdx = entries.indexOf(uiState.value.settings.performanceProfile).coerceAtLeast(0)
        setPerformanceProfile(entries[(currentIdx + 1) % entries.size])
    }

    fun setIconShapeStyle(style: IconShapeStyle) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setIconShapeStyle(style) }
    }

    fun setShowAppLabels(show: Boolean) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setShowAppLabels(show) }
    }

    fun setGridColumns(cols: Int) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setGridColumns(cols) }
    }

    fun setVaultAutoLockMinutes(minutes: Int) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setVaultAutoLockMinutes(minutes) }
    }

    fun toggleFeature(featureId: String, enabled: Boolean) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.toggleFeature(featureId, enabled) }
    }

    fun setEnabledFeatures(ids: Set<String>) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setEnabledFeatures(ids) }
    }

    fun addKhatmahPages(delta: Int) {
        registerInteraction()
        viewModelScope.launch {
            val before = uiState.value.settings.khatmahPagesRead
            repository.prefs.addKhatmahPages(delta)
            if (before < 604 && before + delta >= 604) {
                _toastMessage.tryEmit("مبارك! أتممت ختمة القرآن الكريم")
            }
        }
    }

    fun resetKhatmahCycle() {
        registerInteraction()
        viewModelScope.launch {
            repository.prefs.resetKhatmahCycle()
            _toastMessage.tryEmit("بدأت ختمة جديدة، تقبّل الله")
        }
    }

    fun setKhatmahGoalDays(days: Int) {
        registerInteraction()
        viewModelScope.launch { repository.prefs.setKhatmahGoalDays(days) }
    }

    fun toggleSunnahBit(bitIndex: Int) {
        registerInteraction()
        val key = todayDateKey()
        viewModelScope.launch { repository.prefs.toggleSunnahBit(key, bitIndex) }
    }

    fun pushRecentSearch(item: String) {
        viewModelScope.launch { repository.prefs.pushRecentSearch(item) }
    }

    fun addSafTreeUri(uriString: String) {
        viewModelScope.launch { repository.prefs.addSafTreeUri(uriString) }
    }

    fun removeSafTreeUri(uriString: String) {
        viewModelScope.launch { repository.prefs.removeSafTreeUri(uriString) }
    }

    fun computeLast7DaysLogs(logs: List<PrayerLogEntity>): List<Pair<String, Int>> {
        val byKey = logs.associateBy { it.dateKey }
        val dayShort = arrayOf("", "ح", "ن", "ث", "ر", "خ", "ج", "س")
        val result = mutableListOf<Pair<String, Int>>()
        for (offset in 6 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = String.format(
                Locale.US,
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            val label = dayShort[cal.get(Calendar.DAY_OF_WEEK)]
            result.add(label to (byKey[key]?.completedCount ?: 0))
        }
        return result
    }

    fun computeStreakDays(logs: List<PrayerLogEntity>): Int {
        val byKey = logs.associateBy { it.dateKey }
        var streak = 0
        for (offset in 0 until 30) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = String.format(
                Locale.US,
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            val log = byKey[key]
            val activeDay = (log?.completedCount ?: 0) >= 3 || (log?.tasbihTotal ?: 0) >= 33
            if (activeDay) {
                streak++
            } else if (offset > 0) {
                break
            }
        }
        return streak
    }

    private fun buildClockDisplay(nowMillis: Long, use24Hour: Boolean): ClockDisplay {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        val timeText = if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", hour24, minute)
        } else {
            val h12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            String.format(Locale.US, "%02d:%02d", h12, minute)
        }
        val period = if (use24Hour) "" else if (hour24 < 12) "ص" else "م"
        return ClockDisplay(
            timeText = timeText,
            secondsText = String.format(Locale.US, "%02d", second),
            periodText = period,
            dayPhaseHour = hour24
        )
    }

    private fun sortApps(apps: List<InstalledApp>, sortMode: AppSortMode, currentHour: Int): List<InstalledApp> {
        val now = System.currentTimeMillis()
        return when (sortMode) {
            AppSortMode.ALPHABETICAL -> apps.sortedBy { it.label.lowercase() }
            AppSortMode.RECENTLY_INSTALLED -> apps.sortedByDescending { it.firstInstallTime }
            AppSortMode.MOST_USED_TODAY -> apps.sortedWith(
                compareByDescending<InstalledApp> { it.systemUsageTodayMs }
                    .thenByDescending { it.launchCount }
                    .thenByDescending { it.systemLastUsedMs }
                    .thenBy { it.label.lowercase() }
            )
            AppSortMode.SMART_TIME -> apps.sortedWith(
                compareByDescending<InstalledApp> { it.isPinnedDock }
                    .thenByDescending { app ->
                        val officialTodayMinutes = (app.systemUsageTodayMs / 60_000.0).coerceAtMost(120.0)
                        val officialWeekBoost = (app.systemUsageWeekMs / 600_000.0).coerceAtMost(40.0)
                        val timeBoost = when (currentHour) {
                            in 5..11 -> app.morningCount * 4.0 +
                                if (app.category == AppCategory.WORK || app.category == AppCategory.RELIGION) 6.0 else 0.0
                            in 12..17 -> app.afternoonCount * 4.0 +
                                if (app.category == AppCategory.ESSENTIAL || app.category == AppCategory.MAPS) 5.0 else 0.0
                            else -> app.eveningCount * 4.0 +
                                if (app.category == AppCategory.RELIGION || app.category == AppCategory.SOCIAL || app.category == AppCategory.GAMES) 4.0 else 0.0
                        }
                        val recency = maxOf(app.lastLaunchedAt, app.systemLastUsedMs)
                        val recencyBoost = if (recency > 0 && now - recency < 86_400_000L) 6.0 else 0.0
                        officialTodayMinutes * 1.2 + officialWeekBoost + app.launchCount * 3.0 + timeBoost + recencyBoost +
                            if (app.category.isEssentialInFocus) 2.5 else 0.0
                    }
                    .thenBy { it.label.lowercase() }
            )
        }
    }

    private fun selectDockApps(available: List<InstalledApp>, currentHour: Int): List<InstalledApp> {
        val sorted = sortApps(available, AppSortMode.SMART_TIME, currentHour)
        val pinned = sorted.filter { it.isPinnedDock }
        val others = sorted.filterNot { it.isPinnedDock }
        return (pinned + others).take(4)
    }

    override fun onCleared() {
        repository.appsRepo.unregisterPackageChangeReceiver(packageReceiver)
        stopGentleChime()
        super.onCleared()
    }

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
    private data class Tuple5<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val noorApp = app as NoorOsApp
            return NoorViewModel(app, noorApp.repository) as T
        }
    }
}
