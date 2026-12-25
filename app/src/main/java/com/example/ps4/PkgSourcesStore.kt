package com.example.ps4

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local persistent store for PKG Sources Hub:
 * - Default editable/deletable PSPKG Arabic bookmark (https://pspkg.com/ar/)
 * - User-managed custom sources & catalog items
 * - 6-hour cache timestamp & expiry helper
 * - Recent search history
 * - Safe JSON export/import (zero secrets) + standard JSON template
 */
class PkgSourcesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSources(): List<PkgSource> {
        val initialized = prefs.getBoolean(KEY_INITIALIZED, false)
        val raw = prefs.getString(KEY_SOURCES, null)
        if (!initialized && raw.isNullOrBlank()) {
            val defaults = listOf(defaultPsPkgArabicSource())
            saveSources(defaults)
            prefs.edit().putBoolean(KEY_INITIALIZED, true).apply()
            return defaults
        }
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = o.optString("url").trim()
                if (url.isBlank()) return@mapNotNull null
                PkgSource(
                    id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    name = o.optString("name").ifBlank { url },
                    url = url,
                    type = PkgSourceType.fromId(o.optString("type")),
                    description = o.optString("description"),
                    enabled = o.optBoolean("enabled", true),
                    isDefault = o.optBoolean("isDefault", false),
                    lastSyncedMs = o.optLong("lastSyncedMs", 0L),
                    lastItemCount = o.optInt("lastItemCount", 0),
                    lastError = o.optString("lastError").ifBlank { null }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveSources(sources: List<PkgSource>) {
        val arr = JSONArray()
        sources.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("url", s.url)
                    .put("type", s.type.id)
                    .put("description", s.description)
                    .put("enabled", s.enabled)
                    .put("isDefault", s.isDefault)
                    .put("lastSyncedMs", s.lastSyncedMs)
                    .put("lastItemCount", s.lastItemCount)
                    .put("lastError", s.lastError ?: "")
            )
        }
        prefs.edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString(KEY_SOURCES, arr.toString())
            .apply()
    }

    fun restoreDefaultSource(): List<PkgSource> {
        val current = loadSources().toMutableList()
        if (current.none { it.url.equals(DEFAULT_PSPKG_URL, ignoreCase = true) || it.id == DEFAULT_PSPKG_ID }) {
            current.add(0, defaultPsPkgArabicSource())
            saveSources(current)
        }
        return current
    }

    fun loadItems(): List<PkgCatalogItem> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = o.optString("url").trim()
                if (url.isBlank()) return@mapNotNull null
                val tagsArr = o.optJSONArray("tags")
                val tags = if (tagsArr != null) {
                    (0 until tagsArr.length()).mapNotNull { tagsArr.optString(it).takeIf(String::isNotBlank) }
                } else emptyList()
                PkgCatalogItem(
                    id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    sourceId = o.optString("sourceId"),
                    sourceName = o.optString("sourceName"),
                    title = o.optString("title").ifBlank { url.substringAfterLast('/') },
                    titleId = o.optString("titleId"),
                    region = PkgRegion.fromCode(o.optString("region")),
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    url = url,
                    tags = tags,
                    isFavorite = o.optBoolean("isFavorite", false),
                    linkStatus = PkgLinkStatus.fromId(o.optString("linkStatus")),
                    finalUrl = o.optString("finalUrl"),
                    redirectHops = o.optInt("redirectHops", 0),
                    contentType = o.optString("contentType"),
                    acceptsRanges = o.optBoolean("acceptsRanges", false),
                    statusNote = o.optString("statusNote"),
                    lastCheckedMs = o.optLong("lastCheckedMs", 0L),
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveItems(items: List<PkgCatalogItem>, touchCacheTimestamp: Boolean = false) {
        val arr = JSONArray()
        items.take(500).forEach { item ->
            val tagsArr = JSONArray()
            item.tags.forEach { tagsArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("sourceId", item.sourceId)
                    .put("sourceName", item.sourceName)
                    .put("title", item.title)
                    .put("titleId", item.titleId)
                    .put("region", item.region.code)
                    .put("sizeBytes", item.sizeBytes)
                    .put("url", item.url)
                    .put("tags", tagsArr)
                    .put("isFavorite", item.isFavorite)
                    .put("linkStatus", item.linkStatus.id)
                    .put("finalUrl", item.finalUrl)
                    .put("redirectHops", item.redirectHops)
                    .put("contentType", item.contentType)
                    .put("acceptsRanges", item.acceptsRanges)
                    .put("statusNote", item.statusNote)
                    .put("lastCheckedMs", item.lastCheckedMs)
                    .put("createdAtMs", item.createdAtMs)
            )
        }
        val editor = prefs.edit().putString(KEY_ITEMS, arr.toString())
        if (touchCacheTimestamp) {
            editor.putLong(KEY_CACHE_UPDATED_MS, System.currentTimeMillis())
        }
        editor.apply()
    }

    fun cacheUpdatedAtMs(): Long = prefs.getLong(KEY_CACHE_UPDATED_MS, 0L)

    fun isCacheExpired(ttlMs: Long = TransferConfig().cacheTtlMs): Boolean {
        val updated = cacheUpdatedAtMs()
        if (updated <= 0L) return true
        return (System.currentTimeMillis() - updated) > ttlMs
    }

    fun clearCache() {
        prefs.edit()
            .putLong(KEY_CACHE_UPDATED_MS, 0L)
            .apply()
    }

    fun loadSearchHistory(): List<String> {
        val raw = prefs.getString(KEY_SEARCH_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
    }

    fun pushSearchHistory(query: String): List<String> {
        val q = query.trim()
        if (q.length < 2) return loadSearchHistory()
        val updated = (listOf(q) + loadSearchHistory().filterNot { it.equals(q, ignoreCase = true) }).take(10)
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        prefs.edit().putString(KEY_SEARCH_HISTORY, arr.toString()).apply()
        return updated
    }

    fun clearSearchHistory() {
        prefs.edit().remove(KEY_SEARCH_HISTORY).apply()
    }

    fun exportHubJson(sources: List<PkgSource>, items: List<PkgCatalogItem>): String {
        val srcArr = JSONArray()
        sources.forEach { s ->
            srcArr.put(
                JSONObject()
                    .put("name", s.name)
                    .put("url", s.url)
                    .put("type", s.type.id)
                    .put("description", s.description)
                    .put("enabled", s.enabled)
            )
        }
        val itemArr = JSONArray()
        items.forEach { it ->
            val t = JSONArray()
            it.tags.forEach { tag -> t.put(tag) }
            itemArr.put(
                JSONObject()
                    .put("title", it.title)
                    .put("titleId", it.titleId)
                    .put("region", it.region.code)
                    .put("sizeBytes", it.sizeBytes)
                    .put("url", it.url)
                    .put("sourceName", it.sourceName)
                    .put("tags", t)
                    .put("isFavorite", it.isFavorite)
            )
        }
        return JSONObject()
            .put("schema", "nooros.pkg.hub.v1")
            .put("exportedAt", System.currentTimeMillis())
            .put("sources", srcArr)
            .put("items", itemArr)
            .toString(2)
    }

    fun loadPartsMetadata(partsFile: File): Set<Int> {
        if (!partsFile.exists()) return emptySet()
        return runCatching {
            val obj = JSONObject(partsFile.readText())
            val arr = obj.optJSONArray("done") ?: return@runCatching emptySet()
            (0 until arr.length()).map { arr.optInt(it) }.toSet()
        }.getOrDefault(emptySet())
    }

    companion object {
        private const val PREFS_NAME = "noor_ps4_pkg_sources_v1"
        private const val KEY_INITIALIZED = "initialized"
        private const val KEY_SOURCES = "sources_json"
        private const val KEY_ITEMS = "items_json"
        private const val KEY_CACHE_UPDATED_MS = "cache_updated_ms"
        private const val KEY_SEARCH_HISTORY = "search_history"

        const val DEFAULT_PSPKG_ID = "default_pspkg_ar"
        const val DEFAULT_PSPKG_URL = "https://pspkg.com/ar/"

        fun defaultPsPkgArabicSource(): PkgSource = PkgSource(
            id = DEFAULT_PSPKG_ID,
            name = "PSPKG Arabic",
            url = DEFAULT_PSPKG_URL,
            type = PkgSourceType.WEB_BOOKMARK,
            description = "مصدر مرجعي افتراضي قابل للتعديل والحذف — يُفتح في المتصفح المدمج لالتقاط روابط .pkg التي تختارها بنفسك.",
            enabled = true,
            isDefault = true
        )

        fun sampleJsonTemplate(): String = JSONObject()
            .put("schema", "nooros.pkg.hub.v1")
            .put(
                "items",
                JSONArray().put(
                    JSONObject()
                        .put("title", "Sample Homebrew App v1.0")
                        .put("titleId", "CUSA00001")
                        .put("region", "AR")
                        .put("sizeBytes", 16777216)
                        .put("url", "https://example.org/packages/sample_homebrew.pkg")
                        .put("tags", JSONArray().put("homebrew").put("demo"))
                )
            )
            .toString(2)

        fun formatCacheAge(updatedAtMs: Long, ttlMs: Long = TransferConfig().cacheTtlMs): String {
            if (updatedAtMs <= 0L) return "لا يوجد كاش بعد"
            val ageMs = (System.currentTimeMillis() - updatedAtMs).coerceAtLeast(0L)
            val mins = ageMs / 60_000L
            val expired = ageMs > ttlMs
            val ageLabel = when {
                mins < 1 -> "الآن"
                mins < 60 -> "منذ ${mins} د"
                else -> "منذ ${mins / 60} س ${mins % 60} د"
            }
            return if (expired) "$ageLabel (منتهي — يُنصح بالتحديث)" else "$ageLabel (صالح 6 ساعات)"
        }
    }
}
