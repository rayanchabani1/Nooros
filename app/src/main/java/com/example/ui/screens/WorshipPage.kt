package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PrayerLogEntity
import com.example.prayer.PrayerName
import com.example.radio.RadioPlaybackStatus
import com.example.system.SystemControlsHelper
import com.example.tools.DailyWisdomProvider
import com.example.tools.FeatureCatalog
import com.example.tools.HijriOccasionsCalculator
import com.example.ui.NoorUiState
import com.example.ui.components.KhatmahSunnahCard
import com.example.ui.components.OledCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

private data class TasbihPreset(
    val id: String,
    val text: String,
    val shortLabel: String,
    val accent: Color
)

private val tasbihPresets = listOf(
    TasbihPreset("subhan", "سُبْحَانَ اللَّهِ", "سبحان الله", Color(0xFFD4AF6A)),
    TasbihPreset("hamd", "الْحَمْدُ لِلَّهِ", "الحمد لله", Color(0xFF34D399)),
    TasbihPreset("akbar", "اللَّهُ أَكْبَرُ", "الله أكبر", Color(0xFF60A5FA)),
    TasbihPreset("istighfar", "أَسْتَغْفِرُ اللَّهَ", "استغفار", Color(0xFFA78BFA)),
    TasbihPreset("salawat", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "صلاة على النبي", Color(0xFFE5E7EB))
)

@Composable
fun WorshipPage(
    state: NoorUiState,
    todayLog: PrayerLogEntity,
    last7DaysLogs: List<Pair<String, Int>>,
    streakDays: Int,
    lifetimeTasbih: Int,
    focusTimerSecondsLeft: Int,
    focusTimerRunning: Boolean,
    onStartFocusTimer: (Int) -> Unit,
    onStopFocusTimer: () -> Unit,
    onTogglePrayer: (PrayerName) -> Unit,
    onTasbihTap: () -> Unit,
    onAddKhatmahPages: (Int) -> Unit,
    onResetKhatmahCycle: () -> Unit,
    onSelectKhatmahGoalDays: (Int) -> Unit,
    onToggleSunnahBit: (Int) -> Unit,
    todayDateKey: String,
    onEnterIdle: () -> Unit,
    onToggleRadio: () -> Unit,
    onOpenQibla: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val primary = MaterialTheme.colorScheme.primary

    var selectedPresetIdx by remember { mutableIntStateOf(0) }
    var targetGoal by remember { mutableIntStateOf(33) } // 0 = open/infinite
    var localSessionCount by remember { mutableIntStateOf(0) }
    var hapticEnabled by remember { mutableStateOf(true) }
    var pulseTap by remember { mutableStateOf(false) }
    var wisdomOffset by remember { mutableIntStateOf(0) }
    var selectedFocusMin by remember { mutableIntStateOf(25) }
    var showBreathingSheet by remember { mutableStateOf(false) }
    var eyeRestRunning by remember { mutableStateOf(false) }
    var eyeRestSecondsLeft by remember { mutableIntStateOf(20 * 60) }
    val wisdom = remember(wisdomOffset) { DailyWisdomProvider.wisdomForToday(wisdomOffset) }
    val upcomingOccasions = remember { HijriOccasionsCalculator.upcomingOccasions() }

    val timeAwareDhikr = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..11 -> "أذكار الصباح" to "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ"
            in 15..20 -> "أذكار المساء" to "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ"
            in 21..23, in 0..3 -> "أذكار النوم" to "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا"
            else -> "ذكر وسط النهار" to "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ"
        }
    }

    LaunchedEffect(eyeRestRunning) {
        if (!eyeRestRunning) return@LaunchedEffect
        while (eyeRestRunning && eyeRestSecondsLeft > 0) {
            delay(1_000L)
            eyeRestSecondsLeft--
        }
        if (eyeRestRunning && eyeRestSecondsLeft == 0) {
            SystemControlsHelper.vibrateTick(context, strong = true)
            onNotify("حان وقت راحة العين (20 ثانية) مع تسبيحة سريعة")
            eyeRestSecondsLeft = 20 * 60
            eyeRestRunning = false
        }
    }

    val preset = tasbihPresets[selectedPresetIdx]
    val ringColor by animateColorAsState(
        targetValue = preset.accent,
        animationSpec = tween(420),
        label = "tasbih_ring_color"
    )
    val tapScale by animateFloatAsState(
        targetValue = if (pulseTap) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "tasbih_scale",
        finishedListener = { pulseTap = false }
    )

    val obligatoryPrayers = listOf(
        PrayerName.FAJR to todayLog.fajrDone,
        PrayerName.DHUHR to todayLog.dhuhrDone,
        PrayerName.ASR to todayLog.asrDone,
        PrayerName.MAGHRIB to todayLog.maghribDone,
        PrayerName.ISHA to todayLog.ishaDone
    )
    val doneCount = obligatoryPrayers.count { it.second }
    val completionRatio = doneCount / 5f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Page Title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "السكينة والعبادة",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = state.todaySchedule?.hijriDisplay ?: "متتبع الصلوات والمسبحة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Streak badge
                Surface(
                    shape = CircleShape,
                    color = primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = "سلسلة الإنجاز",
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$streakDays يوم",
                            style = MaterialTheme.typography.labelLarge,
                            color = primary
                        )
                    }
                }
            }
        }

        // 0.3 Quran Khatmah (604p) & Daily Rawatib Sunnah Tracker (v0.0.8)
        val showKhatmah = state.settings.isFeatureEnabled(FeatureCatalog.KHATMAH_TRACKER)
        val showSunnah = state.settings.isFeatureEnabled(FeatureCatalog.SUNNAH_TRACKER)
        if (showKhatmah || showSunnah) {
            item {
                val sunnahTodayMask = if (state.settings.sunnahDateKey == todayDateKey) {
                    state.settings.sunnahMask
                } else 0
                KhatmahSunnahCard(
                    showKhatmah = showKhatmah,
                    showSunnah = showSunnah,
                    pagesRead = state.settings.khatmahPagesRead,
                    goalDays = state.settings.khatmahGoalDays,
                    completedCount = state.settings.khatmahCompletedCount,
                    sunnahMaskToday = sunnahTodayMask,
                    onAddPages = onAddKhatmahPages,
                    onResetCycle = onResetKhatmahCycle,
                    onSelectGoalDays = onSelectKhatmahGoalDays,
                    onToggleSunnahBit = onToggleSunnahBit
                )
            }
        }

        // 0.5 Auto Time-Aware Dhikr Pill (v0.0.6)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_time_aware_dhikr")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مقترح الآن · ${timeAwareDhikr.first}",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = timeAwareDhikr.second,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 0.7 Real Qibla Compass Button + Ramadan & Hijri Occasions Countdown (v0.0.6)
        item {
            OledCard(
                highlighted = true,
                onClick = onOpenQibla,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_qibla_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.18f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Explore,
                                contentDescription = "بوصلة القبلة",
                                tint = primary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("بوصلة القبلة الحقيقية", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "مستشعرات الجهاز + اهتزاز عند المحاذاة (${state.locationName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text("فتح", style = MaterialTheme.typography.labelLarge, color = primary)
                }
            }
        }

        if (upcomingOccasions.isNotEmpty()) {
            item {
                val nextOcc = upcomingOccasions.first()
                OledCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worship_hijri_countdown_card")
                ) {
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
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("المناسبات الهجرية القادمة", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = "بعد ${nextOcc.daysRemaining} يوم",
                                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = primary
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${nextOcc.name} (${nextOcc.hijriLabel})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            LinearProgressIndicator(
                                progress = { nextOcc.progressYear },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                color = primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            upcomingOccasions.drop(1).take(3).forEach { occ ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(occ.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${occ.daysRemaining} يوم", style = MaterialTheme.typography.labelSmall, color = primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. 5 Daily Prayers Tracker + Last 7 Days OLED Mini Bar Chart
        item {
            OledCard(
                highlighted = doneCount == 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_prayer_tracker_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "صلوات اليوم الخمس",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$doneCount / 5",
                            style = TextStyle(
                                fontFamily = JetBrainsMono,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = primary
                        )
                    }

                    LinearProgressIndicator(
                        progress = { completionRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        obligatoryPrayers.forEach { (prayer, isDone) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (hapticEnabled) SystemControlsHelper.vibrateTick(context, strong = !isDone)
                                        onTogglePrayer(prayer)
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag("tracker_${prayer.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDone) primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "تمت",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.outline)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = prayer.arabicName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDone) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isDone) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    // Last 7 days OLED proportional mini bar chart (v0.0.6)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "مخطط الالتزام · آخر 7 أيام",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            last7DaysLogs.forEach { (dayLabel, count) ->
                                val barFraction = (count / 5f).coerceIn(0.08f, 1f)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(14.dp)
                                            .height((28f * barFraction).dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                when {
                                                    count >= 5 -> primary
                                                    count >= 1 -> primary.copy(alpha = 0.45f)
                                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                }
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = dayLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Full Haptic Tasbih Card
        item {
            OledCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_tasbih_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "المسبحة الهزازة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "اليوم: ${todayLog.tasbihTotal} · الإجمالي: $lifetimeTasbih",
                                style = MaterialTheme.typography.labelSmall,
                                color = ringColor
                            )
                        }
                        Row {
                            IconButton(onClick = { hapticEnabled = !hapticEnabled }) {
                                Icon(
                                    imageVector = Icons.Outlined.Vibration,
                                    contentDescription = "تبديل الاهتزاز",
                                    tint = if (hapticEnabled) ringColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { localSessionCount = 0 }) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "تصفير الجلسة",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Phrase selector with calm color shifts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tasbihPresets.forEachIndexed { idx, item ->
                            StatusPill(
                                label = item.shortLabel,
                                active = selectedPresetIdx == idx,
                                activeColor = item.accent,
                                onClick = {
                                    selectedPresetIdx = idx
                                    localSessionCount = 0
                                }
                            )
                        }
                    }

                    // Goal selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(33 to "33", 99 to "99", 100 to "100", 1000 to "1000", 0 to "مفتوح").forEach { (goal, label) ->
                            StatusPill(
                                label = label,
                                active = targetGoal == goal,
                                activeColor = ringColor,
                                onClick = { targetGoal = goal }
                            )
                        }
                    }

                    // Glowing Interactive Ring
                    val ringProgress = if (targetGoal > 0) {
                        ((localSessionCount % targetGoal).let { if (it == 0 && localSessionCount > 0) targetGoal else it }.toFloat() / targetGoal.toFloat())
                    } else {
                        ((localSessionCount % 33).toFloat() / 33f)
                    }
                    val animProgress by animateFloatAsState(
                        targetValue = ringProgress.coerceIn(0f, 1f),
                        animationSpec = tween(220),
                        label = "tasbih_ring_progress"
                    )

                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .scale(tapScale)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                pulseTap = true
                                val next = localSessionCount + 1
                                val hitGoal = targetGoal > 0 && next % targetGoal == 0
                                localSessionCount = next
                                if (hapticEnabled) {
                                    SystemControlsHelper.vibrateTick(context, strong = hitGoal)
                                }
                                onTasbihTap()
                            }
                            .testTag("tasbih_main_ring"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 10.dp.toPx()
                            drawArc(
                                color = Color.White.copy(alpha = 0.08f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = animProgress * 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$localSessionCount",
                                style = TextStyle(
                                    fontFamily = JetBrainsMono,
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (targetGoal > 0) "الهدف $targetGoal" else "مفتوح",
                                style = MaterialTheme.typography.labelSmall,
                                color = ringColor
                            )
                        }
                    }

                    Text(
                        text = preset.text,
                        style = MaterialTheme.typography.titleLarge,
                        color = ringColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 3. Daily Wisdom & Inspiration Card
        item {
            OledCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_daily_wisdom_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حكمة وإلهام اليوم", style = MaterialTheme.typography.titleMedium)
                        }
                        Row {
                            IconButton(onClick = { wisdomOffset++ }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "حكمة أخرى", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString("${wisdom.text}\n— ${wisdom.source}"))
                                onNotify("تم نسخ حكمة اليوم")
                            }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${wisdom.text}\n— ${wisdom.source}")
                                }
                                context.startActivity(Intent.createChooser(send, "مشاركة الحكمة"))
                            }) {
                                Icon(Icons.Outlined.Share, contentDescription = "مشاركة", modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                    Text(
                        text = "«${wisdom.text}»",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${wisdom.source} · ${wisdom.actionTip}",
                        style = MaterialTheme.typography.bodySmall,
                        color = primary
                    )
                }
            }
        }

        // 4. Quick Focus / Pomodoro Timer Card
        item {
            val mins = focusTimerSecondsLeft / 60
            val secs = focusTimerSecondsLeft % 60
            OledCard(
                highlighted = focusTimerRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_focus_timer_card")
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
                            Icon(Icons.Outlined.Timer, contentDescription = null, tint = primary, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("مؤقت التركيز والعبادة", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "يُفعّل وضع التركيز تلقائياً أثناء الجلسة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (focusTimerRunning) {
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", mins, secs),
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15, 25, 45, 60).forEach { min ->
                            StatusPill(
                                label = "$min د",
                                active = selectedFocusMin == min,
                                onClick = { if (!focusTimerRunning) selectedFocusMin = min }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (focusTimerRunning) onStopFocusTimer() else onStartFocusTimer(selectedFocusMin)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (focusTimerRunning) MaterialTheme.colorScheme.surfaceContainerHigh else primary,
                            contentColor = if (focusTimerRunning) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = if (focusTimerRunning) Icons.Outlined.Stop else Icons.Outlined.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (focusTimerRunning) "إيقاف الجلسة" else "بدء التركيز ($selectedFocusMin دقيقة)")
                    }
                }
            }
        }

        // 5. Breathing Serenity Pacer Button
        item {
            OledCard(
                onClick = { showBreathingSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_breathing_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.SelfImprovement, contentDescription = null, tint = primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("تمرين السكينة والتنفس (4-4-6)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "حلقة OLED موجهة مع اهتزاز هادئ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text("ابدأ", style = MaterialTheme.typography.labelLarge, color = primary)
                }
            }
        }

        // 5.5 20-20-20 Eye-Rest & Micro-Dhikr Timer (v0.0.6)
        item {
            val em = eyeRestSecondsLeft / 60
            val es = eyeRestSecondsLeft % 60
            OledCard(
                highlighted = eyeRestRunning,
                onClick = {
                    if (eyeRestRunning) {
                        eyeRestRunning = false
                    } else {
                        eyeRestSecondsLeft = 20 * 60
                        eyeRestRunning = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_eye_rest_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Visibility, contentDescription = null, tint = primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("مؤقت راحة العين والذكر (20-20-20)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (eyeRestRunning) "جاري العد: ${String.format(Locale.US, "%02d:%02d", em, es)}"
                                else "ينبهك باهتزاز لطيف كل 20 دقيقة",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (eyeRestRunning) primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        if (eyeRestRunning) "إيقاف" else "تفعيل",
                        style = MaterialTheme.typography.labelLarge,
                        color = primary
                    )
                }
            }
        }

        // 6. Quick links to Idle Dhikr & Quran Radio
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OledCard(onClick = onEnterIdle, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.NightsStay, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("وضع السكون", style = MaterialTheme.typography.labelLarge)
                    }
                }
                OledCard(
                    highlighted = state.radioState.status == RadioPlaybackStatus.PLAYING,
                    onClick = onToggleRadio,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (state.radioState.status == RadioPlaybackStatus.PLAYING) "إيقاف الإذاعة" else "إذاعة القرآن",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    if (showBreathingSheet) {
        BreathingPacerSheet(onDismiss = { showBreathingSheet = false })
    }
}
