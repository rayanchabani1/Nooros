package com.example.ui.screens

import android.app.Activity
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.system.RootBridgeManager
import com.example.system.RootStatusInspector
import com.example.system.SystemControlsHelper
import com.example.ui.components.DarkModeRecommendationCard
import com.example.ui.components.OledCard
import com.example.ui.components.RootLinkCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import kotlinx.coroutines.launch

private data class SystemPanelItem(
    val title: String,
    val subtitle: String,
    val category: String,
    val icon: ImageVector,
    val action: String,
    val keywords: String = ""
)

@Composable
fun SystemSettingsHubScreen(
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val rootState by RootBridgeManager.state.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var globalState by remember { mutableStateOf(SystemControlsHelper.readGlobalState(context)) }
    var rootReport by remember { mutableStateOf(RootStatusInspector.inspect(context)) }

    // Refresh real permission/settings states when user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                globalState = SystemControlsHelper.readGlobalState(context)
                rootReport = RootStatusInspector.inspect(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val allPanels = remember {
        buildList {
            // Connectivity
            add(SystemPanelItem("شبكة Wi-Fi", "إعدادات الاتصال والشبكات اللاسلكية", "الشبكات والاتصال", Icons.Outlined.Wifi, Settings.ACTION_WIFI_SETTINGS, "wifi واي فاي انترنت"))
            add(SystemPanelItem("بيانات الهاتف والشبكة", "الشرائح والتجوال وبيانات الجوال", "الشبكات والاتصال", Icons.Outlined.CellTower, Settings.ACTION_DATA_ROAMING_SETTINGS, "data mobile 4g 5g بيانات"))
            add(SystemPanelItem("البلوتوث والأجهزة المقترنة", "السماعات والساعات والأجهزة القريبة", "الشبكات والاتصال", Icons.Outlined.Bluetooth, Settings.ACTION_BLUETOOTH_SETTINGS, "bluetooth بلوتوث"))
            add(SystemPanelItem("وضع الطيران", "إيقاف جميع الاتصالات اللاسلكية", "الشبكات والاتصال", Icons.Outlined.AirplanemodeActive, Settings.ACTION_AIRPLANE_MODE_SETTINGS, "airplane طيران"))
            add(SystemPanelItem("نقطة الاتصال والمشاركة", "بث الشبكة والربط عبر USB أو Wi-Fi", "الشبكات والاتصال", Icons.Outlined.WifiTethering, Settings.ACTION_WIRELESS_SETTINGS, "hotspot tethering مشاركة"))
            add(SystemPanelItem("VPN والاتصال الخاص", "إعدادات الشبكات الافتراضية الخاصة", "الشبكات والاتصال", Icons.Outlined.VpnKey, Settings.ACTION_VPN_SETTINGS, "vpn dns خاص"))
            add(SystemPanelItem("NFC والمدفوعات", "الاتصال قريب المدى", "الشبكات والاتصال", Icons.Outlined.Nfc, Settings.ACTION_NFC_SETTINGS, "nfc دفع"))

            // Display & Sound
            add(SystemPanelItem("إعدادات الشاشة والسطوع", "المظهر الداكن، حجم الخط، ومعدل التحديث", "الشاشة والصوت", Icons.Outlined.DisplaySettings, Settings.ACTION_DISPLAY_SETTINGS, "display brightness خط شاشة"))
            add(SystemPanelItem("إضاءة الليل (راحة العين)", "تقليل الضوء الأزرق ليلاً", "الشاشة والصوت", Icons.Outlined.Brightness6, Settings.ACTION_NIGHT_DISPLAY_SETTINGS, "night dark ليلي"))
            add(SystemPanelItem("الصوت والاهتزاز", "النغمات ومستوى الصوت والاهتزاز", "الشاشة والصوت", Icons.AutoMirrored.Outlined.VolumeUp, Settings.ACTION_SOUND_SETTINGS, "sound volume صوت نغمة"))
            add(SystemPanelItem("عدم الإزعاج (DND)", "جدولة الصمت والاستثناءات", "الشاشة والصوت", Icons.Outlined.DoNotDisturbOn, Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS, "dnd silent صامت"))
            add(SystemPanelItem("الإشعارات", "التحكم بإشعارات التطبيقات والنظام", "الشاشة والصوت", Icons.Outlined.Notifications, Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS, "notifications اشعارات"))

            // Battery & Storage
            add(SystemPanelItem("البطارية واستهلاك الطاقة", "تفاصيل الاستخدام وصحة البطارية", "البطارية والأداء", Icons.Outlined.BatteryStd, Settings.ACTION_BATTERY_SAVER_SETTINGS, "battery بطارية طاقة"))
            add(SystemPanelItem("تحسين البطارية للتطبيقات", "إدارة التطبيقات بالخلفية", "البطارية والأداء", Icons.Outlined.BatterySaver, Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, "optimization توفير خلفية"))
            add(SystemPanelItem("مساحة التخزين", "الملفات والذاكرة المؤقتة والمساحة الحرة", "البطارية والأداء", Icons.Outlined.Storage, Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "storage تخزين مساحة"))

            // Privacy, Security & Apps
            add(SystemPanelItem("الأمان وقفل الشاشة", "رمز المرور وتشفير الجهاز", "الأمان والخصوصية", Icons.Outlined.Security, Settings.ACTION_SECURITY_SETTINGS, "security lock امان قفل"))
            add(SystemPanelItem("الخصوصية والأذونات", "إدارة أذونات الكاميرا والموقع والمايك", "الأمان والخصوصية", Icons.Outlined.PrivacyTip, Settings.ACTION_PRIVACY_SETTINGS, "privacy خصوصية اذونات"))
            add(SystemPanelItem("البصمة والقياسات الحيوية", "إضافة بصمة أو وجه", "الأمان والخصوصية", Icons.Outlined.Fingerprint, Settings.ACTION_BIOMETRIC_ENROLL, "biometric fingerprint بصمة"))
            add(SystemPanelItem("الموقع الجغرافي (GPS)", "تفعيل أو تعطيل خدمات الموقع", "الأمان والخصوصية", Icons.Outlined.LocationOn, Settings.ACTION_LOCATION_SOURCE_SETTINGS, "gps location موقع"))
            add(SystemPanelItem("التطبيقات المثبتة", "إدارة وإيقاف وإزالة التطبيقات", "التطبيقات واللانشر", Icons.Outlined.Apps, Settings.ACTION_APPLICATION_SETTINGS, "apps تطبيقات"))
            add(SystemPanelItem("تطبيق الشاشة الرئيسية الافتراضي", "تعيين NoorOS كلانشر افتراضي", "التطبيقات واللانشر", Icons.Outlined.Home, Settings.ACTION_HOME_SETTINGS, "home launcher لانشر"))
            add(SystemPanelItem("إذن إحصائيات الاستخدام", "لقراءة استخدام التطبيقات الحقيقي", "التطبيقات واللانشر", Icons.Outlined.QueryStats, Settings.ACTION_USAGE_ACCESS_SETTINGS, "usage stats استخدام"))
            add(SystemPanelItem("إمكانية الوصول", "خدمات القراءة والتحكم الحركي", "التطبيقات واللانشر", Icons.Outlined.AccessibilityNew, Settings.ACTION_ACCESSIBILITY_SETTINGS, "accessibility وصول"))

            // System & Developer
            add(SystemPanelItem("اللغة والإدخال", "اللغات ولوحات المفاتيح", "النظام والمطورين", Icons.Outlined.Language, Settings.ACTION_LOCALE_SETTINGS, "language لغة كيبورد"))
            add(SystemPanelItem("التاريخ والوقت", "المنطقة الزمنية والتوقيت التلقائي", "النظام والمطورين", Icons.Outlined.Schedule, Settings.ACTION_DATE_SETTINGS, "date time وقت تاريخ"))
            add(SystemPanelItem("خيارات المطورين", "تصحيح USB وأدوات النظام المتقدمة", "النظام والمطورين", Icons.Outlined.DeveloperMode, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "developer usb adb مطور"))
            add(SystemPanelItem("حول الهاتف والنظام", "الإصدار والعتاد وتفاصيل الجهاز", "النظام والمطورين", Icons.Outlined.PhoneAndroid, Settings.ACTION_DEVICE_INFO_SETTINGS, "about device حول"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(SystemPanelItem("الإعدادات العامة الكاملة", "لوحة إعدادات أندرويد الرئيسية", "النظام والمطورين", Icons.Outlined.Settings, Settings.ACTION_SETTINGS, "settings عام"))
            }
            add(SystemPanelItem("تحديثات النظام", "التحقق من تحديثات أندرويد", "النظام والمطورين", Icons.Outlined.SystemUpdate, Settings.ACTION_SETTINGS, "update تحديث"))
        }
    }

    val filteredPanels = remember(searchQuery, allPanels) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allPanels
        else allPanels.filter {
            it.title.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                it.keywords.lowercase().contains(q)
        }
    }
    val groupedPanels = remember(filteredPanels) { filteredPanels.groupBy { it.category } }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("sys_hub_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        Text("مركز إعدادات النظام الكامل", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "تحكم حقيقي بجميع إعدادات أندرويد المتاحة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = {
                    globalState = SystemControlsHelper.readGlobalState(context)
                    rootReport = RootStatusInspector.inspect(context)
                    onNotify("تم تحديث حالة إعدادات النظام")
                }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "تحديث", tint = primary)
                }
            }

            // Search Bar
            OledCard(
                highlighted = searchQuery.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .height(46.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                "ابحث في إعدادات النظام (واي فاي، سطوع، مطورين…)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sys_hub_search")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "مسح", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (searchQuery.isBlank()) {
                    // 0. Dark Mode Recommendation + Real Root Link Control
                    item {
                        DarkModeRecommendationCard(onNotify = onNotify)
                    }
                    item {
                        RootLinkCard(onNotify = onNotify)
                    }

                    // 1. Live Global Display Card (WRITE_SETTINGS or linked Root)
                    val hasGlobalDisplayControl = globalState.canWriteSettings || rootState.isConnected
                    item {
                        OledCard(
                            highlighted = hasGlobalDisplayControl,
                            modifier = Modifier.fillMaxWidth()
                        ) {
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
                                        Icon(Icons.Outlined.DisplaySettings, contentDescription = null, tint = primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("تحكم النظام المباشر (الشاشة)", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (hasGlobalDisplayControl) primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = when {
                                                rootState.isConnected -> "تحكم روت"
                                                globalState.canWriteSettings -> "مفعّل"
                                                else -> "مقفل"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasGlobalDisplayControl) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (!hasGlobalDisplayControl) {
                                    Text(
                                        text = "لتعديل السطوع العام ومهلة الشاشة والتدوير التلقائي من داخل NoorOS مباشرة، اربط بروت بالأعلى أو امنح إذن «تعديل إعدادات النظام» الرسمي من أندرويد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { SystemControlsHelper.openWriteSettingsPermission(context) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                            .testTag("grant_write_settings_button")
                                    ) {
                                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("منح إذن تعديل إعدادات النظام")
                                    }
                                } else {
                                    // Global Brightness Slider
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("سطوع النظام العام", style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                "${((globalState.systemBrightness / 255f) * 100).toInt()}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = primary
                                            )
                                        }
                                        Slider(
                                            value = globalState.systemBrightness.toFloat(),
                                            onValueChange = { v ->
                                                val intV = v.toInt()
                                                SystemControlsHelper.applyWindowBrightness(activity, intV / 255f)
                                                globalState = globalState.copy(systemBrightness = intV, autoBrightness = false)
                                                if (globalState.canWriteSettings) {
                                                    SystemControlsHelper.setSystemBrightness(context, intV)
                                                } else if (rootState.isConnected) {
                                                    scope.launch { RootBridgeManager.setSystemBrightness(intV) }
                                                }
                                            },
                                            valueRange = 10f..255f,
                                            colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary)
                                        )
                                    }

                                    // Auto-Brightness & Auto-Rotate
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("السطوع التلقائي", style = MaterialTheme.typography.bodyMedium)
                                        Switch(
                                            checked = globalState.autoBrightness,
                                            onCheckedChange = { enabled ->
                                                globalState = globalState.copy(autoBrightness = enabled)
                                                if (globalState.canWriteSettings) {
                                                    SystemControlsHelper.setAutoBrightness(context, enabled)
                                                } else if (rootState.isConnected) {
                                                    scope.launch { RootBridgeManager.setAutoBrightness(enabled) }
                                                }
                                            }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("التدوير التلقائي للشاشة", style = MaterialTheme.typography.bodyMedium)
                                        Switch(
                                            checked = globalState.autoRotateOn,
                                            onCheckedChange = { enabled ->
                                                globalState = globalState.copy(autoRotateOn = enabled)
                                                if (globalState.canWriteSettings) {
                                                    SystemControlsHelper.setAutoRotate(context, enabled)
                                                } else if (rootState.isConnected) {
                                                    scope.launch { RootBridgeManager.setAutoRotate(enabled) }
                                                }
                                            }
                                        )
                                    }

                                    // Screen Timeout Pills
                                    Text("مهلة إطفاء الشاشة", style = MaterialTheme.typography.bodyMedium)
                                    val timeouts = listOf(
                                        15_000 to "15 ث",
                                        30_000 to "30 ث",
                                        60_000 to "1 د",
                                        120_000 to "2 د",
                                        300_000 to "5 د",
                                        600_000 to "10 د"
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        timeouts.forEach { (ms, label) ->
                                            StatusPill(
                                                label = label,
                                                active = globalState.screenTimeoutMs == ms,
                                                onClick = {
                                                    if (globalState.canWriteSettings) {
                                                        if (SystemControlsHelper.setScreenTimeoutMs(context, ms)) {
                                                            globalState = globalState.copy(screenTimeoutMs = ms)
                                                        }
                                                    } else if (rootState.isConnected) {
                                                        scope.launch {
                                                            if (RootBridgeManager.setScreenTimeoutMs(ms)) {
                                                                globalState = globalState.copy(screenTimeoutMs = ms)
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Real 4-Stream Audio Mixer Card
                    item {
                        OledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, tint = primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("مازج الصوت الكامل (Audio Mixer)", style = MaterialTheme.typography.titleMedium)
                                }

                                MixerSliderRow(
                                    label = "الوسائط والموسيقى",
                                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                                    value = globalState.mixer.media,
                                    max = globalState.mixer.mediaMax
                                ) { v ->
                                    SystemControlsHelper.setStreamVolume(context, AudioManager.STREAM_MUSIC, v)
                                    globalState = globalState.copy(mixer = globalState.mixer.copy(media = v))
                                }
                                MixerSliderRow(
                                    label = "نغمة الرنين",
                                    icon = Icons.Outlined.Vibration,
                                    value = globalState.mixer.ring,
                                    max = globalState.mixer.ringMax
                                ) { v ->
                                    SystemControlsHelper.setStreamVolume(context, AudioManager.STREAM_RING, v)
                                    globalState = globalState.copy(mixer = globalState.mixer.copy(ring = v))
                                }
                                MixerSliderRow(
                                    label = "الإشعارات",
                                    icon = Icons.Outlined.Notifications,
                                    value = globalState.mixer.notification,
                                    max = globalState.mixer.notificationMax
                                ) { v ->
                                    SystemControlsHelper.setStreamVolume(context, AudioManager.STREAM_NOTIFICATION, v)
                                    globalState = globalState.copy(mixer = globalState.mixer.copy(notification = v))
                                }
                                MixerSliderRow(
                                    label = "المنبّه والأذان",
                                    icon = Icons.Outlined.Alarm,
                                    value = globalState.mixer.alarm,
                                    max = globalState.mixer.alarmMax
                                ) { v ->
                                    SystemControlsHelper.setStreamVolume(context, AudioManager.STREAM_ALARM, v)
                                    globalState = globalState.copy(mixer = globalState.mixer.copy(alarm = v))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusPill(
                                        label = "عام",
                                        active = globalState.mixer.ringerMode == AudioManager.RINGER_MODE_NORMAL,
                                        onClick = {
                                            if (SystemControlsHelper.setRingerMode(context, AudioManager.RINGER_MODE_NORMAL)) {
                                                globalState = globalState.copy(mixer = globalState.mixer.copy(ringerMode = AudioManager.RINGER_MODE_NORMAL))
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(
                                        label = "اهتزاز",
                                        active = globalState.mixer.ringerMode == AudioManager.RINGER_MODE_VIBRATE,
                                        onClick = {
                                            if (SystemControlsHelper.setRingerMode(context, AudioManager.RINGER_MODE_VIBRATE)) {
                                                globalState = globalState.copy(mixer = globalState.mixer.copy(ringerMode = AudioManager.RINGER_MODE_VIBRATE))
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(
                                        label = "صامت",
                                        active = globalState.mixer.ringerMode == AudioManager.RINGER_MODE_SILENT,
                                        icon = Icons.Outlined.NotificationsOff,
                                        onClick = {
                                            if (SystemControlsHelper.setRingerMode(context, AudioManager.RINGER_MODE_SILENT)) {
                                                globalState = globalState.copy(mixer = globalState.mixer.copy(ringerMode = AudioManager.RINGER_MODE_SILENT))
                                            } else {
                                                onNotify("يلزم إذن عدم الإزعاج لتفعيل وضع الصامت")
                                                SystemControlsHelper.openSoundSettings(context)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // 3. Honest Read-Only Root / Magisk Status Inspector Card
                    item {
                        OledCard(
                            highlighted = rootReport.hasInstalledManager || rootReport.hasSuBinary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("root_status_inspector_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (rootReport.hasInstalledManager || rootReport.hasSuBinary) {
                                            Icons.Outlined.WarningAmber
                                        } else {
                                            Icons.Outlined.Security
                                        },
                                        contentDescription = null,
                                        tint = if (rootReport.hasInstalledManager || rootReport.hasSuBinary) tertiary else primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("فاحص حالة الروت و Magisk (قراءة فقط)", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            rootReport.statusTitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (rootReport.hasInstalledManager || rootReport.hasSuBinary) tertiary else primary
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        InfoPairRow("الجهاز", "${rootReport.manufacturer} ${rootReport.deviceModel}")
                                        InfoPairRow("نظام أندرويد", "Android ${rootReport.androidRelease} (API ${rootReport.sdkInt})")
                                        InfoPairRow("التحديث الأمني", rootReport.securityPatch)
                                        InfoPairRow("وسوم البناء", "${rootReport.buildType} · ${rootReport.buildTags}")
                                        InfoPairRow(
                                            "ملفات su المكتشفة",
                                            if (rootReport.detectedSuPaths.isEmpty()) "لا يوجد"
                                            else rootReport.detectedSuPaths.joinToString(", ")
                                        )
                                        val installedNames = rootReport.rootManagers.filter { it.installed }.map { it.displayName }
                                        InfoPairRow(
                                            "مديرو الروت",
                                            if (installedNames.isEmpty()) "غير مرصود" else installedNames.joinToString("، ")
                                        )
                                        InfoPairRow(
                                            "وضع الطيران / توفير الطاقة",
                                            "${if (globalState.airplaneModeOn) "طيران مفعّل" else "اتصال عادي"} · ${if (globalState.powerSaveModeOn) "توفير يعمل" else "أداء عادي"}"
                                        )
                                    }
                                }

                                // Honest explanation: Why NoorOS does NOT fake replacing Magisk
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "توضيح تقني صادق: لا يمكن لأي تطبيق لانشر أو APK عادي استبدال روت Magisk بروت خاص به دون فتح البوتلودر وتفليش صورة boot/init_boot يدوياً. لذلك يعرض NoorOS فحصاً حقيقياً للحالة فقط دون أي زر وهمي أو إجراء قد يتلف الجهاز أو يمسح البيانات.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. All Categorized Android System Settings Panels
                groupedPanels.forEach { (category, panels) ->
                    item(key = "cat_$category") {
                        SectionHeader(
                            title = category,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(panels, key = { it.title }) { item ->
                        OledCard(
                            onClick = { SystemControlsHelper.openSettingsAction(context, item.action) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = primary.copy(alpha = 0.12f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.title,
                                            tint = primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MixerSliderRow(
    label: String,
    icon: ImageVector,
    value: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                "${((value.toFloat() / max.coerceAtLeast(1)) * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = primary
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..max.coerceAtLeast(1).toFloat(),
            colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary)
        )
    }
}

@Composable
private fun InfoPairRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}
