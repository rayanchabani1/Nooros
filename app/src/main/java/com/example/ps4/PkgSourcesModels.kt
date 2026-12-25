package com.example.ps4

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.util.UUID

enum class PkgSourceType(val id: String, val arabicLabel: String) {
    WEB_BOOKMARK("web", "مرجع ويب"),
    JSON_HTTPS("json_https", "فهرس JSON (HTTPS)"),
    MANUAL("manual", "إدخال يدوي");

    companion object {
        fun fromId(id: String?): PkgSourceType =
            entries.firstOrNull { it.id == id } ?: WEB_BOOKMARK
    }
}

enum class PkgRegion(val code: String, val arabicLabel: String) {
    ALL("ALL", "الكل"),
    AR("AR", "عربي"),
    EUR("EUR", "EUR"),
    USA("USA", "USA"),
    JPN("JPN", "JPN"),
    UNKNOWN("UNKNOWN", "عام");

    companion object {
        fun fromCode(code: String?): PkgRegion =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UNKNOWN
    }
}

enum class PkgLinkStatus(val id: String, val arabicLabel: String) {
    UNCHECKED("unchecked", "غير مفحوص"),
    OK("ok", "سليم ومباشر"),
    REDIRECT("redirect", "تحويل"),
    INDIRECT("indirect", "غير مباشر"),
    DEAD("dead", "ميت / مرفوض");

    companion object {
        fun fromId(id: String?): PkgLinkStatus =
            entries.firstOrNull { it.id == id } ?: UNCHECKED
    }
}

enum class PkgSourceSort(val id: String, val arabicLabel: String) {
    NEWEST("newest", "الأحدث"),
    NAME("name", "الاسم"),
    SIZE("size", "الحجم"),
    STATUS("status", "الصلاحية");
}

/**
 * Editable/deletable user-configured PKG source entry.
 * Default seed: PSPKG Arabic (https://pspkg.com/ar/) as an open web reference bookmark —
 * never mirrored or scraped in the background.
 */
data class PkgSource(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val type: PkgSourceType = PkgSourceType.WEB_BOOKMARK,
    val description: String = "",
    val enabled: Boolean = true,
    val isDefault: Boolean = false,
    val lastSyncedMs: Long = 0L,
    val lastItemCount: Int = 0,
    val lastError: String? = null
)

/**
 * Catalog entry inside the PKG Sources Hub.
 */
data class PkgCatalogItem(
    val id: String = UUID.randomUUID().toString(),
    val sourceId: String,
    val sourceName: String = "",
    val title: String,
    val titleId: String = "",
    val region: PkgRegion = PkgRegion.UNKNOWN,
    val sizeBytes: Long = 0L,
    val url: String,
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val linkStatus: PkgLinkStatus = PkgLinkStatus.UNCHECKED,
    val finalUrl: String = "",
    val redirectHops: Int = 0,
    val contentType: String = "",
    val acceptsRanges: Boolean = false,
    val statusNote: String = "",
    val lastCheckedMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * Accelerator configuration for NoorOS v0.1.1:
 * Fixed 4 parallel HTTP Range segments for files > 8 MB when server supports Accept-Ranges,
 * adaptive FTP buffer (128 KB -> automatic fallback to 64 KB on 426/rejection),
 * 6-hour local catalog cache TTL.
 */
data class TransferConfig(
    val parallelSegments: Int = 4,
    val minSegmentedSizeBytes: Long = 8L * 1024L * 1024L,
    val initialFtpBufferBytes: Int = 128 * 1024,
    val fallbackFtpBufferBytes: Int = 64 * 1024,
    val cacheTtlMs: Long = 6L * 60L * 60L * 1000L, // 6 hours
    val warnOnCellularBigFile: Boolean = true,
    val cellularWarnThresholdBytes: Long = 50L * 1024L * 1024L,
    val maxRedirectHops: Int = 6
)

data class PkgUrlCheckResult(
    val originalUrl: String,
    val finalUrl: String,
    val status: PkgLinkStatus,
    val httpCode: Int,
    val redirectHops: Int,
    val redirectChain: List<String>,
    val contentLength: Long,
    val contentType: String,
    val acceptsRanges: Boolean,
    val inferredTitleId: String,
    val inferredName: String,
    val note: String
)

enum class ActiveNetworkKind(val arabicLabel: String, val isMeteredRisk: Boolean) {
    WIFI("Wi-Fi", false),
    CELLULAR("بيانات الهاتف", true),
    ETHERNET("Ethernet", false),
    OFFLINE("غير متصل", false),
    OTHER("شبكة أخرى", false)
}

object Ps4NetworkObserver {
    fun currentNetworkKind(context: Context): ActiveNetworkKind {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return ActiveNetworkKind.OTHER
        val net = cm.activeNetwork ?: return ActiveNetworkKind.OFFLINE
        val caps = cm.getNetworkCapabilities(net) ?: return ActiveNetworkKind.OFFLINE
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ActiveNetworkKind.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ActiveNetworkKind.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ActiveNetworkKind.CELLULAR
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> ActiveNetworkKind.OTHER
            else -> ActiveNetworkKind.OFFLINE
        }
    }
}
