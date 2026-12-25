package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DhikrDao {
    @Query("SELECT * FROM dhikr_items ORDER BY isCustom DESC, id ASC")
    fun observeAll(): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM dhikr_items WHERE category = :category ORDER BY isCustom DESC, id ASC")
    fun observeByCategory(category: String): Flow<List<DhikrEntity>>

    @Query("SELECT COUNT(*) FROM dhikr_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DhikrEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DhikrEntity): Long

    @Update
    suspend fun update(item: DhikrEntity)

    @Query("DELETE FROM dhikr_items WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM dhikr_items WHERE isCustom = 0")
    suspend fun deleteDefaults()
}

@Dao
interface AppUsageDao {
    @Query("SELECT * FROM app_usage ORDER BY launchCount DESC, lastLaunchedAt DESC")
    fun observeAll(): Flow<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AppUsageEntity)

    @Query("SELECT COUNT(*) FROM app_usage")
    suspend fun count(): Int

    @Query("DELETE FROM app_usage")
    suspend fun clearAll()
}

@Dao
interface PrayerCacheDao {
    @Query("SELECT * FROM cached_prayer_days WHERE dateKey = :dateKey AND cityId = :cityId AND methodId = :methodId LIMIT 1")
    suspend fun getDay(dateKey: String, cityId: String, methodId: String): CachedPrayerDayEntity?

    @Query("SELECT COUNT(*) FROM cached_prayer_days")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(days: List<CachedPrayerDayEntity>)

    @Query("DELETE FROM cached_prayer_days")
    suspend fun clearAll()
}

@Dao
interface SmartFolderDao {
    @Query("SELECT * FROM smart_folders ORDER BY sortOrder ASC, id ASC")
    fun observeFolders(): Flow<List<SmartFolderEntity>>

    @Query("SELECT * FROM smart_folder_apps")
    fun observeFolderApps(): Flow<List<SmartFolderAppCrossRef>>

    @Query("SELECT COUNT(*) FROM smart_folders")
    suspend fun countFolders(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: SmartFolderEntity): Long

    @Update
    suspend fun updateFolder(folder: SmartFolderEntity)

    @Query("DELETE FROM smart_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Int)

    @Query("DELETE FROM smart_folder_apps WHERE folderId = :folderId")
    suspend fun clearFolderApps(folderId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderApp(crossRef: SmartFolderAppCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderApps(crossRefs: List<SmartFolderAppCrossRef>)

    @Query("DELETE FROM smart_folder_apps WHERE folderId = :folderId AND packageName = :packageName")
    suspend fun removeFolderApp(folderId: Int, packageName: String)
}

@Dao
interface PrayerLogDao {
    @Query("SELECT * FROM prayer_logs ORDER BY dateKey DESC LIMIT 30")
    fun observeRecentLogs(): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getLog(dateKey: String): PrayerLogEntity?

    @Query("SELECT COALESCE(SUM(tasbihTotal), 0) FROM prayer_logs")
    fun observeLifetimeTasbih(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: PrayerLogEntity)
}

@Dao
interface QuickNoteDao {
    @Query("SELECT * FROM quick_notes ORDER BY updatedAt DESC LIMIT 20")
    fun observeNotes(): Flow<List<QuickNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: QuickNoteEntity): Long

    @Query("DELETE FROM quick_notes WHERE id = :id")
    suspend fun deleteById(id: Int)
}

