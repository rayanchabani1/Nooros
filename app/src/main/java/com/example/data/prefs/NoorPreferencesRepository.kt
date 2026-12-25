package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.DhikrCategory
import com.example.prayer.CalculationMethod
import com.example.prayer.PrayerCities
import com.example.ui.theme.NoorThemePack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.noorDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_os_prefs")

enum class IconRenderMode(val id: String, val arabicName: String, val description: String) {
    CACHED_SYSTEM("cached_system", "الأيقونات الرسمية الحقيقية", "عرض أيقونة كل تطبيق الرسمية بدقة عالية وتخزين ذكي"),
    VECTOR_MONO("vector_mono", "أيقونات متجهة خفيفة", "أقل استهلاك للذاكرة للأجهزة الضعيفة جداً");

    companion object {
        fun fromId(id: String?): IconRenderMode =
            entries.firstOrNull { it.id == id } ?: CACHED_SYSTEM
    }
}

enum class AppSortMode(val id: String, val arabicLabel: String) {
    SMART_TIME("smart_time", "الأكثر استخداماً والوقت"),
    MOST_USED_TODAY("most_used_today", "الأكثر اليوم"),
    ALPHABETICAL("alphabetical", "أبجدياً"),
    RECENTLY_INSTALLED("recently_installed", "الأحدث تثبيتاً");

    companion object {
        fun fromId(id: String?): AppSortMode =
            entries.firstOrNull { it.id == id } ?: SMART_TIME
    }
}

enum class FocusOverrideMode(val id: String) {
    AUTO("auto"),
    FORCE_ON("force_on"),
    FORCE_OFF("force_off");

    companion object {
        fun fromId(id: String?): FocusOverrideMode =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

data class NoorSettings(
    val themePack: NoorThemePack = NoorThemePack.OLED_GOLD,
    val iconRenderMode: IconRenderMode = IconRenderMode.CACHED_SYSTEM,
    val appSortMode: AppSortMode = AppSortMode.SMART_TIME,
    val use24HourClock: Boolean = true,
    val showSeconds: Boolean = true,
    val cityId: String = PrayerCities.presets.first().id,
    val customLatitude: Double? = null,
    val customLongitude: Double? = null,
    val customLocationLabel: String? = null,
    val calculationMethod: CalculationMethod = CalculationMethod.UMM_AL_QURA,
    val focusMinutesBeforeAzan: Int = 10,
    val focusOverride: FocusOverrideMode = FocusOverrideMode.AUTO,
    val azanSoundEnabled: Boolean = true,
    val idleTimeoutSeconds: Int = 0, // Off by default when actively browsing apps, user can set 15s-2m
    val dhikrRotationSeconds: Int = 9,
    val idleDimLevel: Float = 0.78f,
    val autoPlayRadioInIdle: Boolean = false,
    val dhikrCategory: DhikrCategory = DhikrCategory.ALL,
    val selectedStationId: String = "makkah_quran",
    val hideUnusedApps: Boolean = false, // Show ALL apps first by default!
    val lockPinHash: String? = null,
    val lockPinSalt: String? = null,
    val useDeviceCredential: Boolean = false,
    val smartFoldersSeeded: Boolean = false
) {
    val hasAppLockConfigured: Boolean
        get() = (!lockPinHash.isNullOrBlank() && !lockPinSalt.isNullOrBlank()) || useDeviceCredential
}

class NoorPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_PACK = stringPreferencesKey("theme_pack")
        val ICON_MODE = stringPreferencesKey("icon_mode_v2")
        val APP_SORT_MODE = stringPreferencesKey("app_sort_mode")
        val USE_24H = booleanPreferencesKey("use_24h")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val CITY_ID = stringPreferencesKey("city_id")
        val CUSTOM_LAT = doublePreferencesKey("custom_lat")
        val CUSTOM_LNG = doublePreferencesKey("custom_lng")
        val CUSTOM_LABEL = stringPreferencesKey("custom_label")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val FOCUS_OVERRIDE = stringPreferencesKey("focus_override")
        val AZAN_SOUND = booleanPreferencesKey("azan_sound")
        val IDLE_TIMEOUT = intPreferencesKey("idle_timeout_v2")
        val DHIKR_INTERVAL = intPreferencesKey("dhikr_interval")
        val IDLE_DIM = floatPreferencesKey("idle_dim")
        val AUTO_RADIO_IDLE = booleanPreferencesKey("auto_radio_idle")
        val DHIKR_CATEGORY = stringPreferencesKey("dhikr_category")
        val STATION_ID = stringPreferencesKey("station_id")
        val HIDE_UNUSED = booleanPreferencesKey("hide_unused_v2")
        val LOCK_PIN_HASH = stringPreferencesKey("lock_pin_hash")
        val LOCK_PIN_SALT = stringPreferencesKey("lock_pin_salt")
        val USE_DEVICE_CRED = booleanPreferencesKey("use_device_cred")
        val FOLDERS_SEEDED = booleanPreferencesKey("smart_folders_seeded")
    }

    val settingsFlow: Flow<NoorSettings> = context.noorDataStore.data.map { prefs ->
        NoorSettings(
            themePack = NoorThemePack.fromId(prefs[Keys.THEME_PACK]),
            iconRenderMode = IconRenderMode.fromId(prefs[Keys.ICON_MODE]),
            appSortMode = AppSortMode.fromId(prefs[Keys.APP_SORT_MODE]),
            use24HourClock = prefs[Keys.USE_24H] ?: true,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: true,
            cityId = prefs[Keys.CITY_ID] ?: PrayerCities.presets.first().id,
            customLatitude = prefs[Keys.CUSTOM_LAT],
            customLongitude = prefs[Keys.CUSTOM_LNG],
            customLocationLabel = prefs[Keys.CUSTOM_LABEL],
            calculationMethod = CalculationMethod.fromId(prefs[Keys.CALC_METHOD]),
            focusMinutesBeforeAzan = prefs[Keys.FOCUS_MINUTES] ?: 10,
            focusOverride = FocusOverrideMode.fromId(prefs[Keys.FOCUS_OVERRIDE]),
            azanSoundEnabled = prefs[Keys.AZAN_SOUND] ?: true,
            idleTimeoutSeconds = prefs[Keys.IDLE_TIMEOUT] ?: 0,
            dhikrRotationSeconds = prefs[Keys.DHIKR_INTERVAL] ?: 9,
            idleDimLevel = prefs[Keys.IDLE_DIM] ?: 0.78f,
            autoPlayRadioInIdle = prefs[Keys.AUTO_RADIO_IDLE] ?: false,
            dhikrCategory = DhikrCategory.fromId(prefs[Keys.DHIKR_CATEGORY]),
            selectedStationId = prefs[Keys.STATION_ID] ?: "makkah_quran",
            hideUnusedApps = prefs[Keys.HIDE_UNUSED] ?: false,
            lockPinHash = prefs[Keys.LOCK_PIN_HASH],
            lockPinSalt = prefs[Keys.LOCK_PIN_SALT],
            useDeviceCredential = prefs[Keys.USE_DEVICE_CRED] ?: false,
            smartFoldersSeeded = prefs[Keys.FOLDERS_SEEDED] ?: false
        )
    }

    suspend fun setThemePack(pack: NoorThemePack) {
        context.noorDataStore.edit { it[Keys.THEME_PACK] = pack.id }
    }

    suspend fun setIconRenderMode(mode: IconRenderMode) {
        context.noorDataStore.edit { it[Keys.ICON_MODE] = mode.id }
    }

    suspend fun setAppSortMode(mode: AppSortMode) {
        context.noorDataStore.edit { it[Keys.APP_SORT_MODE] = mode.id }
    }

    suspend fun setUse24HourClock(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.USE_24H] = enabled }
    }

    suspend fun setShowSeconds(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.SHOW_SECONDS] = enabled }
    }

    suspend fun setCity(cityId: String, method: CalculationMethod) {
        context.noorDataStore.edit {
            it[Keys.CITY_ID] = cityId
            it[Keys.CALC_METHOD] = method.id
            it.remove(Keys.CUSTOM_LAT)
            it.remove(Keys.CUSTOM_LNG)
            it.remove(Keys.CUSTOM_LABEL)
        }
    }

    suspend fun setCustomCoordinates(lat: Double, lng: Double, label: String) {
        context.noorDataStore.edit {
            it[Keys.CUSTOM_LAT] = lat
            it[Keys.CUSTOM_LNG] = lng
            it[Keys.CUSTOM_LABEL] = label
        }
    }

    suspend fun setCalculationMethod(method: CalculationMethod) {
        context.noorDataStore.edit { it[Keys.CALC_METHOD] = method.id }
    }

    suspend fun setFocusMinutesBeforeAzan(minutes: Int) {
        context.noorDataStore.edit { it[Keys.FOCUS_MINUTES] = minutes.coerceIn(5, 30) }
    }

    suspend fun setFocusOverride(mode: FocusOverrideMode) {
        context.noorDataStore.edit { it[Keys.FOCUS_OVERRIDE] = mode.id }
    }

    suspend fun setAzanSoundEnabled(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.AZAN_SOUND] = enabled }
    }

    suspend fun setIdleTimeoutSeconds(seconds: Int) {
        context.noorDataStore.edit { it[Keys.IDLE_TIMEOUT] = seconds }
    }

    suspend fun setDhikrRotationSeconds(seconds: Int) {
        context.noorDataStore.edit { it[Keys.DHIKR_INTERVAL] = seconds.coerceIn(5, 30) }
    }

    suspend fun setIdleDimLevel(level: Float) {
        context.noorDataStore.edit { it[Keys.IDLE_DIM] = level.coerceIn(0.35f, 1.0f) }
    }

    suspend fun setAutoPlayRadioInIdle(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.AUTO_RADIO_IDLE] = enabled }
    }

    suspend fun setDhikrCategory(category: DhikrCategory) {
        context.noorDataStore.edit { it[Keys.DHIKR_CATEGORY] = category.id }
    }

    suspend fun setSelectedStationId(stationId: String) {
        context.noorDataStore.edit { it[Keys.STATION_ID] = stationId }
    }

    suspend fun setHideUnusedApps(hide: Boolean) {
        context.noorDataStore.edit { it[Keys.HIDE_UNUSED] = hide }
    }

    suspend fun setLockPin(hash: String, salt: String) {
        context.noorDataStore.edit {
            it[Keys.LOCK_PIN_HASH] = hash
            it[Keys.LOCK_PIN_SALT] = salt
        }
    }

    suspend fun clearLockPin() {
        context.noorDataStore.edit {
            it.remove(Keys.LOCK_PIN_HASH)
            it.remove(Keys.LOCK_PIN_SALT)
            it[Keys.USE_DEVICE_CRED] = false
        }
    }

    suspend fun setUseDeviceCredential(enabled: Boolean) {
        context.noorDataStore.edit { it[Keys.USE_DEVICE_CRED] = enabled }
    }

    suspend fun setSmartFoldersSeeded(seeded: Boolean) {
        context.noorDataStore.edit { it[Keys.FOLDERS_SEEDED] = seeded }
    }
}
