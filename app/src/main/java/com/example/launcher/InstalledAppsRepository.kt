package com.example.launcher

import android.app.Activity
import android.app.ActivityManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class AppCategory(
    val id: String,
    val arabicLabel: String,
    val isDistractingInFocus: Boolean,
    val isEssentialInFocus: Boolean
) {
    ESSENTIAL("essential", "أساسيات", false, true),
    RELIGION("religion", "أذكار ودين", false, true),
    MAPS("maps", "خرائط وتنقل", false, true),
    WORK("work", "عمل وأدوات", false, false),
    SOCIAL("social", "تواصل اجتماعي", true, false),
    GAMES("games", "ألعاب وترفيه", true, false),
    OTHER("other", "أخرى", false, false);

    companion object {
        fun fromId(id: String?): AppCategory? = entries.firstOrNull { it.id == id }
    }
}

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val label: String,
    val info: ShortcutInfo
)

data class InstalledApp(
    val packageName: String,
    val label: String,
    val category: AppCategory,
    val versionName: String = "",
    val firstInstallTime: Long = 0L,
    val lastUpdateTime: Long = 0L,
    val apkSizeBytes: Long = 0L,
    val isSystemApp: Boolean = false,
    val launchCount: Int = 0,
    val morningCount: Int = 0,
    val afternoonCount: Int = 0,
    val eveningCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val systemUsageTodayMs: Long = 0L,
    val systemUsageWeekMs: Long = 0L,
    val systemLastUsedMs: Long = 0L,
    val isPinnedDock: Boolean = false,
    val isHidden: Boolean = false,
    val isLocked: Boolean = false
)

/**
 * Queries real launchable apps on the Android device via PackageManager,
 * extracts honest system metadata & official LauncherApps shortcuts,
 * and caches crisp official 144px app icons in a RAM-aware LruCache (8–16 MB).
 */
class InstalledAppsRepository(private val context: Context) {

    private val maxCacheBytes: Int = run {
        val am = context.getSystemService(ActivityManager::class.java)
        val memClassMb = (am?.memoryClass ?: 64).coerceAtLeast(32)
        val budgetMb = (memClassMb / 16).coerceIn(8, 16)
        budgetMb * 1024 * 1024
    }

    private val iconCache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val selfPackage = context.packageName
        resolved
            .asSequence()
            .filter { it.activityInfo.packageName != selfPackage }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                val pkgInfo = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0)
                    }
                } catch (_: Exception) {
                    null
                }
                val appInfo = pkgInfo?.applicationInfo
                val isSystem = appInfo != null && ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0)
                val apkSize = try {
                    val sourceDir = appInfo?.sourceDir
                    if (!sourceDir.isNullOrBlank()) File(sourceDir).length() else 0L
                } catch (_: Exception) {
                    0L
                }
                val category = classifyPackage(pkg, label, appInfo)
                InstalledApp(
                    packageName = pkg,
                    label = label,
                    category = category,
                    versionName = pkgInfo?.versionName.orEmpty(),
                    firstInstallTime = pkgInfo?.firstInstallTime ?: 0L,
                    lastUpdateTime = pkgInfo?.lastUpdateTime ?: 0L,
                    apkSizeBytes = apkSize,
                    isSystemApp = isSystem
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun getCachedIcon(packageName: String): Bitmap? {
        iconCache.get(packageName)?.let { return it }
        return try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = drawableToCrispBitmap(drawable, targetPx = 144)
            iconCache.put(packageName, bitmap)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun getAppShortcuts(packageName: String): List<AppShortcutItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        return try {
            val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            launcherApps.getShortcuts(query, Process.myUserHandle())
                .orEmpty()
                .take(5)
                .map { s ->
                    AppShortcutItem(
                        id = s.id,
                        packageName = packageName,
                        label = s.shortLabel?.toString()?.takeIf { it.isNotBlank() }
                            ?: s.longLabel?.toString()
                            ?: s.id,
                        info = s
                    )
                }
        } catch (_: SecurityException) {
            // Only the default launcher is allowed to query dynamic shortcuts on Android
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchShortcut(item: AppShortcutItem): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return try {
            val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return false
            launcherApps.startShortcut(item.packageName, item.id, null, null, Process.myUserHandle())
            true
        } catch (_: Exception) {
            false
        }
    }

    fun iconCacheSizeKb(): Int = iconCache.size() / 1024

    fun iconCacheBudgetMb(): Int = maxCacheBytes / (1024 * 1024)

    fun iconCacheCount(): Int = iconCache.snapshot().size

    fun clearIconCache(): Int {
        val freedKb = iconCacheSizeKb()
        iconCache.evictAll()
        return freedKb
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun openAppInfo(packageName: String): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun uninstallApp(packageName: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openSystemDialer(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openSystemMessages(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MESSAGING)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun registerPackageChangeReceiver(onChanged: () -> Unit): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val pkg = intent?.data?.schemeSpecificPart
                if (!pkg.isNullOrBlank()) {
                    iconCache.remove(pkg)
                }
                onChanged()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        try {
            context.registerReceiver(receiver, filter)
        } catch (_: Exception) {
        }
        return receiver
    }

    fun unregisterPackageChangeReceiver(receiver: BroadcastReceiver?) {
        if (receiver == null) return
        try {
            context.unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
    }

    fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return info?.activityInfo?.packageName == context.packageName
    }

    fun createDefaultLauncherSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            } else {
                Intent(Settings.ACTION_HOME_SETTINGS)
            }
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }
    }

    fun requestDefaultHome(activity: Activity) {
        try {
            val intent = createDefaultLauncherSettingsIntent()
            activity.startActivity(intent)
        } catch (_: Exception) {
            try {
                activity.startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    private fun drawableToCrispBitmap(drawable: Drawable, targetPx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        fun classifyPackage(pkg: String, label: String, appInfo: ApplicationInfo? = null): AppCategory {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
                when (appInfo.category) {
                    ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                    ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                    ApplicationInfo.CATEGORY_MAPS -> return AppCategory.MAPS
                    ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.WORK
                }
            }
            val key = "${pkg.lowercase()} ${label.lowercase()}"
            return when {
                key.containsAny(
                    "dialer", "phone", "telecom", "call", "contact", "messaging", "mms", "sms",
                    "هاتف", "اتصال", "رسائل", "جهات"
                ) -> AppCategory.ESSENTIAL

                key.containsAny(
                    "quran", "muslim", "azan", "adhan", "prayer", "athkar", "dhikr", "islam",
                    "masjid", "قرآن", "أذكار", "اذكار", "صلاة", "مسلم", "مواقيت", "أذان"
                ) -> AppCategory.RELIGION

                key.containsAny(
                    "maps", "navigation", "waze", "uber", "careem", "compass", "خرائط", "ملاحة"
                ) -> AppCategory.MAPS

                key.containsAny(
                    "instagram", "facebook", "twitter", "tiktok", "snapchat", "reddit",
                    "telegram", "whatsapp", "discord", "threads", "pinterest", "linkedin",
                    "فيسبوك", "انستغرام", "تيك", "واتساب", "سناب", "تواصل"
                ) -> AppCategory.SOCIAL

                key.containsAny(
                    "game", "pubg", "roblox", "minecraft", "clash", "netflix", "youtube",
                    "spotify", "twitch", "disney", "candy", "steam", "لعبة", "ألعاب", "يوتيوب"
                ) -> AppCategory.GAMES

                key.containsAny(
                    "mail", "gmail", "calendar", "note", "docs", "sheets", "drive", "office",
                    "slack", "notion", "calc", "clock", "alarm", "camera", "browser", "chrome",
                    "files", "settings", "pdf", "translate", "تقويم", "بريد", "ملاحظات", "حاسبة",
                    "ساعة", "كاميرا", "متصفح", "إعدادات", "ملفات"
                ) -> AppCategory.WORK

                else -> AppCategory.OTHER
            }
        }

        private fun String.containsAny(vararg tokens: String): Boolean =
            tokens.any { this.contains(it) }
    }
}
