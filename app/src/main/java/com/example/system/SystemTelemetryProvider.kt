package com.example.system

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

enum class NetworkKind(val arabicLabel: String) {
    WIFI("Wi-Fi"),
    CELLULAR("بيانات"),
    ETHERNET("سلكي"),
    OFFLINE("غير متصل")
}

data class SystemTelemetrySnapshot(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val chargeSourceLabel: String = "بطارية",
    val batteryTempCelsius: Float = 0f,
    val batteryHealthLabel: String = "سليمة",
    val networkKind: NetworkKind = NetworkKind.OFFLINE,
    val isNetworkMetered: Boolean = false,
    val storageFreeBytes: Long = 0L,
    val storageTotalBytes: Long = 1L,
    val ramFreeMb: Long = 0L,
    val ramTotalMb: Long = 1L,
    val appHeapUsedMb: Long = 0L,
    val appHeapMaxMb: Long = 64L,
    val usageAccessGranted: Boolean = false,
    val capturedAtMillis: Long = System.currentTimeMillis()
) {
    val storageUsedBytes: Long
        get() = (storageTotalBytes - storageFreeBytes).coerceAtLeast(0L)

    val storageUsedRatio: Float
        get() = (storageUsedBytes.toFloat() / storageTotalBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val ramUsedMb: Long
        get() = (ramTotalMb - ramFreeMb).coerceAtLeast(0L)

    val ramUsedRatio: Float
        get() = (ramUsedMb.toFloat() / ramTotalMb.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
}

data class OfficialAppUsageRecord(
    val packageName: String,
    val totalForegroundMs: Long,
    val lastTimeUsedMs: Long
)

/**
 * Reads genuine, live hardware and OS metrics directly from Android SDK services.
 * Never fabricates or hardcodes numbers.
 */
class SystemTelemetryProvider(private val context: Context) {

    private val _telemetry = MutableStateFlow(SystemTelemetrySnapshot())
    val telemetry: StateFlow<SystemTelemetrySnapshot> = _telemetry.asStateFlow()

    private var batteryReceiver: BroadcastReceiver? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    fun startLiveObservers() {
        registerBatteryReceiver()
        registerNetworkCallback()
        refreshSnapshotImmediate()
    }

    fun stopLiveObservers() {
        try {
            batteryReceiver?.let { context.unregisterReceiver(it) }
        } catch (_: Exception) {
        } finally {
            batteryReceiver = null
        }
        try {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            networkCallback?.let { cm?.unregisterNetworkCallback(it) }
        } catch (_: Exception) {
        } finally {
            networkCallback = null
        }
    }

    fun refreshSnapshotImmediate() {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val battery = parseBattery(batteryIntent)
        val network = readCurrentNetwork()
        val (storageFree, storageTotal) = readStorage()
        val (ramFree, ramTotal, heapUsed, heapMax) = readMemory()
        val usageGranted = hasUsageStatsPermission()

        _telemetry.value = SystemTelemetrySnapshot(
            batteryPercent = battery.percent,
            isCharging = battery.isCharging,
            chargeSourceLabel = battery.sourceLabel,
            batteryTempCelsius = battery.tempCelsius,
            batteryHealthLabel = battery.healthLabel,
            networkKind = network.first,
            isNetworkMetered = network.second,
            storageFreeBytes = storageFree,
            storageTotalBytes = storageTotal,
            ramFreeMb = ramFree,
            ramTotalMb = ramTotal,
            appHeapUsedMb = heapUsed,
            appHeapMaxMb = heapMax,
            usageAccessGranted = usageGranted,
            capturedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun queryOfficialUsageStats(weekly: Boolean): Map<String, OfficialAppUsageRecord> =
        withContext(Dispatchers.IO) {
            if (!hasUsageStatsPermission()) return@withContext emptyMap()
            return@withContext try {
                val usm = context.getSystemService(UsageStatsManager::class.java)
                    ?: return@withContext emptyMap()
                val end = System.currentTimeMillis()
                val cal = Calendar.getInstance()
                if (weekly) {
                    cal.add(Calendar.DAY_OF_YEAR, -7)
                } else {
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                }
                val start = cal.timeInMillis
                val interval = if (weekly) UsageStatsManager.INTERVAL_WEEKLY else UsageStatsManager.INTERVAL_DAILY
                val raw = usm.queryUsageStats(interval, start, end).orEmpty()
                val aggregated = mutableMapOf<String, OfficialAppUsageRecord>()
                for (stat in raw) {
                    val pkg = stat.packageName ?: continue
                    val prev = aggregated[pkg]
                    val fg = stat.totalTimeInForeground.coerceAtLeast(0L)
                    val last = stat.lastTimeUsed.coerceAtLeast(0L)
                    if (prev == null) {
                        aggregated[pkg] = OfficialAppUsageRecord(pkg, fg, last)
                    } else {
                        aggregated[pkg] = OfficialAppUsageRecord(
                            packageName = pkg,
                            totalForegroundMs = prev.totalForegroundMs + fg,
                            lastTimeUsedMs = maxOf(prev.lastTimeUsedMs, last)
                        )
                    }
                }
                aggregated
            } catch (_: SecurityException) {
                emptyMap()
            }
        }

    fun hasUsageStatsPermission(): Boolean {
        return try {
            val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun openUsageAccessSettings() {
        try {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun registerBatteryReceiver() {
        if (batteryReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val parsed = parseBattery(intent)
                _telemetry.update {
                    it.copy(
                        batteryPercent = parsed.percent,
                        isCharging = parsed.isCharging,
                        chargeSourceLabel = parsed.sourceLabel,
                        batteryTempCelsius = parsed.tempCelsius,
                        batteryHealthLabel = parsed.healthLabel,
                        capturedAtMillis = System.currentTimeMillis()
                    )
                }
            }
        }
        batteryReceiver = receiver
        try {
            context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
        }
    }

    private fun registerNetworkCallback() {
        if (networkCallback != null) return
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = updateNetwork()
            override fun onLost(network: Network) = updateNetwork()
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = updateNetwork()
            private fun updateNetwork() {
                val (kind, metered) = readCurrentNetwork()
                _telemetry.update {
                    it.copy(
                        networkKind = kind,
                        isNetworkMetered = metered,
                        capturedAtMillis = System.currentTimeMillis()
                    )
                }
            }
        }
        networkCallback = callback
        try {
            cm.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {
        }
    }

    private fun parseBattery(intent: Intent?): BatteryInfo {
        if (intent == null) return BatteryInfo()
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100) else 0
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val source = when {
            !charging -> "بطارية"
            plugged == BatteryManager.BATTERY_PLUGGED_AC -> "شاحن كهربائي"
            plugged == BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS -> "لاسلكي"
            else -> "قيد الشحن"
        }
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val healthInt = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
        val healthLabel = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "سليمة"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "حرارة مرتفعة"
            BatteryManager.BATTERY_HEALTH_DEAD -> "تالفة"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "جهد مرتفع"
            BatteryManager.BATTERY_HEALTH_COLD -> "باردة"
            else -> "غير معروفة"
        }
        return BatteryInfo(
            percent = pct,
            isCharging = charging,
            sourceLabel = source,
            tempCelsius = tempTenths / 10f,
            healthLabel = healthLabel
        )
    }

    private fun readCurrentNetwork(): Pair<NetworkKind, Boolean> {
        return try {
            val cm = context.getSystemService(ConnectivityManager::class.java)
                ?: return NetworkKind.OFFLINE to false
            val active = cm.activeNetwork ?: return NetworkKind.OFFLINE to false
            val caps = cm.getNetworkCapabilities(active) ?: return NetworkKind.OFFLINE to false
            val kind = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.CELLULAR
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.ETHERNET
                else -> NetworkKind.OFFLINE
            }
            val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            kind to metered
        } catch (_: Exception) {
            NetworkKind.OFFLINE to false
        }
    }

    private fun readStorage(): Pair<Long, Long> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.coerceAtLeast(1L)
            val free = stat.availableBytes.coerceIn(0L, total)
            free to total
        } catch (_: Exception) {
            0L to 1L
        }
    }

    private fun readMemory(): QuadMemory {
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val runtime = Runtime.getRuntime()
        val heapUsed = ((runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)).coerceAtLeast(1L)
        val heapMax = (runtime.maxMemory() / (1024 * 1024)).coerceAtLeast(64L)
        return QuadMemory(
            freeMb = memInfo.availMem / (1024 * 1024),
            totalMb = (memInfo.totalMem / (1024 * 1024)).coerceAtLeast(1L),
            heapUsedMb = heapUsed,
            heapMaxMb = heapMax
        )
    }

    private data class BatteryInfo(
        val percent: Int = 0,
        val isCharging: Boolean = false,
        val sourceLabel: String = "بطارية",
        val tempCelsius: Float = 0f,
        val healthLabel: String = "سليمة"
    )

    private data class QuadMemory(
        val freeMb: Long,
        val totalMb: Long,
        val heapUsedMb: Long,
        val heapMaxMb: Long
    )

    companion object {
        fun formatBytesGb(bytes: Long): String {
            val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
            return if (gb >= 1.0) {
                String.format(Locale.US, "%.1f GB", gb)
            } else {
                val mb = bytes.toDouble() / (1024.0 * 1024.0)
                String.format(Locale.US, "%.0f MB", mb)
            }
        }

        fun formatDurationArabic(millis: Long): String {
            val totalMinutes = millis / 60_000L
            if (totalMinutes <= 0L) {
                val secs = (millis / 1000L).coerceAtLeast(0L)
                return if (secs > 0L) "$secs ث" else "أقل من دقيقة"
            }
            val hours = totalMinutes / 60L
            val mins = totalMinutes % 60L
            return when {
                hours > 0 && mins > 0 -> "$hours س $mins د"
                hours > 0 -> "$hours ساعة"
                else -> "$mins د"
            }
        }
    }
}
