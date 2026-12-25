package com.example.system

import android.content.Context
import android.os.Build
import com.example.ui.theme.NoorThemePack
import java.util.Locale

enum class OverlayState {
    ENABLED,
    DISABLED,
    UNAVAILABLE
}

data class RroOverlayItem(
    val packageName: String,
    val targetPackage: String,
    val state: OverlayState,
    val isThemeOrDarkCandidate: Boolean
)

data class DisplayScaleState(
    val physicalDensity: Int? = null,
    val overrideDensity: Int? = null,
    val fontScale: Float = 1.0f,
    val navigationMode: String = "—",
    val navBarHeightHint: String = "—",
    val statusNote: String = ""
)

data class SystemUiTweaksState(
    val iconBlacklist: Set<String> = emptySet(),
    val headsUpEnabled: Boolean = true,
    val lockScreenShowNotifs: Boolean = true,
    val lockScreenPrivateNotifs: Boolean = true,
    val notifLightPulse: Boolean = false,
    val animatorScale: String = "1.0"
)

data class ThemeSyncReport(
    val themePack: NoorThemePack,
    val overlayJsonApplied: Boolean,
    val matchedOverlaysTried: Int,
    val matchedOverlaysSucceeded: Int,
    val summaryMessage: String
)

/**
 * Max Visual Root Engine — strictly honest, validated visual customization engine
 * running through real `su -c` commands via RootBridgeManager.
 */
object VisualRootEngine {

    private val SAFE_PKG_REGEX = Regex("^[a-zA-Z0-9._]+$")

    private val themeKeywords = listOf(
        "dark", "night", "black", "oled", "amoled", "theme", "accent", "color",
        "navbar", "navigation", "gestural", "systemui", "font", "monet", "overlay"
    )

    val blacklistableIcons: List<Pair<String, String>> = listOf(
        "wifi" to "Wi-Fi",
        "bluetooth" to "بلوتوث",
        "alarm_clock" to "المنبّه",
        "volume" to "الصوت",
        "battery" to "البطارية",
        "nfc" to "NFC",
        "hotspot" to "نقطة اتصال",
        "rotate" to "التدوير",
        "zen" to "عدم الإزعاج",
        "cast" to "البث"
    )

    fun isSafePackageName(pkg: String): Boolean = pkg.length in 3..160 && SAFE_PKG_REGEX.matches(pkg)

    // ── 1. RRO Overlays Controller ──

    suspend fun listOverlays(allowUnverifiedRead: Boolean = false): Pair<List<RroOverlayItem>, SuCommandResult> {
        val result = RootBridgeManager.executeLoggedCommand(
            command = "cmd overlay list",
            allowWhenUnverified = allowUnverifiedRead,
            timeoutSec = 8L
        )
        if (!result.success && result.stdout.isBlank()) {
            return emptyList<RroOverlayItem>() to result
        }
        val parsed = parseOverlayList(result.stdout)
        return parsed to result
    }

    fun parseOverlayList(rawOutput: String): List<RroOverlayItem> {
        val list = mutableListOf<RroOverlayItem>()
        var currentTarget = "android"
        for (rawLine in rawOutput.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("[x]") -> {
                    val pkg = line.removePrefix("[x]").trim().split(Regex("\\s+")).firstOrNull().orEmpty()
                    if (isSafePackageName(pkg)) {
                        list.add(
                            RroOverlayItem(
                                packageName = pkg,
                                targetPackage = currentTarget,
                                state = OverlayState.ENABLED,
                                isThemeOrDarkCandidate = isThemeCandidate(pkg)
                            )
                        )
                    }
                }
                line.startsWith("[ ]") -> {
                    val pkg = line.removePrefix("[ ]").trim().split(Regex("\\s+")).firstOrNull().orEmpty()
                    if (isSafePackageName(pkg)) {
                        list.add(
                            RroOverlayItem(
                                packageName = pkg,
                                targetPackage = currentTarget,
                                state = OverlayState.DISABLED,
                                isThemeOrDarkCandidate = isThemeCandidate(pkg)
                            )
                        )
                    }
                }
                line.startsWith("[---]") -> {
                    val pkg = line.removePrefix("[---]").trim().split(Regex("\\s+")).firstOrNull().orEmpty()
                    if (isSafePackageName(pkg)) {
                        list.add(
                            RroOverlayItem(
                                packageName = pkg,
                                targetPackage = currentTarget,
                                state = OverlayState.UNAVAILABLE,
                                isThemeOrDarkCandidate = isThemeCandidate(pkg)
                            )
                        )
                    }
                }
                !line.startsWith("[") && isSafePackageName(line) -> {
                    currentTarget = line
                }
            }
        }
        return list.sortedWith(
            compareByDescending<RroOverlayItem> { it.isThemeOrDarkCandidate }
                .thenBy { it.targetPackage }
                .thenBy { it.packageName }
        )
    }

    private fun isThemeCandidate(pkg: String): Boolean {
        val lower = pkg.lowercase(Locale.US)
        return themeKeywords.any { lower.contains(it) }
    }

    suspend fun setOverlayEnabled(
        backupStore: VisualRootBackupStore,
        packageName: String,
        enabled: Boolean
    ): SuCommandResult {
        if (!isSafePackageName(packageName)) {
            return RootBridgeManager.executeLoggedCommand(
                command = "cmd overlay invalid_package",
                allowWhenUnverified = false
            ).copy(stderr = "اسم حزمة غير صالح أمنياً: $packageName", exitCode = -4)
        }
        val cmd = if (enabled) "cmd overlay enable $packageName" else "cmd overlay disable $packageName"
        val res = RootBridgeManager.executeLoggedCommand(cmd)
        if (res.success) {
            if (enabled) backupStore.recordOverlayEnabledByApp(packageName)
            else backupStore.removeOverlayEnabledByApp(packageName)
        }
        return res
    }

    // ── 2. Display Scaling, Font Scale & Nav Bar ──

    suspend fun readDisplayScaleState(context: Context): DisplayScaleState {
        val densityRes = RootBridgeManager.executeLoggedCommand("wm density", allowWhenUnverified = false)
        val fontRes = RootBridgeManager.executeLoggedCommand("settings get system font_scale", allowWhenUnverified = false)
        val navRes = RootBridgeManager.executeLoggedCommand("settings get secure navigation_mode", allowWhenUnverified = false)

        var physical: Int? = null
        var override: Int? = null
        if (densityRes.stdout.isNotBlank()) {
            Regex("Physical density:\\s*(\\d+)").find(densityRes.stdout)?.groupValues?.get(1)?.toIntOrNull()?.let {
                physical = it
            }
            Regex("Override density:\\s*(\\d+)").find(densityRes.stdout)?.groupValues?.get(1)?.toIntOrNull()?.let {
                override = it
            }
        }
        if (physical == null) {
            physical = context.resources.displayMetrics.densityDpi
        }

        val fontScale = fontRes.stdout.toFloatOrNull()
            ?: context.resources.configuration.fontScale

        val navLabel = when (navRes.stdout.trim()) {
            "0" -> "3 أزرار"
            "1" -> "زريْن"
            "2" -> "إيماءات كاملة"
            else -> "غير مقروء"
        }

        return DisplayScaleState(
            physicalDensity = physical,
            overrideDensity = override,
            fontScale = fontScale.coerceIn(0.6f, 2.0f),
            navigationMode = navLabel,
            navBarHeightHint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "Overlays/الإيماءات" else "حسب النظام",
            statusNote = if (densityRes.success) "مقروء من wm density الحقيقي" else "يُعرض قياس Android الحالي (اربط بروت للقراءة والتعديل)"
        )
    }

    suspend fun applyFontScale(
        backupStore: VisualRootBackupStore,
        currentScale: Float,
        targetScale: Float
    ): SuCommandResult {
        backupStore.saveOriginalFontScaleIfUnset(String.format(Locale.US, "%.2f", currentScale))
        val clamped = targetScale.coerceIn(0.75f, 1.50f)
        val formatted = String.format(Locale.US, "%.2f", clamped)
        return RootBridgeManager.executeLoggedCommand("settings put system font_scale $formatted")
    }

    suspend fun applyDensity(
        backupStore: VisualRootBackupStore,
        currentDensityForBackup: Int?,
        targetDpi: Int
    ): SuCommandResult {
        backupStore.saveOriginalDensityIfUnset(currentDensityForBackup)
        val clamped = targetDpi.coerceIn(160, 640)
        return RootBridgeManager.executeLoggedCommand("wm density $clamped")
    }

    suspend fun resetDensity(): SuCommandResult =
        RootBridgeManager.executeLoggedCommand("wm density reset")

    suspend fun setNavigationMode(backupStore: VisualRootBackupStore, mode: Int): SuCommandResult {
        val safe = mode.coerceIn(0, 2)
        val prev = RootBridgeManager.executeLoggedCommand("settings get secure navigation_mode")
        if (prev.success && prev.stdout.isNotBlank() && prev.stdout != "null") {
            backupStore.saveOriginalSettingIfUnset("navigation_mode", prev.stdout.trim())
        }
        val overlayPkg = when (safe) {
            0 -> "com.android.internal.systemui.navbar.threebutton"
            1 -> "com.android.internal.systemui.navbar.twobutton"
            else -> "com.android.internal.systemui.navbar.gestural"
        }
        val overlayRes = RootBridgeManager.executeLoggedCommand("cmd overlay enable-exclusive --category $overlayPkg")
        val settingRes = RootBridgeManager.executeLoggedCommand("settings put secure navigation_mode $safe")
        return if (settingRes.success) settingRes else overlayRes
    }

    // ── 3. SystemUI Tweaks ──

    suspend fun readSystemUiTweaks(): SystemUiTweaksState {
        val blacklist = RootBridgeManager.executeLoggedCommand("settings get secure icon_blacklist").stdout
            .takeIf { it != "null" }.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val headsUp = RootBridgeManager.executeLoggedCommand("settings get global heads_up_notifications_enabled").stdout.trim() != "0"
        val lockShow = RootBridgeManager.executeLoggedCommand("settings get secure lock_screen_show_notifications").stdout.trim() != "0"
        val lockPriv = RootBridgeManager.executeLoggedCommand("settings get secure lock_screen_allow_private_notifications").stdout.trim() != "0"
        val pulse = RootBridgeManager.executeLoggedCommand("settings get system notification_light_pulse").stdout.trim() == "1"
        val anim = RootBridgeManager.executeLoggedCommand("settings get global animator_duration_scale").stdout
            .trim().takeIf { it.toFloatOrNull() != null } ?: "1.0"

        return SystemUiTweaksState(
            iconBlacklist = blacklist,
            headsUpEnabled = headsUp,
            lockScreenShowNotifs = lockShow,
            lockScreenPrivateNotifs = lockPriv,
            notifLightPulse = pulse,
            animatorScale = anim
        )
    }

    suspend fun setIconBlacklist(backupStore: VisualRootBackupStore, current: String, newSet: Set<String>): SuCommandResult {
        val allowed = blacklistableIcons.map { it.first }.toSet()
        val sanitized = newSet.filter { it in allowed }.sorted()
        backupStore.saveOriginalSettingIfUnset("icon_blacklist", current)
        val joined = sanitized.joinToString(",")
        return RootBridgeManager.executeLoggedCommand(
            if (joined.isEmpty()) "settings delete secure icon_blacklist"
            else "settings put secure icon_blacklist $joined"
        )
    }

    suspend fun setHeadsUp(backupStore: VisualRootBackupStore, prev: String, enabled: Boolean): SuCommandResult {
        backupStore.saveOriginalSettingIfUnset("heads_up_notifications_enabled", prev)
        return RootBridgeManager.executeLoggedCommand(
            "settings put global heads_up_notifications_enabled ${if (enabled) 1 else 0}"
        )
    }

    suspend fun setLockScreenNotifs(backupStore: VisualRootBackupStore, prev: String, enabled: Boolean): SuCommandResult {
        backupStore.saveOriginalSettingIfUnset("lock_screen_show_notifications", prev)
        return RootBridgeManager.executeLoggedCommand(
            "settings put secure lock_screen_show_notifications ${if (enabled) 1 else 0}"
        )
    }

    suspend fun setLockScreenPrivateNotifs(backupStore: VisualRootBackupStore, prev: String, enabled: Boolean): SuCommandResult {
        backupStore.saveOriginalSettingIfUnset("lock_screen_allow_private_notifications", prev)
        return RootBridgeManager.executeLoggedCommand(
            "settings put secure lock_screen_allow_private_notifications ${if (enabled) 1 else 0}"
        )
    }

    suspend fun setNotifLightPulse(backupStore: VisualRootBackupStore, prev: String, enabled: Boolean): SuCommandResult {
        backupStore.saveOriginalSettingIfUnset("notification_light_pulse", prev)
        return RootBridgeManager.executeLoggedCommand(
            "settings put system notification_light_pulse ${if (enabled) 1 else 0}"
        )
    }

    suspend fun setAnimationScale(backupStore: VisualRootBackupStore, prev: String, scale: Float): SuCommandResult {
        backupStore.saveOriginalSettingIfUnset("animator_duration_scale", prev)
        val fmt = String.format(Locale.US, "%.1f", scale.coerceIn(0f, 2.0f))
        RootBridgeManager.executeLoggedCommand("settings put global window_animation_scale $fmt")
        RootBridgeManager.executeLoggedCommand("settings put global transition_animation_scale $fmt")
        return RootBridgeManager.executeLoggedCommand("settings put global animator_duration_scale $fmt")
    }

    suspend fun restartSystemUiSafe(): SuCommandResult {
        val killallRes = RootBridgeManager.executeLoggedCommand("killall com.android.systemui")
        if (killallRes.success) return killallRes
        val pkillRes = RootBridgeManager.executeLoggedCommand("pkill -f com.android.systemui")
        if (pkillRes.success) return pkillRes
        return RootBridgeManager.executeLoggedCommand("am force-stop com.android.systemui")
    }

    // ── 5. Theme Sync (Impose NoorOS Identity Honestly) ──

    suspend fun syncThemeToSystem(
        backupStore: VisualRootBackupStore,
        pack: NoorThemePack,
        availableOverlays: List<RroOverlayItem>
    ): ThemeSyncReport {
        val accentHex = when (pack) {
            NoorThemePack.OLED_GOLD -> "d4af6a"
            NoorThemePack.NIGHT_EMERALD -> "34d399"
            NoorThemePack.HIGH_CONTRAST_MONO -> "e5e7eb"
            NoorThemePack.MIDNIGHT_SAPPHIRE -> "60a5fa"
            NoorThemePack.WARM_AMBER -> "f59e0b"
        }
        val prevJson = RootBridgeManager.executeLoggedCommand("settings get secure theme_customization_overlay_packages")
        if (prevJson.success && prevJson.stdout.isNotBlank() && prevJson.stdout != "null") {
            backupStore.saveOriginalSettingIfUnset("theme_customization_overlay_packages", prevJson.stdout.trim())
        }

        // First ensure system dark mode is on for OLED identity
        RootBridgeManager.setSystemDarkMode(true)

        // Android 12+ Material You / Monet seed color JSON (safe fixed preset)
        val monetJson = """'{"android.theme.customization.color_both":"1","android.theme.customization.color_source":"preset","android.theme.customization.system_palette":"$accentHex","android.theme.customization.accent_color":"$accentHex"}'"""
        val jsonRes = RootBridgeManager.executeLoggedCommand("settings put secure theme_customization_overlay_packages $monetJson")

        // Try enabling matching dark/theme overlays actually present on this device
        val packKeywords = when (pack) {
            NoorThemePack.OLED_GOLD -> listOf("gold", "amber", "sand", "black", "oled", "dark")
            NoorThemePack.NIGHT_EMERALD -> listOf("emerald", "green", "teal", "black", "oled", "dark")
            NoorThemePack.HIGH_CONTRAST_MONO -> listOf("mono", "gray", "grey", "black", "oled", "dark")
            NoorThemePack.MIDNIGHT_SAPPHIRE -> listOf("blue", "sapphire", "navy", "cyan", "black", "oled", "dark")
            NoorThemePack.WARM_AMBER -> listOf("amber", "orange", "gold", "warm", "black", "oled", "dark")
        }
        val candidates = availableOverlays.filter { item ->
            item.state == OverlayState.DISABLED &&
                packKeywords.any { kw -> item.packageName.lowercase(Locale.US).contains(kw) }
        }.take(3)

        var succeeded = 0
        for (item in candidates) {
            val res = setOverlayEnabled(backupStore, item.packageName, enabled = true)
            if (res.success) succeeded++
        }

        val summary = when {
            jsonRes.success && succeeded > 0 ->
                "تم تطبيق ألوان ${pack.arabicName} ومزامنة $succeeded تراكب نظام."
            jsonRes.success ->
                "تم إرسال لوحة ألوان ${pack.arabicName} عبر Monet/System (قد يتطلب إعادة تشغيل SystemUI؛ لم تتوفر تراكبات إضافية مطابقة)."
            succeeded > 0 ->
                "تم تفعيل $succeeded تراكب مطابق، لكن مفتاح ألوان النظام غير مدعوم على هذا الإصدار."
            else ->
                "غير مدعوم على هذا الجهاز (رفض النظام مفتاح التخصيص أو لم تتوفر صلاحية روت كافية)."
        }

        return ThemeSyncReport(
            themePack = pack,
            overlayJsonApplied = jsonRes.success,
            matchedOverlaysTried = candidates.size,
            matchedOverlaysSucceeded = succeeded,
            summaryMessage = summary
        )
    }

    // ── 6. Panic Rollback ──

    suspend fun performPanicRollback(backupStore: VisualRootBackupStore): Int {
        val snap = backupStore.load()
        var successCount = 0

        if (RootBridgeManager.executeLoggedCommand("wm density reset").success) successCount++

        val fontRestore = snap.originalFontScale?.toFloatOrNull()?.let {
            String.format(Locale.US, "%.2f", it.coerceIn(0.75f, 1.50f))
        } ?: "1.0"
        if (RootBridgeManager.executeLoggedCommand("settings put system font_scale $fontRestore").success) successCount++

        for (pkg in snap.enabledOverlaysByApp) {
            if (isSafePackageName(pkg)) {
                if (RootBridgeManager.executeLoggedCommand("cmd overlay disable $pkg").success) {
                    successCount++
                }
            }
        }

        snap.originalIconBlacklist?.let { orig ->
            val cmd = if (orig.isBlank() || orig == "null") "settings delete secure icon_blacklist"
            else "settings put secure icon_blacklist ${orig.replace(" ", "")}"
            if (RootBridgeManager.executeLoggedCommand(cmd).success) successCount++
        }
        snap.originalHeadsUp?.let {
            if (RootBridgeManager.executeLoggedCommand("settings put global heads_up_notifications_enabled ${if (it == "0") 0 else 1}").success) successCount++
        }
        snap.originalLockNotifs?.let {
            if (RootBridgeManager.executeLoggedCommand("settings put secure lock_screen_show_notifications ${if (it == "0") 0 else 1}").success) successCount++
        }
        snap.originalLockPrivateNotifs?.let {
            if (RootBridgeManager.executeLoggedCommand("settings put secure lock_screen_allow_private_notifications ${if (it == "0") 0 else 1}").success) successCount++
        }
        snap.originalNotifPulse?.let {
            if (RootBridgeManager.executeLoggedCommand("settings put system notification_light_pulse ${if (it == "1") 1 else 0}").success) successCount++
        }
        snap.originalAnimatorScale?.toFloatOrNull()?.let { sc ->
            val fmt = String.format(Locale.US, "%.1f", sc.coerceIn(0f, 2f))
            RootBridgeManager.executeLoggedCommand("settings put global window_animation_scale $fmt")
            RootBridgeManager.executeLoggedCommand("settings put global transition_animation_scale $fmt")
            if (RootBridgeManager.executeLoggedCommand("settings put global animator_duration_scale $fmt").success) successCount++
        }
        snap.originalThemeOverlayJson?.let {
            if (it == "null" || it.isBlank()) {
                RootBridgeManager.executeLoggedCommand("settings delete secure theme_customization_overlay_packages")
            }
        }
        snap.originalNavMode?.toIntOrNull()?.let { mode ->
            RootBridgeManager.executeLoggedCommand("settings put secure navigation_mode ${mode.coerceIn(0, 2)}")
        }

        backupStore.clearAll()
        return successCount
    }
}
