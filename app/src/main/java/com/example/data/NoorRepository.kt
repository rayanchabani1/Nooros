package com.example.data

import android.app.ActivityManager
import android.content.Context
import com.example.data.local.AppUsageEntity
import com.example.data.local.CachedPrayerDayEntity
import com.example.data.local.DefaultDhikrSeed
import com.example.data.local.DhikrCategory
import com.example.data.local.DhikrEntity
import com.example.data.local.NoorDatabase
import com.example.data.local.PrayerLogEntity
import com.example.data.local.QuickNoteEntity
import com.example.data.local.SmartFolderAppCrossRef
import com.example.data.local.SmartFolderEntity
import com.example.data.prefs.NoorPreferencesRepository
import com.example.data.prefs.NoorSettings
import com.example.launcher.AppCategory
import com.example.launcher.InstalledApp
import com.example.launcher.InstalledAppsRepository
import com.example.prayer.DailyPrayerSchedule
import com.example.prayer.PrayerCities
import com.example.prayer.PrayerEntry
import com.example.prayer.PrayerName
import com.example.prayer.PrayerTimeCalculator
import com.example.system.SystemTelemetryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

data class SystemHealthSnapshot(
    val usedAppRamMb: Long,
    val maxAppRamMb: Long,
    val deviceFreeRamMb: Long,
    val deviceTotalRamMb: Long,
    val iconCacheKb: Int,
    val iconCacheBudgetMb: Int,
    val iconCacheCount: Int,
    val cachedPrayerDays: Int,
    val cachedDhikrCount: Int,
    val trackedAppsCount: Int,
    val exactAlarmReady: Boolean,
    val isDefaultLauncher: Boolean
)

class NoorRepository(
    private val context: Context,
    private val database: NoorDatabase,
    val prefs: NoorPreferencesRepository,
    val appsRepo: InstalledAppsRepository,
    val telemetry: SystemTelemetryProvider
) {
    private val dhikrDao = database.dhikrDao()
    private val appUsageDao = database.appUsageDao()
    private val prayerCacheDao = database.prayerCacheDao()
    private val folderDao = database.smartFolderDao()
    private val prayerLogDao = database.prayerLogDao()
    private val quickNoteDao = database.quickNoteDao()

    val allDhikrFlow: Flow<List<DhikrEntity>> = dhikrDao.observeAll()
    val allUsageFlow: Flow<List<AppUsageEntity>> = appUsageDao.observeAll()
    val allFoldersFlow: Flow<List<SmartFolderEntity>> = folderDao.observeFolders()
    val allFolderAppsFlow: Flow<List<SmartFolderAppCrossRef>> = folderDao.observeFolderApps()
    val recentPrayerLogsFlow: Flow<List<PrayerLogEntity>> = prayerLogDao.observeRecentLogs()
    val lifetimeTasbihFlow: Flow<Int> = prayerLogDao.observeLifetimeTasbih()
    val quickNotesFlow: Flow<List<QuickNoteEntity>> = quickNoteDao.observeNotes()
    val cachedPrayerDaysCountFlow: Flow<Int> = prayerCacheDao.observeCount()
    val settingsFlow: Flow<NoorSettings> = prefs.settingsFlow

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dhikrDao.count() == 0) {
            dhikrDao.insertAll(DefaultDhikrSeed.items())
        }
    }

    /**
     * Creates helpful starter Smart Folders ONLY for categories that contain real installed apps on this device.
     */
    suspend fun ensureStarterFoldersIfNeeded(installedApps: List<InstalledApp>, alreadySeeded: Boolean) =
        withContext(Dispatchers.IO) {
            if (alreadySeeded || folderDao.countFolders() > 0 || installedApps.isEmpty()) return@withContext
            val grouped = installedApps.groupBy { it.category }
            val candidates = listOf(
                Triple(AppCategory.ESSENTIAL, "الأساسيات", "essential"),
                Triple(AppCategory.WORK, "العمل والأدوات", "work"),
                Triple(AppCategory.SOCIAL, "التواصل", "social"),
                Triple(AppCategory.RELIGION, "أذكار ودين", "religion"),
                Triple(AppCategory.GAMES, "الترفيه", "games")
            )
            var order = 0
            for ((cat, label, iconKey) in candidates) {
                val appsInCat = grouped[cat].orEmpty()
                if (appsInCat.isNotEmpty()) {
                    val folderId = folderDao.insertFolder(
                        SmartFolderEntity(
                            name = label,
                            iconKey = iconKey,
                            autoCategoryId = cat.id,
                            sortOrder = order++
                        )
                    ).toInt()
                    folderDao.insertFolderApps(
                        appsInCat.map { SmartFolderAppCrossRef(folderId, it.packageName) }
                    )
                }
            }
            prefs.setSmartFoldersSeeded(true)
        }

    suspend fun createSmartFolder(
        name: String,
        iconKey: String,
        autoCategoryId: String?,
        manualPackages: Set<String>
    ): Int = withContext(Dispatchers.IO) {
        val order = folderDao.countFolders()
        val id = folderDao.insertFolder(
            SmartFolderEntity(
                name = name.trim(),
                iconKey = iconKey,
                autoCategoryId = autoCategoryId,
                sortOrder = order
            )
        ).toInt()
        if (manualPackages.isNotEmpty()) {
            folderDao.insertFolderApps(
                manualPackages.map { SmartFolderAppCrossRef(id, it) }
            )
        }
        id
    }

    suspend fun updateSmartFolder(
        folder: SmartFolderEntity,
        manualPackages: Set<String>? = null
    ) = withContext(Dispatchers.IO) {
        folderDao.updateFolder(folder)
        if (manualPackages != null) {
            folderDao.clearFolderApps(folder.id)
            if (manualPackages.isNotEmpty()) {
                folderDao.insertFolderApps(
                    manualPackages.map { SmartFolderAppCrossRef(folder.id, it) }
                )
            }
        }
    }

    suspend fun deleteSmartFolder(folderId: Int) = withContext(Dispatchers.IO) {
        folderDao.clearFolderApps(folderId)
        folderDao.deleteFolder(folderId)
    }

    suspend fun addAppToFolder(folderId: Int, packageName: String) = withContext(Dispatchers.IO) {
        folderDao.insertFolderApp(SmartFolderAppCrossRef(folderId, packageName))
    }

    suspend fun removeAppFromFolder(folderId: Int, packageName: String) = withContext(Dispatchers.IO) {
        folderDao.removeFolderApp(folderId, packageName)
    }

    suspend fun addCustomDhikr(text: String, category: DhikrCategory, targetCount: Int, reference: String) {
        dhikrDao.insert(
            DhikrEntity(
                text = text.trim(),
                category = if (category == DhikrCategory.ALL) DhikrCategory.TASBIH.id else category.id,
                targetCount = targetCount.coerceIn(1, 1000),
                reference = reference.trim().ifEmpty { "ذكر مخصص" },
                isCustom = true
            )
        )
    }

    suspend fun deleteDhikr(id: Int) = dhikrDao.deleteById(id)

    suspend fun resetDefaultDhikr() = withContext(Dispatchers.IO) {
        dhikrDao.deleteDefaults()
        dhikrDao.insertAll(DefaultDhikrSeed.items())
    }

    suspend fun recordAppLaunch(packageName: String) = withContext(Dispatchers.IO) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val existing = appUsageDao.getByPackage(packageName) ?: AppUsageEntity(packageName = packageName)
        val updated = existing.copy(
            launchCount = existing.launchCount + 1,
            morningCount = existing.morningCount + if (hour in 5..11) 1 else 0,
            afternoonCount = existing.afternoonCount + if (hour in 12..17) 1 else 0,
            eveningCount = existing.eveningCount + if (hour >= 18 || hour < 5) 1 else 0,
            lastLaunchedAt = System.currentTimeMillis()
        )
        appUsageDao.upsert(updated)
    }

    suspend fun togglePinDock(packageName: String) = withContext(Dispatchers.IO) {
        val existing = appUsageDao.getByPackage(packageName) ?: AppUsageEntity(packageName = packageName)
        appUsageDao.upsert(existing.copy(isPinnedDock = !existing.isPinnedDock))
    }

    suspend fun setAppHidden(packageName: String, hidden: Boolean) = withContext(Dispatchers.IO) {
        val existing = appUsageDao.getByPackage(packageName) ?: AppUsageEntity(packageName = packageName)
        appUsageDao.upsert(existing.copy(isHidden = hidden))
    }

    suspend fun setAppLocked(packageName: String, locked: Boolean) = withContext(Dispatchers.IO) {
        val existing = appUsageDao.getByPackage(packageName) ?: AppUsageEntity(packageName = packageName)
        appUsageDao.upsert(existing.copy(isLocked = locked))
    }

    suspend fun togglePrayerLogged(prayer: PrayerName) = withContext(Dispatchers.IO) {
        if (!prayer.isObligatory) return@withContext
        val key = todayDateKey()
        val current = prayerLogDao.getLog(key) ?: PrayerLogEntity(dateKey = key)
        val updated = when (prayer) {
            PrayerName.FAJR -> current.copy(fajrDone = !current.fajrDone)
            PrayerName.DHUHR -> current.copy(dhuhrDone = !current.dhuhrDone)
            PrayerName.ASR -> current.copy(asrDone = !current.asrDone)
            PrayerName.MAGHRIB -> current.copy(maghribDone = !current.maghribDone)
            PrayerName.ISHA -> current.copy(ishaDone = !current.ishaDone)
            PrayerName.SUNRISE -> current
        }
        prayerLogDao.upsert(updated)
    }

    suspend fun recordTasbihTap() = withContext(Dispatchers.IO) {
        val key = todayDateKey()
        val current = prayerLogDao.getLog(key) ?: PrayerLogEntity(dateKey = key)
        prayerLogDao.upsert(current.copy(tasbihTotal = current.tasbihTotal + 1))
    }

    suspend fun saveQuickNote(content: String, existingId: Int = 0) = withContext(Dispatchers.IO) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return@withContext
        quickNoteDao.upsert(
            QuickNoteEntity(
                id = existingId,
                content = trimmed,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteQuickNote(id: Int) = withContext(Dispatchers.IO) {
        quickNoteDao.deleteById(id)
    }

    fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    suspend fun refreshMonthlyPrayerCache(settings: NoorSettings): Int = withContext(Dispatchers.IO) {
        val (lat, lng, cityKey) = resolveCoordinates(settings)
        val method = settings.calculationMethod
        val entries = mutableListOf<CachedPrayerDayEntity>()
        val base = Calendar.getInstance()
        for (offset in 0 until 30) {
            val day = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val schedule = PrayerTimeCalculator.calculateSchedule(day, lat, lng, cityKey, method)
            entries.add(schedule.toEntity())
        }
        prayerCacheDao.clearAll()
        prayerCacheDao.upsertAll(entries)
        entries.size
    }

    suspend fun getDaySchedule(settings: NoorSettings, dayOffset: Int): DailyPrayerSchedule = withContext(Dispatchers.IO) {
        val (lat, lng, cityKey) = resolveCoordinates(settings)
        val method = settings.calculationMethod
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
        val dateKey = String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val cached = prayerCacheDao.getDay(dateKey, cityKey, method.id)
        if (cached != null) {
            cached.toSchedule(cal)
        } else {
            val computed = PrayerTimeCalculator.calculateSchedule(cal, lat, lng, cityKey, method)
            prayerCacheDao.upsertAll(listOf(computed.toEntity()))
            computed
        }
    }

    suspend fun buildSystemHealth(exactAlarmReady: Boolean): SystemHealthSnapshot = withContext(Dispatchers.IO) {
        val runtime = Runtime.getRuntime()
        val usedAppMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)).coerceAtLeast(1L)
        val maxAppMb = (runtime.maxMemory() / (1024 * 1024)).coerceAtLeast(64L)

        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        SystemHealthSnapshot(
            usedAppRamMb = usedAppMb,
            maxAppRamMb = maxAppMb,
            deviceFreeRamMb = memInfo.availMem / (1024 * 1024),
            deviceTotalRamMb = (memInfo.totalMem / (1024 * 1024)).coerceAtLeast(1L),
            iconCacheKb = appsRepo.iconCacheSizeKb(),
            iconCacheBudgetMb = appsRepo.iconCacheBudgetMb(),
            iconCacheCount = appsRepo.iconCacheCount(),
            cachedPrayerDays = 0,
            cachedDhikrCount = dhikrDao.count(),
            trackedAppsCount = appUsageDao.count(),
            exactAlarmReady = exactAlarmReady,
            isDefaultLauncher = appsRepo.isDefaultLauncher()
        )
    }

    suspend fun clearCaches(): Int = withContext(Dispatchers.IO) {
        appsRepo.clearIconCache()
    }

    fun resolveCoordinates(settings: NoorSettings): Triple<Double, Double, String> {
        val lat = settings.customLatitude
        val lng = settings.customLongitude
        if (lat != null && lng != null) {
            val key = String.format(Locale.US, "gps_%.2f_%.2f", lat, lng)
            return Triple(lat, lng, key)
        }
        val city = PrayerCities.byId(settings.cityId)
        return Triple(city.latitude, city.longitude, city.id)
    }

    fun resolveLocationName(settings: NoorSettings): String {
        return settings.customLocationLabel ?: PrayerCities.byId(settings.cityId).arabicName
    }

    private fun DailyPrayerSchedule.toEntity(): CachedPrayerDayEntity {
        fun minutesOf(name: PrayerName): Int = prayers.first { it.name == name }.minutesFromMidnight
        return CachedPrayerDayEntity(
            dateKey = dateKey,
            cityId = cityId,
            methodId = methodId,
            fajrMinutes = minutesOf(PrayerName.FAJR),
            sunriseMinutes = minutesOf(PrayerName.SUNRISE),
            dhuhrMinutes = minutesOf(PrayerName.DHUHR),
            asrMinutes = minutesOf(PrayerName.ASR),
            maghribMinutes = minutesOf(PrayerName.MAGHRIB),
            ishaMinutes = minutesOf(PrayerName.ISHA),
            hijriDisplay = hijriDisplay
        )
    }

    private fun CachedPrayerDayEntity.toSchedule(calendar: Calendar): DailyPrayerSchedule {
        val dayStart = (calendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        fun entry(name: PrayerName, min: Int): PrayerEntry = PrayerEntry(
            name = name,
            minutesFromMidnight = min,
            timeEpochMillis = dayStart + min * 60_000L
        )

        return DailyPrayerSchedule(
            dateKey = dateKey,
            cityId = cityId,
            methodId = methodId,
            prayers = listOf(
                entry(PrayerName.FAJR, fajrMinutes),
                entry(PrayerName.SUNRISE, sunriseMinutes),
                entry(PrayerName.DHUHR, dhuhrMinutes),
                entry(PrayerName.ASR, asrMinutes),
                entry(PrayerName.MAGHRIB, maghribMinutes),
                entry(PrayerName.ISHA, ishaMinutes)
            ),
            hijriDisplay = hijriDisplay,
            gregorianDisplay = PrayerTimeCalculator.formatGregorianDate(calendar)
        )
    }
}
