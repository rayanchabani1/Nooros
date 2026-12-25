package com.example.ps4

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

data class PkgCatalogFetchResult(
    val source: PkgSource,
    val items: List<PkgCatalogItem>,
    val error: String? = null
)

/**
 * Safe PKG catalog fetcher & link diagnostic client:
 * - Remote JSON catalog fetches strictly enforce HTTPS (max 5 MB body)
 * - Does NOT scrape/mirror copyrighted website HTML pages
 * - Parses standard NoorOS JSON schema, plain JSON arrays, or raw URL lists
 * - Validates direct PKG links via HEAD (with fallback 1-byte Range GET on 403/405),
 *   tracking redirect chains, indirect HTML pages, Content-Length, and Accept-Ranges.
 */
class PkgSourcesClient(
    private val bridgeClient: Ps4BridgeClient = Ps4BridgeClient(),
    private val config: TransferConfig = TransferConfig()
) {
    private val noRedirectClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val feedClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun maskSecrets(text: String): String =
        text.replace(Regex("(?i)(token|api[-_]?key|password|authorization)([:=]\\s*)[^\\s,;\"']+"), "$1$2***")

    fun extractTitleId(text: String): String =
        TITLE_ID_REGEX.find(text)?.value?.uppercase().orEmpty()

    fun inferRegion(text: String): PkgRegion {
        val upper = text.uppercase()
        return when {
            upper.contains("[AR]") || upper.contains("_AR") || upper.contains("ARABIC") || upper.contains("عربي") -> PkgRegion.AR
            upper.contains("CUSA") && (upper.contains("EUR") || upper.contains("EU")) -> PkgRegion.EUR
            upper.contains("USA") || upper.contains("(US)") || upper.contains("[US]") -> PkgRegion.USA
            upper.contains("EUR") || upper.contains("(EU)") || upper.contains("[EU]") -> PkgRegion.EUR
            upper.contains("JPN") || upper.contains("(JP)") || upper.contains("[JP]") -> PkgRegion.JPN
            else -> PkgRegion.UNKNOWN
        }
    }

    fun inferNameFromUrl(url: String): String {
        val tail = url.substringBefore('?').substringBefore('#').substringAfterLast('/')
        val decoded = runCatching { java.net.URLDecoder.decode(tail, "UTF-8") }.getOrDefault(tail)
        return decoded.ifBlank { "حزمة PKG" }
    }

    fun parseSizeBytes(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim().uppercase()
        trimmed.toLongOrNull()?.let { return it }
        val m = Regex("""(\d+(?:[.,]\d+)?)\s*(KB|MB|GB|TB|B)""").find(trimmed) ?: return 0L
        val num = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return 0L
        return when (m.groupValues[2]) {
            "KB" -> (num * 1024).toLong()
            "MB" -> (num * 1024 * 1024).toLong()
            "GB" -> (num * 1024 * 1024 * 1024).toLong()
            "TB" -> (num * 1024L * 1024L * 1024L * 1024L).toLong()
            else -> num.toLong()
        }
    }

    suspend fun fetchHttpsJsonSource(source: PkgSource): PkgCatalogFetchResult = withContext(Dispatchers.IO) {
        val url = source.url.trim()
        val parsedUri = runCatching { URI(url) }.getOrNull()
        if (parsedUri == null || !parsedUri.scheme.equals("https", ignoreCase = true) || parsedUri.host.isNullOrBlank()) {
            val err = "مصدر JSON البعيد يجب أن يبدأ بـ https:// لأسباب أمنية."
            return@withContext PkgCatalogFetchResult(source.copy(lastError = err), emptyList(), err)
        }
        try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json, text/plain")
                .header("User-Agent", "NoorOS/0.1.3")
                .build()
            feedClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    val err = "رفض الخادم جلب الفهرس (HTTP ${res.code})"
                    return@withContext PkgCatalogFetchResult(source.copy(lastError = err), emptyList(), err)
                }
                val body = res.body ?: throw IOException("الاستجابة فارغة")
                val len = body.contentLength()
                if (len > MAX_FEED_BYTES) {
                    throw IOException("حجم الفهرس يتجاوز الحد الآمن (5MB)")
                }
                val text = body.string()
                if (text.length > MAX_FEED_BYTES) {
                    throw IOException("حجم الفهرس النصي يتجاوز الحد الآمن (5MB)")
                }
                val items = parseCatalogJson(text, source.id, source.name)
                val updated = source.copy(
                    lastSyncedMs = System.currentTimeMillis(),
                    lastItemCount = items.size,
                    lastError = null
                )
                PkgCatalogFetchResult(updated, items, null)
            }
        } catch (e: Exception) {
            val err = maskSecrets("تعذّر جلب الفهرس: ${e.message ?: "خطأ شبكة"}")
            PkgCatalogFetchResult(source.copy(lastError = err), emptyList(), err)
        }
    }

    fun parseCatalogJson(raw: String, sourceId: String, sourceName: String): List<PkgCatalogItem> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val parsed = mutableListOf<PkgCatalogItem>()

        runCatching {
            val arr: JSONArray = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    obj.optJSONArray("items")
                        ?: obj.optJSONArray("packages")
                        ?: obj.optJSONArray("data")
                        ?: JSONArray()
                }
                else -> JSONArray()
            }
            for (i in 0 until arr.length()) {
                val entry = arr.opt(i) ?: continue
                when (entry) {
                    is String -> {
                        if (isValidHttpUrl(entry)) {
                            parsed += itemFromUrl(entry, sourceId, sourceName)
                        }
                    }
                    is JSONObject -> {
                        val url = (entry.optString("url").ifBlank { entry.optString("link") })
                            .ifBlank { entry.optString("downloadUrl") }
                            .trim()
                        if (!isValidHttpUrl(url)) continue
                        val title = entry.optString("title")
                            .ifBlank { entry.optString("name") }
                            .ifBlank { inferNameFromUrl(url) }
                        val titleId = entry.optString("titleId")
                            .ifBlank { entry.optString("id") }
                            .ifBlank { extractTitleId("$title $url") }
                        val regionStr = entry.optString("region")
                        val region = if (regionStr.isNotBlank()) PkgRegion.fromCode(regionStr) else inferRegion("$title $url")
                        val sizeBytes = when {
                            entry.has("sizeBytes") -> entry.optLong("sizeBytes", 0L)
                            entry.has("size") -> {
                                val rawSize = entry.opt("size")
                                if (rawSize is Number) rawSize.toLong() else parseSizeBytes(rawSize?.toString())
                            }
                            else -> 0L
                        }
                        val tags = mutableListOf<String>()
                        entry.optJSONArray("tags")?.let { ta ->
                            for (t in 0 until ta.length()) {
                                ta.optString(t).takeIf(String::isNotBlank)?.let { tags += it }
                            }
                        }
                        parsed += PkgCatalogItem(
                            sourceId = sourceId,
                            sourceName = sourceName,
                            title = title.trim(),
                            titleId = titleId.trim().uppercase(),
                            region = region,
                            sizeBytes = sizeBytes.coerceAtLeast(0L),
                            url = url,
                            tags = tags,
                            isFavorite = entry.optBoolean("isFavorite", false)
                        )
                    }
                }
            }
        }
        return parsed
    }

    fun parseHubImportJson(raw: String): Pair<List<PkgSource>, List<PkgCatalogItem>> {
        val obj = JSONObject(raw.trim())
        val sources = mutableListOf<PkgSource>()
        obj.optJSONArray("sources")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val url = o.optString("url").trim()
                if (!isValidHttpUrl(url)) continue
                sources += PkgSource(
                    name = o.optString("name").ifBlank { url },
                    url = url,
                    type = PkgSourceType.fromId(o.optString("type")),
                    description = o.optString("description"),
                    enabled = o.optBoolean("enabled", true),
                    isDefault = false
                )
            }
        }
        val items = parseCatalogJson(raw, sourceId = "imported", sourceName = "مستورد JSON")
        return sources to items
    }

    fun itemFromUrl(url: String, sourceId: String, sourceName: String): PkgCatalogItem {
        val clean = url.trim()
        val name = inferNameFromUrl(clean)
        return PkgCatalogItem(
            sourceId = sourceId,
            sourceName = sourceName,
            title = name,
            titleId = extractTitleId("$name $clean"),
            region = inferRegion("$name $clean"),
            url = clean,
            tags = if (clean.contains(".pkg", ignoreCase = true)) listOf("pkg") else emptyList()
        )
    }

    fun isValidHttpUrl(raw: String): Boolean {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        return (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
    }

    /**
     * Real link validator:
     * - Traces redirect hops manually (up to config.maxRedirectHops)
     * - Checks localhost/LAN warnings via Ps4BridgeClient
     * - Falls back to Range: bytes=0-0 GET if HEAD returns 403/405/501
     * - Detects indirect HTML/JSON landing pages vs direct binary/pkg payloads
     */
    suspend fun validateLink(rawUrl: String): PkgUrlCheckResult = withContext(Dispatchers.IO) {
        val startUrl = rawUrl.trim()
        if (!isValidHttpUrl(startUrl)) {
            return@withContext PkgUrlCheckResult(
                originalUrl = startUrl,
                finalUrl = "",
                status = PkgLinkStatus.DEAD,
                httpCode = 0,
                redirectHops = 0,
                redirectChain = emptyList(),
                contentLength = 0L,
                contentType = "",
                acceptsRanges = false,
                inferredTitleId = extractTitleId(startUrl),
                inferredName = inferNameFromUrl(startUrl),
                note = "الرابط غير صالح (يجب أن يبدأ بـ http:// أو https://)"
            )
        }

        val ps4Warn = bridgeClient.checkUrlForPs4Warning(startUrl)
        val chain = mutableListOf(startUrl)
        var currentUrl = startUrl
        var hops = 0
        var lastCode = 0
        var contentLength = 0L
        var contentType = ""
        var acceptsRanges = false
        var contentDisposition: String? = null

        try {
            while (hops <= config.maxRedirectHops) {
                val headReq = Request.Builder()
                    .url(currentUrl)
                    .head()
                    .header("User-Agent", "NoorOS/0.1.3")
                    .build()
                var usedFallbackGet = false
                val response = noRedirectClient.newCall(headReq).execute()
                response.use { res ->
                    lastCode = res.code
                    if (res.code in setOf(301, 302, 303, 307, 308)) {
                        val loc = res.header("Location")
                        if (loc.isNullOrBlank()) {
                            return@withContext buildResult(
                                startUrl, currentUrl, PkgLinkStatus.REDIRECT, lastCode, hops, chain,
                                0L, "", false, null, "تحويل بدون وجهة Location صالحة"
                            )
                        }
                        val nextUrl = runCatching { URI(currentUrl).resolve(loc).toString() }.getOrDefault(loc)
                        if (!isValidHttpUrl(nextUrl)) {
                            return@withContext buildResult(
                                startUrl, nextUrl, PkgLinkStatus.INDIRECT, lastCode, hops + 1, chain + nextUrl,
                                0L, "", false, null, "التحويل يؤدي إلى مخطط غير مدعوم"
                            )
                        }
                        currentUrl = nextUrl
                        chain += nextUrl
                        hops++
                        return@use
                    }
                    if (res.code == 403 || res.code == 405 || res.code == 501) {
                        usedFallbackGet = true
                    } else {
                        contentLength = res.header("Content-Length")?.toLongOrNull() ?: 0L
                        contentType = res.header("Content-Type").orEmpty()
                        acceptsRanges = res.header("Accept-Ranges")?.contains("bytes", ignoreCase = true) == true
                        contentDisposition = res.header("Content-Disposition")
                        break
                    }
                }
                if (usedFallbackGet) {
                    val getReq = Request.Builder()
                        .url(currentUrl)
                        .header("Range", "bytes=0-0")
                        .header("User-Agent", "NoorOS/0.1.3")
                        .build()
                    noRedirectClient.newCall(getReq).execute().use { res ->
                        lastCode = res.code
                        val rangeHeader = res.header("Content-Range")
                        contentLength = rangeHeader?.substringAfter('/')?.toLongOrNull()
                            ?: res.header("Content-Length")?.toLongOrNull()
                            ?: 0L
                        contentType = res.header("Content-Type").orEmpty()
                        acceptsRanges = res.code == 206 ||
                            res.header("Accept-Ranges")?.contains("bytes", ignoreCase = true) == true
                        contentDisposition = res.header("Content-Disposition")
                    }
                    break
                }
                if (hops > config.maxRedirectHops) {
                    return@withContext buildResult(
                        startUrl, currentUrl, PkgLinkStatus.REDIRECT, lastCode, hops, chain,
                        0L, "", false, null, "عدد التحويلات تجاوز الحد المسموح (${config.maxRedirectHops})"
                    )
                }
            }

            val lowerType = contentType.lowercase()
            val isHtmlOrText = lowerType.contains("text/html") || lowerType.contains("application/xhtml")
            val isPkgName = currentUrl.substringBefore('?').endsWith(".pkg", ignoreCase = true) ||
                contentDisposition?.contains(".pkg", ignoreCase = true) == true

            val (status, note) = when {
                lastCode !in 200..299 -> PkgLinkStatus.DEAD to "الخادم أعاد خطأ HTTP $lastCode"
                isHtmlOrText -> PkgLinkStatus.INDIRECT to "رابط صفحة ويب (غير مباشر) وليس ملف .pkg مباشر"
                !isPkgName && !lowerType.contains("octet-stream") && !lowerType.contains("binary") ->
                    PkgLinkStatus.INDIRECT to "نوع المحتوى ($contentType) قد لا يكون ملف PKG مباشراً"
                hops > 0 -> {
                    val base = "رابط مباشر بعد $hops تحويل" + if (acceptsRanges) " • يدعم التقسيم x4" else ""
                    PkgLinkStatus.REDIRECT to listOfNotNull(base, ps4Warn).joinToString(" | ")
                }
                else -> {
                    val base = "رابط مباشر سليم" + if (acceptsRanges) " • يدعم Range x4" else " • بث واحد"
                    PkgLinkStatus.OK to listOfNotNull(base, ps4Warn).joinToString(" | ")
                }
            }

            buildResult(
                startUrl, currentUrl, status, lastCode, hops, chain,
                contentLength, contentType, acceptsRanges, contentDisposition, note
            )
        } catch (e: Exception) {
            PkgUrlCheckResult(
                originalUrl = startUrl,
                finalUrl = currentUrl,
                status = PkgLinkStatus.DEAD,
                httpCode = lastCode,
                redirectHops = hops,
                redirectChain = chain,
                contentLength = 0L,
                contentType = "",
                acceptsRanges = false,
                inferredTitleId = extractTitleId(startUrl),
                inferredName = inferNameFromUrl(startUrl),
                note = maskSecrets("تعذّر فحص الرابط: ${e.message ?: "خطأ شبكة"}")
            )
        }
    }

    private fun buildResult(
        originalUrl: String,
        finalUrl: String,
        status: PkgLinkStatus,
        code: Int,
        hops: Int,
        chain: List<String>,
        len: Long,
        type: String,
        ranges: Boolean,
        cd: String?,
        note: String
    ): PkgUrlCheckResult {
        val fromHeader = cd
            ?.let { Regex("""filename\*?=(?:UTF-8'')?"?([^";]+)"?""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1) }
            ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
        val name = fromHeader?.ifBlank { null } ?: inferNameFromUrl(finalUrl)
        return PkgUrlCheckResult(
            originalUrl = originalUrl,
            finalUrl = finalUrl,
            status = status,
            httpCode = code,
            redirectHops = hops,
            redirectChain = chain,
            contentLength = len,
            contentType = type,
            acceptsRanges = ranges,
            inferredTitleId = extractTitleId("$name $finalUrl $originalUrl"),
            inferredName = name,
            note = note
        )
    }

    fun formatDiagnosticReport(item: PkgCatalogItem, check: PkgUrlCheckResult? = null): String = buildString {
        appendLine("=== NoorOS v0.1.3 PKG Link Diagnostics ===")
        appendLine("Title: ${item.title}")
        if (item.titleId.isNotBlank()) appendLine("TitleID: ${item.titleId}")
        appendLine("Region: ${item.region.code}")
        appendLine("Source: ${item.sourceName}")
        appendLine("URL: ${maskSecrets(item.url)}")
        val status = check?.status ?: item.linkStatus
        appendLine("Status: ${status.name} (${status.arabicLabel})")
        appendLine("Accept-Ranges: ${check?.acceptsRanges ?: item.acceptsRanges}")
        val bytes = check?.contentLength?.takeIf { it > 0 } ?: item.sizeBytes
        if (bytes > 0) appendLine("SizeBytes: $bytes")
        val type = check?.contentType?.ifBlank { item.contentType } ?: item.contentType
        if (type.isNotBlank()) appendLine("Content-Type: $type")
        val hops = check?.redirectHops ?: item.redirectHops
        appendLine("RedirectHops: $hops")
        val fUrl = check?.finalUrl?.ifBlank { item.finalUrl } ?: item.finalUrl
        if (fUrl.isNotBlank() && fUrl != item.url) appendLine("FinalURL: ${maskSecrets(fUrl)}")
        if (check != null && check.redirectChain.size > 1) {
            appendLine("Chain:")
            check.redirectChain.forEachIndexed { idx, hop -> appendLine("  [$idx] ${maskSecrets(hop)}") }
        }
        val note = check?.note?.ifBlank { item.statusNote } ?: item.statusNote
        if (note.isNotBlank()) appendLine("Note: ${maskSecrets(note)}")
    }

    companion object {
        private const val MAX_FEED_BYTES = 5 * 1024 * 1024
        private val TITLE_ID_REGEX = Regex("""\b[A-Z]{4}\d{5}\b""", RegexOption.IGNORE_CASE)
    }
}
