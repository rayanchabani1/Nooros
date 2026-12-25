package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.SmartFolderEntity
import com.example.prayer.AzanEventBus
import com.example.prayer.AzanTriggerEvent
import com.example.prayer.PrayerAlarmScheduler
import com.example.prayer.PrayerName
import com.example.prayer.PrayerTimeCalculator
import com.example.security.AppLockHelper
import com.example.tools.FeatureCatalog
import com.example.ui.NoorRoute
import com.example.ui.NoorViewModel
import com.example.ui.PendingUnlockAction
import com.example.ui.components.PinLockDialog
import com.example.ui.screens.AppActionsSheet
import com.example.ui.screens.AzanOverlay
import com.example.ui.screens.ExtensionsHubScreen
import com.example.ui.screens.FileManagerScreen
import com.example.ui.screens.HiddenVaultScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IdleDhikrScreen
import com.example.ui.screens.McpClientScreen
import com.example.data.prefs.PerformanceProfile
import com.example.ui.screens.NoorHubScreen
import com.example.ui.screens.Ps4BridgeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartFolderEditorDialog
import com.example.ui.screens.SmartFolderViewSheet
import com.example.ui.screens.SystemMonitorScreen
import com.example.ui.screens.SystemSettingsHubScreen
import com.example.ui.screens.VisualRootEngineScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NoorVisualConfig
import kotlinx.coroutines.launch
import java.util.Calendar

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        handleIncomingAzanIntent(intent)

        setContent {
            val viewModel: NoorViewModel = viewModel(factory = NoorViewModel.Factory(application))
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val appsRepo = (application as NoorOsApp).repository.appsRepo

            val profile = state.settings.performanceProfile
            val visualConfig = remember(
                profile,
                state.settings.enabledFeatureIds
            ) {
                NoorVisualConfig(
                    softGlassEnabled = state.settings.isFeatureEnabled(FeatureCatalog.SOFT_GLASS_GLOW),
                    glowIntensity = profile.glowIntensity,
                    animationsEnabled = profile.animationsEnabled,
                    nightDimOverlay = state.settings.isFeatureEnabled(FeatureCatalog.REDUCED_NIGHT_GLOW)
                )
            }

            MyApplicationTheme(
                themePack = state.settings.themePack,
                visualConfig = visualConfig
            ) {
                NoorOsRoot(
                    viewModel = viewModel,
                    appsRepo = appsRepo
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingAzanIntent(intent)
    }

    private fun handleIncomingAzanIntent(intent: Intent?) {
        val prayerKey = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: return
        val prayerName = PrayerName.entries.firstOrNull { it.name == prayerKey } ?: return
        val timeText = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME).orEmpty()
        val hijri = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_HIJRI_DATE)
            ?: PrayerTimeCalculator.formatHijriDate(Calendar.getInstance())
        AzanEventBus.emit(
            AzanTriggerEvent(
                prayerName = prayerName,
                prayerTimeText = timeText,
                hijriDisplay = hijri,
                isPreview = false
            )
        )
        intent.removeExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME)
    }
}

@Composable
private fun NoorOsRoot(
    viewModel: NoorViewModel,
    appsRepo: com.example.launcher.InstalledAppsRepository
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<Pair<SmartFolderEntity, Set<String>>?>(null) }

    // Refresh real telemetry & UsageStats whenever returning to the launcher (e.g. from Settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemAndUsageOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Real device screen lock credential launcher
    val deviceCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onUnlockSucceeded()
        }
    }

    // Graceful notification permission request on Android 13+ for prayer alerts & radio controls
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Gracefully continue either way */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(pass = PointerEventPass.Initial)
                        viewModel.registerInteraction()
                    }
                }
            }
    ) {
        val recentLogs by viewModel.recentPrayerLogs.collectAsStateWithLifecycle()
        val lifetimeTasbih by viewModel.lifetimeTasbihCount.collectAsStateWithLifecycle()
        val quickNotes by viewModel.quickNotes.collectAsStateWithLifecycle()
        val focusTimerSecondsLeft by viewModel.focusTimerSecondsLeft.collectAsStateWithLifecycle()
        val focusTimerRunning by viewModel.focusTimerRunning.collectAsStateWithLifecycle()
        val pendingMcpFile by viewModel.pendingMcpFile.collectAsStateWithLifecycle()
        val pendingPs4Transfer by viewModel.pendingPs4Transfer.collectAsStateWithLifecycle()
        val ps4Jobs by viewModel.ps4Queue.jobs.collectAsStateWithLifecycle()
        val todayKey = viewModel.todayDateKey()
        val todayPrayerLog = remember(recentLogs, todayKey) {
            recentLogs.firstOrNull { it.dateKey == todayKey }
                ?: com.example.data.local.PrayerLogEntity(dateKey = todayKey)
        }
        val last7Days = remember(recentLogs) { viewModel.computeLast7DaysLogs(recentLogs) }
        val streakDays = remember(recentLogs) { viewModel.computeStreakDays(recentLogs) }

        Crossfade(
            targetState = state.route,
            animationSpec = tween(220),
            label = "noor_route_crossfade"
        ) { route ->
            when (route) {
                NoorRoute.HOME -> HomeScreen(
                    state = state,
                    todayPrayerLog = todayPrayerLog,
                    last7DaysLogs = last7Days,
                    streakDays = streakDays,
                    lifetimeTasbih = lifetimeTasbih,
                    quickNotes = quickNotes,
                    focusTimerSecondsLeft = focusTimerSecondsLeft,
                    focusTimerRunning = focusTimerRunning,
                    onStartFocusTimer = { mins -> viewModel.startFocusTimer(mins) },
                    onStopFocusTimer = viewModel::stopFocusTimer,
                    onSaveNote = viewModel::saveQuickNote,
                    onDeleteNote = viewModel::deleteQuickNote,
                    appsRepo = appsRepo,
                    onSearchChange = viewModel::updateSearchQuery,
                    onSortChange = viewModel::setAppSortMode,
                    onRefresh = { viewModel.refreshAll(silent = false) },
                    onNavigate = viewModel::navigateTo,
                    onLaunchApp = viewModel::requestLaunchApp,
                    onLongPressApp = viewModel::openAppActionsSheet,
                    onOpenFolder = viewModel::openSmartFolder,
                    onCreateFolderClick = { showCreateFolderDialog = true },
                    onOpenDialer = viewModel::openDialer,
                    onOpenMessages = viewModel::openMessages,
                    onToggleFocus = viewModel::toggleFocusMode,
                    onToggleRadio = viewModel::toggleRadio,
                    onPreviewAzan = viewModel::previewAzanOverlay,
                    onTogglePrayer = viewModel::togglePrayerLogged,
                    onTasbihTap = viewModel::recordTasbihTap,
                    onAddKhatmahPages = viewModel::addKhatmahPages,
                    onResetKhatmahCycle = viewModel::resetKhatmahCycle,
                    onSelectKhatmahGoalDays = viewModel::setKhatmahGoalDays,
                    onToggleSunnahBit = viewModel::toggleSunnahBit,
                    todayDateKey = todayKey,
                    onSelectPerformanceProfile = viewModel::setPerformanceProfile,
                    onCyclePerformanceProfile = viewModel::cyclePerformanceProfile,
                    onPushRecentSearch = viewModel::pushRecentSearch,
                    ps4Jobs = ps4Jobs,
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )

                NoorRoute.SYSTEM_MONITOR -> SystemMonitorScreen(
                    state = state,
                    appsRepo = appsRepo,
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onRefresh = { viewModel.refreshAll(silent = false) },
                    onSetWeekly = viewModel::setMonitorWeekly,
                    onOpenUsageAccess = viewModel::openUsageAccessSettings
                )

                NoorRoute.SYSTEM_SETTINGS_HUB -> SystemSettingsHubScreen(
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )

                NoorRoute.VISUAL_ROOT_ENGINE -> VisualRootEngineScreen(
                    activeThemePack = state.settings.themePack,
                    onSelectTheme = viewModel::setThemePack,
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )

                NoorRoute.FILE_MANAGER -> FileManagerScreen(
                    safTreeUris = state.settings.safTreeUris,
                    onAddSafTreeUri = viewModel::addSafTreeUri,
                    onRemoveSafTreeUri = viewModel::removeSafTreeUri,
                    onSendTextToMcp = { fileName, content ->
                        viewModel.sendFileToMcp(fileName, content)
                    },
                    onSendFileToPs4 = { file, asPayload ->
                        viewModel.sendFileToPs4(file, asPayload)
                    },
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )

                NoorRoute.MCP_CLIENT -> McpClientScreen(
                    pendingSharedFile = pendingMcpFile,
                    onClearPendingSharedFile = viewModel::clearPendingMcpFile,
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )

                NoorRoute.PS4_BRIDGE -> Ps4BridgeScreen(
                    queueController = viewModel.ps4Queue,
                    pendingTransfer = pendingPs4Transfer,
                    onClearPendingTransfer = viewModel::clearPendingPs4Transfer,
                    onOpenNoorHub = { viewModel.navigateTo(NoorRoute.NOORHUB) },
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )

                NoorRoute.NOORHUB -> NoorHubScreen(
                    queueController = viewModel.ps4Queue,
                    animationsEnabled = state.settings.performanceProfile != PerformanceProfile.OLED_SAVER,
                    onOpenFullPs4Bridge = { viewModel.navigateTo(NoorRoute.PS4_BRIDGE) },
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )

                NoorRoute.EXTENSIONS_HUB -> ExtensionsHubScreen(
                    enabledFeatureIds = state.settings.enabledFeatureIds,
                    onToggleFeature = viewModel::toggleFeature,
                    onSetEnabledFeatures = viewModel::setEnabledFeatures,
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )

                NoorRoute.HIDDEN_VAULT -> HiddenVaultScreen(
                    state = state,
                    appsRepo = appsRepo,
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onLaunchApp = viewModel::requestLaunchApp,
                    onUnhideApp = { app -> viewModel.setAppHidden(app, hidden = false) },
                    onUnlockApp = viewModel::requestToggleAppLock,
                    onSavePin = viewModel::saveNewPin,
                    onRequestDisablePin = viewModel::requestDisablePin,
                    onToggleDeviceCredential = viewModel::setUseDeviceCredential
                )

                NoorRoute.SETTINGS -> SettingsScreen(
                    state = state,
                    appsRepo = appsRepo,
                    onBack = { viewModel.navigateTo(NoorRoute.HOME) },
                    onSelectTab = viewModel::selectSettingsTab,
                    onSelectTheme = viewModel::setThemePack,
                    onSelectIconMode = viewModel::setIconRenderMode,
                    onSelectIconShape = viewModel::setIconShapeStyle,
                    onSelectPerformanceProfile = viewModel::setPerformanceProfile,
                    onSetGridColumns = viewModel::setGridColumns,
                    onSetShowAppLabels = viewModel::setShowAppLabels,
                    onSetVaultAutoLockMinutes = viewModel::setVaultAutoLockMinutes,
                    onSet24Hour = viewModel::setUse24HourClock,
                    onSetShowSeconds = viewModel::setShowSeconds,
                    onSetHideUnused = viewModel::setHideUnusedApps,
                    onSelectCity = viewModel::selectCity,
                    onSetCustomLocation = viewModel::setCustomLocation,
                    onSelectMethod = viewModel::setCalculationMethod,
                    onSetFocusOverride = viewModel::setFocusOverride,
                    onSetFocusMinutes = viewModel::setFocusMinutesBeforeAzan,
                    onSetAzanSound = viewModel::setAzanSoundEnabled,
                    onPreviewAzan = viewModel::previewAzanOverlay,
                    onSetIdleTimeout = viewModel::setIdleTimeoutSeconds,
                    onSetDhikrInterval = viewModel::setDhikrRotationSeconds,
                    onSetIdleDim = viewModel::setIdleDimLevel,
                    onSetAutoRadioIdle = viewModel::setAutoPlayRadioInIdle,
                    onEnterIdleNow = { viewModel.navigateTo(NoorRoute.IDLE_DHIKR) },
                    onSelectRadioStation = viewModel::selectRadioStation,
                    onSelectDhikrCategory = viewModel::selectDhikrCategory,
                    onAddDhikr = viewModel::addCustomDhikr,
                    onDeleteDhikr = viewModel::deleteDhikr,
                    onResetDhikr = viewModel::resetDefaultDhikr,
                    onClearCaches = viewModel::clearCaches,
                    onRefreshMonthlyPrayers = viewModel::refreshMonthlyPrayerCache,
                    onOpenVault = { viewModel.navigateTo(NoorRoute.HIDDEN_VAULT) },
                    onOpenMonitor = { viewModel.navigateTo(NoorRoute.SYSTEM_MONITOR) },
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )

                NoorRoute.IDLE_DHIKR -> IdleDhikrScreen(
                    state = state,
                    onExit = { viewModel.navigateTo(NoorRoute.HOME) },
                    onIncrementTasbih = viewModel::incrementTasbih,
                    onNextDhikr = viewModel::nextDhikr,
                    onToggleRadio = viewModel::toggleRadio,
                    onSelectStation = viewModel::selectRadioStation
                )
            }
        }

        // Long-press real App Actions Bottom Sheet (shortcuts, metadata, folder, hide, lock, info, uninstall)
        val sheetApp = state.selectedAppForSheet
        if (sheetApp != null) {
            AppActionsSheet(
                app = sheetApp,
                shortcuts = state.selectedAppShortcuts,
                folders = state.smartFolders,
                iconMode = state.settings.iconRenderMode,
                appsRepo = appsRepo,
                onDismiss = viewModel::dismissAppActionsSheet,
                onLaunchShortcut = viewModel::launchShortcut,
                onTogglePinDock = { viewModel.togglePinDock(sheetApp) },
                onToggleHide = { viewModel.setAppHidden(sheetApp, !sheetApp.isHidden) },
                onToggleLock = { viewModel.requestToggleAppLock(sheetApp) },
                onAddToFolder = { folderId -> viewModel.addAppToFolder(folderId, sheetApp) },
                onOpenAppInfo = { viewModel.openAppInfo(sheetApp.packageName) },
                onUninstall = { viewModel.uninstallApp(sheetApp.packageName) }
            )
        }

        // Smart Folder Viewer Bottom Sheet
        val openFolder = state.selectedFolderForSheet
        if (openFolder != null) {
            SmartFolderViewSheet(
                folder = openFolder,
                iconMode = state.settings.iconRenderMode,
                appsRepo = appsRepo,
                onDismiss = viewModel::dismissSmartFolder,
                onLaunchApp = viewModel::requestLaunchApp,
                onLongPressApp = viewModel::openAppActionsSheet,
                onEditFolder = {
                    val pkgSet = openFolder.apps.map { it.packageName }.toSet()
                    editingFolder = openFolder.entity to pkgSet
                    viewModel.dismissSmartFolder()
                },
                onDeleteFolder = { viewModel.deleteSmartFolder(openFolder.entity.id) }
            )
        }

        // Smart Folder Creator Dialog
        if (showCreateFolderDialog) {
            SmartFolderEditorDialog(
                allApps = state.allApps.filterNot { it.isHidden },
                iconMode = state.settings.iconRenderMode,
                appsRepo = appsRepo,
                isEditing = false,
                onDismiss = { showCreateFolderDialog = false },
                onSave = { name, autoCatId, pkgs ->
                    viewModel.createSmartFolder(name, autoCatId, pkgs)
                    showCreateFolderDialog = false
                }
            )
        }

        // Smart Folder Editor Dialog
        val editTarget = editingFolder
        if (editTarget != null) {
            SmartFolderEditorDialog(
                initialName = editTarget.first.name,
                initialAutoCategoryId = editTarget.first.autoCategoryId,
                initialSelectedPackages = editTarget.second,
                allApps = state.allApps.filterNot { it.isHidden },
                iconMode = state.settings.iconRenderMode,
                appsRepo = appsRepo,
                isEditing = true,
                onDismiss = { editingFolder = null },
                onSave = { name, autoCatId, pkgs ->
                    viewModel.updateSmartFolder(editTarget.first, name, autoCatId, pkgs)
                    editingFolder = null
                }
            )
        }

        // Real App Lock Verification Dialog (salted SHA-256 PIN or Android device lock)
        val pendingUnlock = state.pendingUnlockAction
        if (pendingUnlock != null) {
            val unlockTitle = when (pendingUnlock) {
                is PendingUnlockAction.LaunchApp -> "تطبيق مقفل: ${pendingUnlock.app.label}"
                is PendingUnlockAction.OpenHiddenVault -> "فتح خزينة الخصوصية"
                is PendingUnlockAction.ToggleAppLock -> "تأكيد إلغاء القفل"
                is PendingUnlockAction.DisablePin -> "تأكيد إزالة رمز الحماية"
            }
            val canUseDeviceCred = state.settings.useDeviceCredential && AppLockHelper.isDeviceLockAvailable(context)
            PinLockDialog(
                title = unlockTitle,
                subtitle = "أدخل رمز PIN للمتابعة",
                errorMessage = state.pinError,
                showDeviceCredentialButton = canUseDeviceCred,
                onDeviceCredentialClick = {
                    val intent = AppLockHelper.createDeviceCredentialIntent(
                        context = context,
                        title = unlockTitle,
                        subtitle = "التحقق عبر قفل الجهاز"
                    )
                    if (intent != null) {
                        deviceCredentialLauncher.launch(intent)
                    }
                },
                onSubmit = viewModel::verifyPinForPendingAction,
                onDismiss = viewModel::dismissUnlockDialog
            )
        }

        // Serene Automatic Azan Overlay floating over everything
        AnimatedVisibility(
            visible = state.activeAzan != null,
            enter = fadeIn(tween(420)),
            exit = fadeOut(tween(300))
        ) {
            val event = state.activeAzan
            if (event != null) {
                AzanOverlay(
                    event = event,
                    isMuted = state.isAzanMuted,
                    onMute = viewModel::muteAzan,
                    onDismiss = viewModel::dismissAzan
                )
            }
        }

        // Subtle OLED snackbar host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
