package com.example.ps4

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent local store for NoorHub:
 * - Console metadata (Fat/Slim/Pro, firmware reference note, accent color, preferred stack)
 * - Custom WebUI bookmarks (e.g. websrv :8080)
 * - Pinned favorite .bin/.elf payload library
 * - Temporary PS4 session state (/data/noorhub)
 * - Compact/expanded XMB density & safe full JSON bundle export/import (ZERO passwords!)
 */
class NoorHubStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadDeviceMetaMap(): Map<String, NoorHubDeviceMeta> {
        val raw = prefs.getString(KEY_META, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("profileId").takeIf(String::isNotBlank) ?: continue
                    put(
                        id,
                        NoorHubDeviceMeta(
                            profileId = id,
                            model = NoorHubConsoleModel.fromId(o.optString("model")),
                            firmwareNote = o.optString("firmwareNote"),
                            accentHex = o.optString("accentHex", "60A5FA").ifBlank { "60A5FA" },
                            preferredStack = NoorHubStackMode.fromId(o.optString("preferredStack")),
                            webUiPort = o.optInt("webUiPort", 8080).coerceIn(1, 65535),
                            companionPort = o.optInt("companionPort", 9095).coerceIn(1, 65535),
                            elfldrPort = o.optInt("elfldrPort", 9021).coerceIn(1, 65535),
                            sessionCount = o.optInt("sessionCount", 0).coerceAtLeast(0),
                            uploadedCount = o.optInt("uploadedCount", 0).coerceAtLeast(0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveDeviceMeta(meta: NoorHubDeviceMeta) {
        val map = loadDeviceMetaMap().toMutableMap()
        map[meta.profileId] = meta
        saveDeviceMetaMap(map)
    }

    private fun saveDeviceMetaMap(map: Map<String, NoorHubDeviceMeta>) {
        val arr = JSONArray()
        map.values.forEach { m ->
            arr.put(
                JSONObject()
                    .put("profileId", m.profileId)
                    .put("model", m.model.id)
                    .put("firmwareNote", m.firmwareNote)
                    .put("accentHex", m.accentHex)
                    .put("preferredStack", m.preferredStack.id)
                    .put("webUiPort", m.webUiPort)
                    .put("companionPort", m.companionPort)
                    .put("elfldrPort", m.elfldrPort)
                    .put("sessionCount", m.sessionCount)
                    .put("uploadedCount", m.uploadedCount)
            )
        }
        prefs.edit().putString(KEY_META, arr.toString()).apply()
    }

    fun loadBookmarks(): List<NoorHubWebBookmark> {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = o.optString("url").trim()
                if (url.isBlank()) return@mapNotNull null
                NoorHubWebBookmark(
                    id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    title = o.optString("title").ifBlank { url },
                    url = url,
                    description = o.optString("description"),
                    isLocalOnly = o.optBoolean("isLocalOnly", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveBookmarks(items: List<NoorHubWebBookmark>) {
        val arr = JSONArray()
        items.forEach { b ->
            arr.put(
                JSONObject()
                    .put("id", b.id)
                    .put("title", b.title)
                    .put("url", b.url)
                    .put("description", b.description)
                    .put("isLocalOnly", b.isLocalOnly)
            )
        }
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
    }

    fun loadPayloads(): List<NoorHubSavedPayload> {
        val raw = prefs.getString(KEY_PAYLOADS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val path = o.optString("localPath").trim()
                if (path.isBlank()) return@mapNotNull null
                NoorHubSavedPayload(
                    id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    name = o.optString("name").ifBlank { path.substringAfterLast('/') },
                    localPath = path,
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    sha256Short = o.optString("sha256Short"),
                    targetPort = o.optInt("targetPort", 9090).coerceIn(1, 65535),
                    pinned = o.optBoolean("pinned", false),
                    addedAtMs = o.optLong("addedAtMs", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePayloads(items: List<NoorHubSavedPayload>) {
        val arr = JSONArray()
        items.take(40).forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("localPath", p.localPath)
                    .put("sizeBytes", p.sizeBytes)
                    .put("sha256Short", p.sha256Short)
                    .put("targetPort", p.targetPort)
                    .put("pinned", p.pinned)
                    .put("addedAtMs", p.addedAtMs)
            )
        }
        prefs.edit().putString(KEY_PAYLOADS, arr.toString()).apply()
    }

    fun loadTempSession(): NoorHubTempSession {
        val raw = prefs.getString(KEY_SESSION, null) ?: return NoorHubTempSession()
        return runCatching {
            val o = JSONObject(raw)
            NoorHubTempSession(
                profileId = o.optString("profileId"),
                active = o.optBoolean("active", false),
                hostIp = o.optString("hostIp"),
                duration = NoorHubSessionDuration.fromId(o.optString("duration")),
                startedAtMs = o.optLong("startedAtMs", 0L),
                remoteDir = NoorHubTempSession.SAFE_REMOTE_DIR,
                entryUrl = o.optString("entryUrl")
            )
        }.getOrDefault(NoorHubTempSession())
    }

    fun saveTempSession(s: NoorHubTempSession) {
        val obj = JSONObject()
            .put("profileId", s.profileId)
            .put("active", s.active)
            .put("hostIp", s.hostIp)
            .put("duration", s.duration.id)
            .put("startedAtMs", s.startedAtMs)
            .put("remoteDir", NoorHubTempSession.SAFE_REMOTE_DIR)
            .put("entryUrl", s.entryUrl)
        prefs.edit().putString(KEY_SESSION, obj.toString()).apply()
    }

    fun loadSessionHistory(): List<NoorHubSessionHistoryEntry> {
        val raw = prefs.getString(KEY_SESSION_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val host = o.optString("hostIp").trim()
                if (host.isBlank()) return@mapNotNull null
                NoorHubSessionHistoryEntry(
                    id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    profileId = o.optString("profileId"),
                    profileName = o.optString("profileName").ifBlank { host },
                    hostIp = host,
                    model = NoorHubConsoleModel.fromId(o.optString("model")),
                    stack = NoorHubStackMode.fromId(o.optString("stack")),
                    duration = NoorHubSessionDuration.fromId(o.optString("duration")),
                    startedAtMs = o.optLong("startedAtMs", 0L),
                    entryUrl = o.optString("entryUrl"),
                    statusLabel = o.optString("statusLabel", "نُشرت في /data/noorhub/")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun appendSessionHistory(entry: NoorHubSessionHistoryEntry): List<NoorHubSessionHistoryEntry> {
        val updated = (listOf(entry) + loadSessionHistory()).take(20)
        val arr = JSONArray()
        updated.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("profileId", e.profileId)
                    .put("profileName", e.profileName)
                    .put("hostIp", e.hostIp)
                    .put("model", e.model.id)
                    .put("stack", e.stack.id)
                    .put("duration", e.duration.id)
                    .put("startedAtMs", e.startedAtMs)
                    .put("entryUrl", e.entryUrl)
                    .put("statusLabel", e.statusLabel)
            )
        }
        prefs.edit().putString(KEY_SESSION_HISTORY, arr.toString()).apply()
        return updated
    }

    fun clearSessionHistory() {
        prefs.edit().remove(KEY_SESSION_HISTORY).apply()
    }

    fun isCompactDensity(): Boolean = prefs.getBoolean(KEY_COMPACT, true)

    fun setCompactDensity(compact: Boolean) {
        prefs.edit().putBoolean(KEY_COMPACT, compact).apply()
    }

    fun resetSafePreferences() {
        prefs.edit()
            .remove(KEY_COMPACT)
            .remove(KEY_SESSION)
            .apply()
    }

    /**
     * Safe password-free profile share URI for QR generation & quick paste import.
     */
    fun encodeProfileShareUri(profile: Ps4DeviceProfile, meta: NoorHubDeviceMeta): String {
        val json = JSONObject()
            .put("name", profile.name)
            .put("hostIp", profile.hostIp)
            .put("ftpPort", profile.ftpPort)
            .put("pkgApiPort", profile.pkgApiPort)
            .put("binLoaderPort", profile.binLoaderPort)
            .put("elfldrPort", meta.elfldrPort)
            .put("webUiPort", meta.webUiPort)
            .put("companionPort", meta.companionPort)
            .put("model", meta.model.id)
            .put("stack", meta.preferredStack.id)
            .toString()
        val b64 = android.util.Base64.encodeToString(
            json.toByteArray(Charsets.UTF_8),
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
        )
        return "noorhub://profile?data=$b64"
    }

    fun decodeProfileShareUri(raw: String): Pair<Ps4DeviceProfile, NoorHubDeviceMeta>? {
        val trimmed = raw.trim()
        val jsonStr = if (trimmed.startsWith("noorhub://profile?data=", ignoreCase = true)) {
            val b64 = trimmed.substringAfter("data=").substringBefore('&')
            val bytes = runCatching {
                android.util.Base64.decode(b64, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)
            }.getOrNull() ?: return null
            String(bytes, Charsets.UTF_8)
        } else trimmed
        return runCatching {
            val o = JSONObject(jsonStr)
            val ip = o.optString("hostIp").trim()
            if (ip.isBlank()) return null
            val profile = Ps4DeviceProfile(
                name = o.optString("name").ifBlank { "PS4 $ip" },
                hostIp = ip,
                ftpPort = o.optInt("ftpPort", 2121).coerceIn(1, 65535),
                pkgApiPort = o.optInt("pkgApiPort", 12800).coerceIn(1, 65535),
                binLoaderPort = o.optInt("binLoaderPort", 9090).coerceIn(1, 65535),
                ftpUsername = "anonymous",
                ftpPassword = ""
            )
            val meta = NoorHubDeviceMeta(
                profileId = profile.id,
                model = NoorHubConsoleModel.fromId(o.optString("model")),
                preferredStack = NoorHubStackMode.fromId(o.optString("stack")),
                elfldrPort = o.optInt("elfldrPort", 9021).coerceIn(1, 65535),
                webUiPort = o.optInt("webUiPort", 8080).coerceIn(1, 65535),
                companionPort = o.optInt("companionPort", 9095).coerceIn(1, 65535)
            )
            profile to meta
        }.getOrNull()
    }

    fun exportFullBundleJson(
        profiles: List<Ps4DeviceProfile>,
        metaMap: Map<String, NoorHubDeviceMeta>,
        bookmarks: List<NoorHubWebBookmark>
    ): String {
        val pArr = JSONArray()
        profiles.forEach { p ->
            val m = metaMap[p.id]
            pArr.put(
                JSONObject()
                    .put("name", p.name)
                    .put("hostIp", p.hostIp)
                    .put("ftpPort", p.ftpPort)
                    .put("pkgApiPort", p.pkgApiPort)
                    .put("binLoaderPort", p.binLoaderPort)
                    .put("model", m?.model?.id ?: NoorHubConsoleModel.SLIM.id)
                    .put("firmwareNote", m?.firmwareNote.orEmpty())
                    .put("stack", m?.preferredStack?.id ?: NoorHubStackMode.AUTO_HYBRID.id)
                    .put("elfldrPort", m?.elfldrPort ?: 9021)
                    .put("webUiPort", m?.webUiPort ?: 8080)
                    .put("companionPort", m?.companionPort ?: 9095)
            )
        }
        val bArr = JSONArray()
        bookmarks.forEach { b ->
            bArr.put(
                JSONObject()
                    .put("title", b.title)
                    .put("url", b.url)
                    .put("description", b.description)
            )
        }
        return JSONObject()
            .put("schema", "noorhub.bundle.v1")
            .put("exportedAt", System.currentTimeMillis())
            .put("note", "Safe password-free NoorHub configuration bundle")
            .put("profiles", pArr)
            .put("bookmarks", bArr)
            .toString(2)
    }

    companion object {
        private const val PREFS_NAME = "noor_hub_v1"
        private const val KEY_META = "device_meta"
        private const val KEY_BOOKMARKS = "web_bookmarks"
        private const val KEY_PAYLOADS = "saved_payloads"
        private const val KEY_SESSION = "temp_session"
        private const val KEY_SESSION_HISTORY = "temp_session_history"
        private const val KEY_COMPACT = "compact_density"
    }
}
