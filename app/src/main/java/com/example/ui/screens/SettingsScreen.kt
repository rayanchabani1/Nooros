package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.DhikrCategory
import com.example.data.prefs.FocusOverrideMode
import com.example.data.prefs.IconRenderMode
import com.example.data.prefs.IconShapeStyle
import com.example.data.prefs.PerformanceProfile
import com.example.launcher.InstalledAppsRepository
import com.example.prayer.CalculationMethod
import com.example.prayer.CityPreset
import com.example.prayer.PrayerCities
import com.example.radio.QuranRadioStations
import com.example.ui.NoorUiState
import com.example.ui.SettingsTab
import com.example.ui.components.OledCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.NoorThemePack

@Composable
fun SettingsScreen(
    state: NoorUiState,
    appsRepo: InstalledAppsRepository,
    onBack: () -> Unit,
    onSelectTab: (SettingsTab) -> Unit,
    onSelectTheme: (NoorThemePack) -> Unit,
    onSelectIconMode: (IconRenderMode) -> Unit,
    onSelectIconShape: (IconShapeStyle) -> Unit,
    onSelectPerformanceProfile: (PerformanceProfile) -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onSetShowAppLabels: (Boolean) -> Unit,
    onSetVaultAutoLockMinutes: (Int) -> Unit,
    onSet24Hour: (Boolean) -> Unit,
    onSetShowSeconds: (Boolean) -> Unit,
    onSetHideUnused: (Boolean) -> Unit,
    onSelectCity: (CityPreset) -> Unit,
    onSetCustomLocation: (Double, Double, String) -> Unit,
    onSelectMethod: (CalculationMethod) -> Unit,
    onSetFocusOverride: (FocusOverrideMode) -> Unit,
    onSetFocusMinutes: (Int) -> Unit,
    onSetAzanSound: (Boolean) -> Unit,
    onPreviewAzan: () -> Unit,
    onSetIdleTimeout: (Int) -> Unit,
    onSetDhikrInterval: (Int) -> Unit,
    onSetIdleDim: (Float) -> Unit,
    onSetAutoRadioIdle: (Boolean) -> Unit,
    onEnterIdleNow: () -> Unit,
    onSelectRadioStation: (String) -> Unit,
    onSelectDhikrCategory: (DhikrCategory) -> Unit,
    onAddDhikr: (String, DhikrCategory, Int, String) -> Unit,
    onDeleteDhikr: (Int) -> Unit,
    onResetDhikr: () -> Unit,
    onClearCaches: () -> Unit,
    onRefreshMonthlyPrayers: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenMonitor: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    var showAddDhikrDialog by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchLastKnownLocation(context, onSetCustomLocation, onNotify)
        } else {
            onNotify("لم يتم منح إذن الموقع. يمكنك اختيار المدينة يدوياً.")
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
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.content_desc_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "تحكم هادئ وسريع · طابع SH7",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // SH7-inspired clean tab bar (scrollable for any screen width)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsTab.entries.forEach { tab ->
                    StatusPill(
                        label = tab.arabicTitle,
                        active = state.settingsTab == tab,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.testTag("settings_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tab Content
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state.settingsTab) {
                    SettingsTab.APPEARANCE -> {
                        item {
                            SectionHeader(
                                title = "20 شكلاً ومظهراً نقياً (OLED)",
                                subtitle = "تبديل فوري من الإعدادات بدون خلفيات ثقيلة لتوفير البطارية"
                            )
                        }
                        items(NoorThemePack.entries.chunked(2)) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { pack ->
                                    val selected = state.settings.themePack == pack
                                    OledCard(
                                        highlighted = selected,
                                        onClick = { onSelectTheme(pack) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_pack_${pack.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(pack.swatchPrimary)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(pack.swatchContainer)
                                                    )
                                                }
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.CheckCircle,
                                                        contentDescription = "مفعّل",
                                                        tint = pack.swatchPrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = pack.arabicName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = pack.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            SectionHeader(
                                title = "طريقة عرض الأيقونات",
                                subtitle = "تحكم مباشر في سرعة اللانشر واستهلاك الذاكرة"
                            )
                        }
                        items(IconRenderMode.entries) { mode ->
                            val selected = state.settings.iconRenderMode == mode
                            OledCard(
                                highlighted = selected,
                                onClick = { onSelectIconMode(mode) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.arabicName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = mode.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "مفعّل",
                                            tint = primary
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SettingsSwitchRow(
                                        title = "نظام 24 ساعة",
                                        subtitle = "عرض الساعة بنمط 00:00 – 23:59",
                                        checked = state.settings.use24HourClock,
                                        onCheckedChange = onSet24Hour
                                    )
                                    SettingsSwitchRow(
                                        title = "إظهار الثواني",
                                        subtitle = "عداد ثوانٍ رقمي دقيق على الشاشة الرئيسية",
                                        checked = state.settings.showSeconds,
                                        onCheckedChange = onSetShowSeconds
                                    )
                                    SettingsSwitchRow(
                                        title = "طي التطبيقات غير المستخدمة",
                                        subtitle = "تنظيف الدرج الذكي وإخفاء التطبيقات المهملة",
                                        checked = state.settings.hideUnusedApps,
                                        onCheckedChange = onSetHideUnused
                                    )
                                    SettingsSwitchRow(
                                        title = "إظهار أسماء التطبيقات",
                                        subtitle = "إخفاء التسميات يمنحك شاشة OLED أكثر هدوءاً",
                                        checked = state.settings.showAppLabels,
                                        onCheckedChange = onSetShowAppLabels
                                    )
                                }
                            }
                        }

                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("ملف الأداء الذكي", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PerformanceProfile.entries.forEach { profile ->
                                            StatusPill(
                                                label = profile.arabicName,
                                                active = state.settings.performanceProfile == profile,
                                                onClick = { onSelectPerformanceProfile(profile) }
                                            )
                                        }
                                    }
                                    Text("شكل الأيقونات", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IconShapeStyle.entries.forEach { style ->
                                            StatusPill(
                                                label = style.arabicLabel,
                                                active = state.settings.iconShapeStyle == style,
                                                onClick = { onSelectIconShape(style) }
                                            )
                                        }
                                    }
                                    Text("أعمدة شبكة التطبيقات", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(4, 5).forEach { cols ->
                                            StatusPill(
                                                label = "$cols أعمدة",
                                                active = state.settings.gridColumns == cols,
                                                onClick = { onSetGridColumns(cols) }
                                            )
                                        }
                                    }
                                    Text("القفل التلقائي للخزينة", style = MaterialTheme.typography.titleSmall)
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(0 to "فوري", 2 to "دقيقتان", 5 to "5 د", 15 to "15 د").forEach { (mins, label) ->
                                            StatusPill(
                                                label = label,
                                                active = state.settings.vaultAutoLockMinutes == mins,
                                                onClick = { onSetVaultAutoLockMinutes(mins) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsTab.PRAYERS -> {
                        item {
                            OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "تحديد الموقع تلقائياً (GPS)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "الموقع الحالي: ${state.locationName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                fetchLastKnownLocation(context, onSetCustomLocation, onNotify)
                                            } else {
                                                locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                            }
                                        },
                                        modifier = Modifier.testTag("settings_gps_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.MyLocation,
                                            contentDescription = "تحديد الموقع",
                                            tint = primary
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            SectionHeader(title = "المدن الجاهزة", subtitle = "حساب فلكي دقيق دون الحاجة للإنترنت")
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PrayerCities.presets.forEach { city ->
                                    val selected = state.settings.customLatitude == null && state.settings.cityId == city.id
                                    StatusPill(
                                        label = city.arabicName,
                                        active = selected,
                                        onClick = { onSelectCity(city) }
                                    )
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            SectionHeader(title = "طريقة الحساب المعتمدة")
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CalculationMethod.entries.forEach { method ->
                                    StatusPill(
                                        label = method.arabicName,
                                        active = state.settings.calculationMethod == method,
                                        onClick = { onSelectMethod(method) }
                                    )
                                }
                            }
                        }

                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "وضع التركيز والصلاة",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatusPill(
                                            label = "تلقائي قبل الأذان",
                                            active = state.settings.focusOverride == FocusOverrideMode.AUTO,
                                            onClick = { onSetFocusOverride(FocusOverrideMode.AUTO) }
                                        )
                                        StatusPill(
                                            label = "مفعّل دائماً",
                                            active = state.settings.focusOverride == FocusOverrideMode.FORCE_ON,
                                            onClick = { onSetFocusOverride(FocusOverrideMode.FORCE_ON) }
                                        )
                                        StatusPill(
                                            label = "معطّل",
                                            active = state.settings.focusOverride == FocusOverrideMode.FORCE_OFF,
                                            onClick = { onSetFocusOverride(FocusOverrideMode.FORCE_OFF) }
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = "التفعيل قبل الأذان بـ ${state.settings.focusMinutesBeforeAzan} دقيقة",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Slider(
                                            value = state.settings.focusMinutesBeforeAzan.toFloat(),
                                            onValueChange = { onSetFocusMinutes(it.toInt()) },
                                            valueRange = 5f..30f,
                                            steps = 4,
                                            colors = SliderDefaults.colors(
                                                thumbColor = primary,
                                                activeTrackColor = primary
                                            )
                                        )
                                    }

                                    SettingsSwitchRow(
                                        title = "نغمة تنبيه هادئة عند الأذان",
                                        subtitle = "مع زر كتم سريع داخل نافذة الأذان",
                                        checked = state.settings.azanSoundEnabled,
                                        onCheckedChange = onSetAzanSound
                                    )

                                    OutlinedButton(
                                        onClick = onPreviewAzan,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("settings_preview_azan_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.NotificationsActive,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("معاينة تراكب الأذان الآن")
                                    }
                                }
                            }
                        }
                    }

                    SettingsTab.IDLE -> {
                        item {
                            OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "وضع السكون (Idle Dhikr)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "أذكار متدرجة هادئة مع إذاعة القرآن",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = onEnterIdleNow,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("settings_enter_idle_button")
                                    ) {
                                        Icon(Icons.Outlined.NightsStay, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تشغيل")
                                    }
                                }
                            }
                        }

                        item {
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "الدخول التلقائي بعد خمول",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val timeoutOptions = listOf(15 to "15 ث", 30 to "30 ث", 45 to "45 ث", 60 to "دقيقة", 120 to "دقيقتان", 0 to "معطّل")
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        timeoutOptions.forEach { (sec, label) ->
                                            StatusPill(
                                                label = label,
                                                active = state.settings.idleTimeoutSeconds == sec,
                                                onClick = { onSetIdleTimeout(sec) }
                                            )
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = "تبديل الأذكار كل ${state.settings.dhikrRotationSeconds} ثوانٍ",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Slider(
                                            value = state.settings.dhikrRotationSeconds.toFloat(),
                                            onValueChange = { onSetDhikrInterval(it.toInt()) },
                                            valueRange = 5f..30f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = primary,
                                                activeTrackColor = primary
                                            )
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = "سطوع شاشة السكون (${(state.settings.idleDimLevel * 100).toInt()}%)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Slider(
                                            value = state.settings.idleDimLevel,
                                            onValueChange = onSetIdleDim,
                                            valueRange = 0.35f..1.0f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = primary,
                                                activeTrackColor = primary
                                            )
                                        )
                                    }

                                    SettingsSwitchRow(
                                        title = "تشغيل إذاعة القرآن تلقائياً بالسكون",
                                        subtitle = "بث مباشر مستقر ومضبوط للبطارية",
                                        checked = state.settings.autoPlayRadioInIdle,
                                        onCheckedChange = onSetAutoRadioIdle
                                    )
                                }
                            }
                        }

                        item {
                            SectionHeader(title = "محطات إذاعة القرآن الكريم", subtitle = "بث مباشر مشفّر HTTPS")
                        }
                        items(QuranRadioStations.stations) { station ->
                            val selected = state.settings.selectedStationId == station.id
                            OledCard(
                                highlighted = selected,
                                onClick = { onSelectRadioStation(station.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = station.arabicName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = station.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = "مختارة", tint = primary)
                                    }
                                }
                            }
                        }
                    }

                    SettingsTab.DHIKR -> {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DhikrCategory.entries.forEach { cat ->
                                    StatusPill(
                                        label = cat.arabicLabel,
                                        active = state.settings.dhikrCategory == cat,
                                        onClick = { onSelectDhikrCategory(cat) }
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showAddDhikrDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dhikr_add_button")
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إضافة ذكر")
                                }
                                OutlinedButton(
                                    onClick = onResetDhikr,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("dhikr_reset_button")
                                ) {
                                    Icon(Icons.Outlined.Restore, contentDescription = "استعادة الأساسية", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("استعادة")
                                }
                            }
                        }

                        items(state.filteredDhikr, key = { it.id }) { item ->
                            OledCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${item.reference} · العدد: ${item.targetCount}" +
                                                if (item.isCustom) " · مخصص" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (item.isCustom) primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (item.isCustom) {
                                        IconButton(onClick = { onDeleteDhikr(item.id) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "حذف الذكر",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsTab.MEMORY -> {
                        val health = state.systemHealth
                        item {
                            OledCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Memory, contentDescription = null, tint = primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "مؤشر صحة وخفّة النظام",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    val usedMb = health?.usedAppRamMb ?: 0L
                                    val maxMb = (health?.maxAppRamMb ?: 128L).coerceAtLeast(1L)
                                    val ramRatio = (usedMb.toFloat() / maxMb.toFloat()).coerceIn(0f, 1f)

                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("ذاكرة اللانشر النشطة", style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                "$usedMb / $maxMb MB",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { ramRatio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape),
                                            color = primary,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    }

                                    HealthMetricRow("الذاكرة المتاحة بالجهاز", "${health?.deviceFreeRamMb ?: 0} MB من ${health?.deviceTotalRamMb ?: 0} MB")
                                    HealthMetricRow("ذاكرة الأيقونات المؤقتة", "${health?.iconCacheKb ?: 0} KB (${health?.iconCacheCount ?: 0} أيقونة)")
                                    HealthMetricRow("أيام المواقيت المخزنة", "${state.cachedPrayerDaysCount} يوم")
                                    HealthMetricRow("الأذكار المحفوظة محلياً", "${health?.cachedDhikrCount ?: state.dhikrList.size} ذكر")
                                    HealthMetricRow("التطبيقات المرصودة بالاستخدام", "${health?.trackedAppsCount ?: 0} تطبيق")
                                    HealthMetricRow(
                                        "دقة منبهات الصلاة",
                                        if (health?.exactAlarmReady == true) "دقيقة (Exact)" else "تقديرية (توفير طاقة)"
                                    )
                                    HealthMetricRow(
                                        "حالة اللانشر الافتراضي",
                                        if (health?.isDefaultLauncher == true) "مفعّل كرئيسية" else "تطبيق عادي حالياً"
                                    )
                                    HealthMetricRow("الإصدار", "0.1.4")
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val act = context as? Activity
                                        if (act != null) {
                                            appsRepo.requestDefaultHome(act)
                                        } else {
                                            onNotify("افتح إعدادات الهاتف لتعيين NoorOS كشاشة رئيسية")
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("memory_set_default_launcher")
                                ) {
                                    Icon(Icons.Outlined.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.set_default_launcher))
                                }

                                OutlinedButton(
                                    onClick = onOpenMonitor,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("memory_open_monitor_button")
                                ) {
                                    Icon(Icons.Outlined.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("فتح مراقب النظام والاستخدام الرسمي")
                                }

                                OutlinedButton(
                                    onClick = onOpenVault,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("memory_open_vault_button")
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("خزينة التطبيقات المخفية والقفل")
                                }

                                OutlinedButton(
                                    onClick = onClearCaches,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("memory_clear_cache_button")
                                ) {
                                    Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("تنظيف الذاكرة المؤقتة للأيقونات")
                                }

                                OutlinedButton(
                                    onClick = onRefreshMonthlyPrayers,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("memory_refresh_prayers_button")
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("تحديث وتخزين مواقيت 30 يوماً")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDhikrDialog) {
        AddDhikrDialog(
            onDismiss = { showAddDhikrDialog = false },
            onSave = { text, category, target, ref ->
                onAddDhikr(text, category, target, ref)
                showAddDhikrDialog = false
            }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun HealthMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AddDhikrDialog(
    onDismiss: () -> Unit,
    onSave: (String, DhikrCategory, Int, String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    var target by remember { mutableIntStateOf(33) }
    var selectedCategory by remember { mutableStateOf(DhikrCategory.TASBIH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("إضافة ذكر مخصص") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("نص الذكر") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("المصدر أو الملاحظة (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 3, 7, 10, 33, 100).forEach { count ->
                        StatusPill(
                            label = "$count",
                            active = target == count,
                            onClick = { target = count }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DhikrCategory.entries.filter { it != DhikrCategory.ALL }.forEach { cat ->
                        StatusPill(
                            label = cat.arabicLabel,
                            active = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text, selectedCategory, target, reference) },
                enabled = text.isNotBlank()
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@SuppressLint("MissingPermission")
private fun fetchLastKnownLocation(
    context: Context,
    onSetCustomLocation: (Double, Double, String) -> Unit,
    onNotify: (String) -> Unit
) {
    try {
        val lm = context.getSystemService(LocationManager::class.java)
        val location = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        if (location != null) {
            onSetCustomLocation(location.latitude, location.longitude, "الموقع الحالي (GPS)")
        } else {
            onNotify("لا يوجد موقع مخزن مؤخراً؛ يرجى اختيار المدينة يدوياً.")
        }
    } catch (_: Exception) {
        onNotify("تعذر قراءة الموقع الحالي.")
    }
}
