package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.QuickNoteEntity
import com.example.data.prefs.PerformanceProfile
import com.example.system.NetworkKind
import com.example.system.SystemControlsHelper
import com.example.tools.FeatureCatalog
import com.example.ui.NoorRoute
import com.example.ui.NoorUiState
import com.example.ui.components.ChangelogV006Dialog
import com.example.ui.components.DarkModeRecommendationCard
import com.example.ui.components.NoorGeometricEmblem
import com.example.ui.components.OledCard
import com.example.ui.components.RootLinkCard
import com.example.ui.components.StatusPill
import java.util.Locale

@Composable
fun ControlHubPage(
    state: NoorUiState,
    quickNotes: List<QuickNoteEntity>,
    onSaveNote: (String, Int) -> Unit,
    onDeleteNote: (Int) -> Unit,
    onSelectPerformanceProfile: (PerformanceProfile) -> Unit,
    onNavigate: (NoorRoute) -> Unit,
    onPreviewAzan: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val clipboard = LocalClipboardManager.current
    val primary = MaterialTheme.colorScheme.primary
    val refreshRateHz = remember(view.display) {
        view.display?.refreshRate?.toInt()?.takeIf { it > 0 } ?: 60
    }

    var controls by remember {
        mutableStateOf(
            SystemControlsHelper.readState(
                context = context,
                currentWindowBrightness = activity?.window?.attributes?.screenBrightness
            )
        )
    }

    var noteDialogTarget by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var showChangelog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "مركز التحكم والنظام",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "تحكم شامل بالنظام، الصوت، السطوع، والمذكرات",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { showChangelog = true }
                        .testTag("open_changelog_badge")
                ) {
                    Text(
                        text = "v0.1.5",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // v0.0.8 Smart Performance Profile Selector (Balanced / OLED Saver / Deep Focus)
        item {
            OledCard(
                highlighted = state.settings.performanceProfile != PerformanceProfile.BALANCED,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("control_perf_profile_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Speed, contentDescription = null, tint = primary, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("ملف الأداء الذكي", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = state.settings.performanceProfile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PerformanceProfile.entries.forEach { profile ->
                            StatusPill(
                                label = profile.arabicName,
                                active = state.settings.performanceProfile == profile,
                                onClick = { onSelectPerformanceProfile(profile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("perf_profile_${profile.id}")
                            )
                        }
                    }
                }
            }
        }

        // Featured Tool: NoorHub Unified XMB OLED Hub (/noorhub)
        item {
            OledCard(
                highlighted = true,
                onClick = { onNavigate(NoorRoute.NOORHUB) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_noorhub_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.22f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = "NoorHub الموحّد",
                            tint = primary,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NoorHub • مركز XMB الموحّد (/noorhub)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "70 فكرة • فحص 7 منافذ • ps4-payload-dev • QR • جلسة مؤقتة (/data/noorhub/)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = primary)
                }
            }
        }

        // RayanHub Companion Web Hub (opens GitHub Pages URL directly)
        item {
            OledCard(
                highlighted = true,
                onClick = {
                    val uri = Uri.parse("https://rayanchabani1.github.io/rayanhub/")
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }.onFailure {
                        onNotify("تعذّر فتح رابط RayanHub في المتصفح")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_rayanhub_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.22f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = "RayanHub",
                            tint = primary,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RayanHub",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Companion web hub linked to my GitHub Pages project.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = primary)
                }
            }
        }

        // v0.1.1 Featured Tool: PS4 / GoldHEN Bridge (/ps4)
        item {
            OledCard(
                highlighted = true,
                onClick = { onNavigate(NoorRoute.PS4_BRIDGE) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_ps4_bridge_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.2f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SportsEsports,
                            contentDescription = "جسر PS4 / GoldHEN",
                            tint = primary,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "جسر PS4 / GoldHEN (/ps4)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "مصادر PKG (PSPKG Arabic) • تسريع x4 • FTP 128KB/64KB • طابور دائم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = primary)
                }
            }
        }

        // Featured Tools: File Manager + HTTPS MCP Client + 100-Idea Extensions Hub
        item {
            OledCard(
                highlighted = true,
                onClick = { onNavigate(NoorRoute.FILE_MANAGER) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_file_manager_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.2f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = "مدير الملفات المتطور",
                            tint = primary,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مدير الملفات المتطور",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "مساحة خاصة آمنة • مجلدات الجهاز عبر SAF • ضغط ZIP • معاينة وإرسال إلى MCP",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = primary)
                }
            }
        }

        item {
            OledCard(
                highlighted = true,
                onClick = { onNavigate(NoorRoute.MCP_CLIENT) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_mcp_client_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.2f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = "عميل ربط MCP (HTTPS)",
                            tint = primary,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "عميل ربط MCP (HTTPS)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "اتصال مشفر HTTPS فقط • تشغيل الأدوات والموارد • سجل تشخيص مع إخفاء التوكنات",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = primary)
                }
            }
        }

        item {
            val activeFeatures = remember(state.settings.enabledFeatureIds) {
                FeatureCatalog.allFeatures.count { it.id in state.settings.enabledFeatureIds }
            }
            OledCard(
                highlighted = true,
                onClick = { onNavigate(NoorRoute.EXTENSIONS_HUB) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_extensions_hub_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.2f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "مركز الإضافات",
                            tint = primary,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مركز الإضافات (100 فكرة)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "المفعّل حالياً: $activeFeatures / 100 · فعّل أو عطّل أي ميزة فوراً",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = primary)
                }
            }
        }

        // Dark Mode Recommendation + Real Root Link Card
        item {
            DarkModeRecommendationCard(onNotify = onNotify)
        }
        item {
            RootLinkCard(onNotify = onNotify)
        }

        // Featured Max Visual Root Engine Banner
        item {
            OledCard(
                highlighted = true,
                onClick = { onNavigate(NoorRoute.VISUAL_ROOT_ENGINE) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_visual_root_engine_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.2f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = "محرك الروت البصري",
                            tint = primary,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "محرك الروت البصري (Max Visual)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Overlays • الكثافة والخط • SystemUI • تصدير وحدة Magisk • سجل su الحقيقي • Panic Rollback",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = primary
                    )
                }
            }
        }

        // Featured Full System Settings Hub Banner
        item {
            OledCard(
                highlighted = true,
                onClick = { onNavigate(NoorRoute.SYSTEM_SETTINGS_HUB) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_system_settings_hub_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.18f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "إعدادات النظام الكاملة",
                            tint = primary,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مركز إعدادات النظام الكامل",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "السطوع العام • مازج الصوت • الشبكات • فاحص حالة الروت (Magisk)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = primary
                    )
                }
            }
        }

        // 1. Real System Quick Controls Card
        item {
            OledCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("control_hub_quick_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, tint = primary, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("مستوى الصوت (الوسائط)", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                "${((controls.mediaVolume.toFloat() / controls.maxMediaVolume.toFloat()) * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = primary
                            )
                        }
                        Slider(
                            value = controls.mediaVolume.toFloat(),
                            onValueChange = { v ->
                                val intV = v.toInt()
                                SystemControlsHelper.setMediaVolume(context, intV)
                                controls = controls.copy(mediaVolume = intV)
                            },
                            valueRange = 0f..controls.maxMediaVolume.toFloat(),
                            colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            label = "عام",
                            active = controls.ringerMode == AudioManager.RINGER_MODE_NORMAL,
                            icon = Icons.AutoMirrored.Outlined.VolumeUp,
                            onClick = {
                                if (SystemControlsHelper.setRingerMode(context, AudioManager.RINGER_MODE_NORMAL)) {
                                    controls = controls.copy(ringerMode = AudioManager.RINGER_MODE_NORMAL)
                                } else {
                                    SystemControlsHelper.openSoundSettings(context)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = "اهتزاز",
                            active = controls.ringerMode == AudioManager.RINGER_MODE_VIBRATE,
                            icon = Icons.Outlined.Vibration,
                            onClick = {
                                if (SystemControlsHelper.setRingerMode(context, AudioManager.RINGER_MODE_VIBRATE)) {
                                    controls = controls.copy(ringerMode = AudioManager.RINGER_MODE_VIBRATE)
                                } else {
                                    SystemControlsHelper.openSoundSettings(context)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = "صامت",
                            active = controls.ringerMode == AudioManager.RINGER_MODE_SILENT,
                            icon = Icons.Outlined.NotificationsOff,
                            onClick = {
                                if (SystemControlsHelper.setRingerMode(context, AudioManager.RINGER_MODE_SILENT)) {
                                    controls = controls.copy(ringerMode = AudioManager.RINGER_MODE_SILENT)
                                } else {
                                    onNotify("يلزم إذن عدم الإزعاج لوضع الصامت — تم فتح إعدادات الصوت")
                                    SystemControlsHelper.openSoundSettings(context)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Brightness6, contentDescription = null, tint = primary, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("سطوع شاشة اللانشر", style = MaterialTheme.typography.titleSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${(controls.brightnessFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = primary
                                )
                                IconButton(onClick = { SystemControlsHelper.openDisplaySettings(context) }) {
                                    Icon(
                                        Icons.Outlined.Settings,
                                        contentDescription = "إعدادات الشاشة",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                        Slider(
                            value = controls.brightnessFraction,
                            onValueChange = { v ->
                                SystemControlsHelper.applyWindowBrightness(activity, v)
                                controls = controls.copy(brightnessFraction = v)
                            },
                            valueRange = 0.05f..1f,
                            colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControlActionTile(
                            label = "البلوتوث",
                            status = when (controls.bluetoothEnabled) {
                                true -> "مفعّل"
                                false -> "متوقف"
                                null -> "الإعدادات"
                            },
                            icon = if (controls.bluetoothEnabled == true) Icons.Outlined.Bluetooth else Icons.Outlined.BluetoothDisabled,
                            active = controls.bluetoothEnabled == true,
                            onClick = { SystemControlsHelper.openBluetoothSettings(context) },
                            modifier = Modifier.weight(1f)
                        )
                        ControlActionTile(
                            label = "الكشّاف",
                            status = if (!controls.hasTorch) "غير متاح" else if (controls.isTorchOn) "يعمل" else "متوقف",
                            icon = if (controls.isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                            active = controls.isTorchOn,
                            onClick = {
                                val next = SystemControlsHelper.toggleTorch(context)
                                if (next != null) {
                                    controls = controls.copy(isTorchOn = next)
                                } else {
                                    onNotify("فلاش الكاميرا غير متاح على هذا الجهاز")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ControlActionTile(
                            label = "Wi-Fi",
                            status = state.telemetry.networkKind.arabicLabel,
                            icon = Icons.Outlined.Wifi,
                            active = state.telemetry.networkKind != NetworkKind.OFFLINE,
                            onClick = { SystemControlsHelper.openWifiSettings(context) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Quick Local Notes Card (Room persisted)
        item {
            OledCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("control_quick_notes_card")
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
                            Icon(Icons.Outlined.EditNote, contentDescription = null, tint = primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("المذكرات السريعة", style = MaterialTheme.typography.titleMedium)
                        }
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { noteDialogTarget = 0 to "" }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, tint = primary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("مذكرة", style = MaterialTheme.typography.labelSmall, color = primary)
                            }
                        }
                    }

                    if (quickNotes.isEmpty()) {
                        Text(
                            text = "سجّل أفكارك أو مهامك السريعة محلياً دون مغادرة الشاشة الرئيسية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        quickNotes.take(4).forEach { note ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { noteDialogTarget = note.id to note.content }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(note.content))
                                        onNotify("تم نسخ المذكرة")
                                    }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, note.content)
                                        }
                                        context.startActivity(Intent.createChooser(share, "مشاركة المذكرة"))
                                    }) {
                                        Icon(Icons.Outlined.Share, contentDescription = "مشاركة", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Quick Hub Destinations
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OledCard(onClick = { onNavigate(NoorRoute.SYSTEM_MONITOR) }, modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Memory, contentDescription = null, tint = primary)
                        Text("مراقب النظام", style = MaterialTheme.typography.titleSmall)
                        val thermalText = if (state.telemetry.batteryTempCelsius > 0f) {
                            String.format(Locale.US, " · %.0f°C", state.telemetry.batteryTempCelsius)
                        } else ""
                        Text(
                            "${refreshRateHz}Hz · ${state.telemetry.batteryPercent}%$thermalText · ${state.telemetry.ramFreeMb}MB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OledCard(
                    onClick = {
                        onNotify("تم فتح خزينة الخصوصية السريعة")
                        onNavigate(NoorRoute.HIDDEN_VAULT)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = primary)
                        Text("قفل وخزينة الخصوصية", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${state.hiddenApps.size} مخفي · ${state.lockedApps.size} مقفل",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OledCard(onClick = onPreviewAzan, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = primary, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("معاينة الأذان", style = MaterialTheme.typography.labelLarge)
                    }
                }
                OledCard(onClick = { onNavigate(NoorRoute.SETTINGS) }, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = null, tint = primary, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعدادات SH7", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 4. About NoorOS v0.0.8 Glass Card + Interactive Changelog
        item {
            OledCard(
                highlighted = true,
                onClick = { showChangelog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_changelog_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NoorGeometricEmblem(modifier = Modifier.size(44.dp), accentColor = primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NoorOS Launcher · v0.1.5",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "RayanHub · 20 شكل OLED · NoorHub · مصادر PKG · MCP HTTPS · ختمة القرآن",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "اضغط لعرض تفاصيل التحديث 0.1.5",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showChangelog) {
        ChangelogV006Dialog(onDismiss = { showChangelog = false })
    }

    val editing = noteDialogTarget
    if (editing != null) {
        var text by remember(editing) { mutableStateOf(editing.second) }
        AlertDialog(
            onDismissRequest = { noteDialogTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(if (editing.first == 0) "مذكرة سريعة جديدة" else "تعديل المذكرة") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("اكتب ملاحظتك") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNote(text, editing.first)
                        noteDialogTarget = null
                    },
                    enabled = text.isNotBlank()
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { noteDialogTarget = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun ControlActionTile(
    label: String,
    status: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (active) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (active) accent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
