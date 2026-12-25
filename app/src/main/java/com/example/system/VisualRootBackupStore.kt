package com.example.system

import android.content.Context

data class VisualRootBackupSnapshot(
    val hasSnapshot: Boolean = false,
    val originalDensity: Int? = null,
    val originalFontScale: String? = null,
    val originalIconBlacklist: String? = null,
    val originalHeadsUp: String? = null,
    val originalLockNotifs: String? = null,
    val originalLockPrivateNotifs: String? = null,
    val originalNotifPulse: String? = null,
    val originalAnimatorScale: String? = null,
    val originalThemeOverlayJson: String? = null,
    val originalNavMode: String? = null,
    val enabledOverlaysByApp: Set<String> = emptySet(),
    val savedAtMillis: Long = 0L
)

/**
 * Persists the device's original display/SystemUI values before NoorOS modifies them
 * so Panic Rollback and the 15-second auto-revert timer always restore authentic state.
 */
class VisualRootBackupStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): VisualRootBackupSnapshot {
        val has = prefs.getBoolean(KEY_HAS_SNAPSHOT, false)
        val densityVal = if (prefs.contains(KEY_ORIG_DENSITY)) prefs.getInt(KEY_ORIG_DENSITY, -1).takeIf { it > 0 } else null
        return VisualRootBackupSnapshot(
            hasSnapshot = has,
            originalDensity = densityVal,
            originalFontScale = prefs.getString(KEY_ORIG_FONT_SCALE, null),
            originalIconBlacklist = prefs.getString(KEY_ORIG_ICON_BLACKLIST, null),
            originalHeadsUp = prefs.getString(KEY_ORIG_HEADS_UP, null),
            originalLockNotifs = prefs.getString(KEY_ORIG_LOCK_NOTIFS, null),
            originalLockPrivateNotifs = prefs.getString(KEY_ORIG_LOCK_PRIVATE, null),
            originalNotifPulse = prefs.getString(KEY_ORIG_NOTIF_PULSE, null),
            originalAnimatorScale = prefs.getString(KEY_ORIG_ANIM_SCALE, null),
            originalThemeOverlayJson = prefs.getString(KEY_ORIG_THEME_JSON, null),
            originalNavMode = prefs.getString(KEY_ORIG_NAV_MODE, null),
            enabledOverlaysByApp = prefs.getStringSet(KEY_ENABLED_OVERLAYS, emptySet()).orEmpty().toSet(),
            savedAtMillis = prefs.getLong(KEY_SAVED_AT, 0L)
        )
    }

    fun saveOriginalDensityIfUnset(density: Int?) {
        if (density != null && density > 0 && !prefs.contains(KEY_ORIG_DENSITY)) {
            prefs.edit()
                .putInt(KEY_ORIG_DENSITY, density)
                .putBoolean(KEY_HAS_SNAPSHOT, true)
                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                .apply()
        }
    }

    fun saveOriginalFontScaleIfUnset(scale: String) {
        if (!prefs.contains(KEY_ORIG_FONT_SCALE)) {
            prefs.edit()
                .putString(KEY_ORIG_FONT_SCALE, scale)
                .putBoolean(KEY_HAS_SNAPSHOT, true)
                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                .apply()
        }
    }

    fun saveOriginalSettingIfUnset(key: String, value: String) {
        val prefKey = when (key) {
            "icon_blacklist" -> KEY_ORIG_ICON_BLACKLIST
            "heads_up_notifications_enabled" -> KEY_ORIG_HEADS_UP
            "lock_screen_show_notifications" -> KEY_ORIG_LOCK_NOTIFS
            "lock_screen_allow_private_notifications" -> KEY_ORIG_LOCK_PRIVATE
            "notification_light_pulse" -> KEY_ORIG_NOTIF_PULSE
            "animator_duration_scale" -> KEY_ORIG_ANIM_SCALE
            "theme_customization_overlay_packages" -> KEY_ORIG_THEME_JSON
            "navigation_mode" -> KEY_ORIG_NAV_MODE
            else -> return
        }
        if (!prefs.contains(prefKey)) {
            prefs.edit()
                .putString(prefKey, value)
                .putBoolean(KEY_HAS_SNAPSHOT, true)
                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                .apply()
        }
    }

    fun recordOverlayEnabledByApp(packageName: String) {
        val current = prefs.getStringSet(KEY_ENABLED_OVERLAYS, emptySet()).orEmpty().toMutableSet()
        current.add(packageName)
        prefs.edit()
            .putStringSet(KEY_ENABLED_OVERLAYS, current)
            .putBoolean(KEY_HAS_SNAPSHOT, true)
            .putLong(KEY_SAVED_AT, System.currentTimeMillis())
            .apply()
    }

    fun removeOverlayEnabledByApp(packageName: String) {
        val current = prefs.getStringSet(KEY_ENABLED_OVERLAYS, emptySet()).orEmpty().toMutableSet()
        if (current.remove(packageName)) {
            prefs.edit().putStringSet(KEY_ENABLED_OVERLAYS, current).apply()
        }
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "noor_visual_root_backup"
        private const val KEY_HAS_SNAPSHOT = "has_snapshot"
        private const val KEY_ORIG_DENSITY = "orig_density"
        private const val KEY_ORIG_FONT_SCALE = "orig_font_scale"
        private const val KEY_ORIG_ICON_BLACKLIST = "orig_icon_blacklist"
        private const val KEY_ORIG_HEADS_UP = "orig_heads_up"
        private const val KEY_ORIG_LOCK_NOTIFS = "orig_lock_notifs"
        private const val KEY_ORIG_LOCK_PRIVATE = "orig_lock_private"
        private const val KEY_ORIG_NOTIF_PULSE = "orig_notif_pulse"
        private const val KEY_ORIG_ANIM_SCALE = "orig_anim_scale"
        private const val KEY_ORIG_THEME_JSON = "orig_theme_json"
        private const val KEY_ORIG_NAV_MODE = "orig_nav_mode"
        private const val KEY_ENABLED_OVERLAYS = "enabled_overlays"
        private const val KEY_SAVED_AT = "saved_at"
    }
}
