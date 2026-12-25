package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DhikrEntity::class,
        AppUsageEntity::class,
        CachedPrayerDayEntity::class,
        SmartFolderEntity::class,
        SmartFolderAppCrossRef::class,
        PrayerLogEntity::class,
        QuickNoteEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class NoorDatabase : RoomDatabase() {
    abstract fun dhikrDao(): DhikrDao
    abstract fun appUsageDao(): AppUsageDao
    abstract fun prayerCacheDao(): PrayerCacheDao
    abstract fun smartFolderDao(): SmartFolderDao
    abstract fun prayerLogDao(): PrayerLogDao
    abstract fun quickNoteDao(): QuickNoteDao

    companion object {
        @Volatile
        private var INSTANCE: NoorDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_usage ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_usage ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smart_folders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `autoCategoryId` TEXT,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smart_folder_apps` (
                        `folderId` INTEGER NOT NULL,
                        `packageName` TEXT NOT NULL,
                        PRIMARY KEY(`folderId`, `packageName`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `prayer_logs` (
                        `dateKey` TEXT PRIMARY KEY NOT NULL,
                        `fajrDone` INTEGER NOT NULL,
                        `dhuhrDone` INTEGER NOT NULL,
                        `asrDone` INTEGER NOT NULL,
                        `maghribDone` INTEGER NOT NULL,
                        `ishaDone` INTEGER NOT NULL,
                        `tasbihTotal` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quick_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `content` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): NoorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoorDatabase::class.java,
                    "noor_os_launcher.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
