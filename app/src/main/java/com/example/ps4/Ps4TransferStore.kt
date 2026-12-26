package com.example.ps4

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Persistent storage for the v0.1.1 PS4 transfer queue, transfer preferences,
 * app-private staging temp files (no broad storage permissions), and safe profile JSON export/import.
 */
class Ps4TransferStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): TransferSettings = TransferSettings(
        keepWakeLock = prefs.getBoolean("keep_wakelock", true),
        computeSha256 = prefs.getBoolean("compute_sha256", false),
        bandwidthLimitKbPerSec = prefs.getInt("bw_limit_kbps", 0).coerceAtLeast(0),
        preferGhostStream = prefs.getBoolean("prefer_ghost", false),
        trySegmentedFtp = prefs.getBoolean("try_segmented_ftp", true),
        hapticFeedback = prefs.getBoolean("haptic_feedback", true)
    )

    fun saveSettings(s: TransferSettings) {
        prefs.edit()
            .putBoolean("keep_wakelock", s.keepWakeLock)
            .putBoolean("compute_sha256", s.computeSha256)
            .putInt("bw_limit_kbps", s.bandwidthLimitKbPerSec.coerceAtLeast(0))
            .putBoolean("prefer_ghost", s.preferGhostStream)
            .putBoolean("try_segmented_ftp", s.trySegmentedFtp)
            .putBoolean("haptic_feedback", s.hapticFeedback)
            .apply()
    }

    fun loadJobs(): List<TransferJob> {
        val raw = prefs.getString(KEY_JOBS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val rawStatus = TransferJobStatus.fromId(o.optString("status"))
                    val restoredStatus = if (rawStatus.isActive) TransferJobStatus.PAUSED else rawStatus
                    val restoredErr = if (rawStatus.isActive) {
                        "توقف تلقائياً عند إغلاق التطبيق — اضغط استئناف"
                    } else {
                        o.optString("errorMessage").takeIf { it.isNotBlank() }
                    }
                    val samplesArr = o.optJSONArray("speedSamples") ?: JSONArray()
                    val samples = buildList {
                        for (j in 0 until samplesArr.length()) add(samplesArr.optLong(j, 0L))
                    }
                    add(
                        TransferJob(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            fileName = o.optString("fileName").ifBlank { "package.pkg" },
                            sourceUrl = o.optString("sourceUrl"),
                            localFilePath = o.optString("localFilePath"),
                            profileId = o.optString("profileId"),
                            profileName = o.optString("profileName"),
                            targetDir = o.optString("targetDir").ifBlank { "/data/pkg" },
                            chosenRoute = TransferRoute.fromId(o.optString("chosenRoute")),
                            status = restoredStatus,
                            bytesDone = o.optLong("bytesDone", 0L).coerceAtLeast(0L),
                            totalBytes = o.optLong("totalBytes", 0L).coerceAtLeast(0L),
                            speedBytesPerSec = 0L,
                            etaSeconds = null,
                            speedSamples = samples.takeLast(24),
                            sha256 = o.optString("sha256").takeIf { it.isNotBlank() },
                            routeReason = o.optString("routeReason"),
                            errorMessage = restoredErr,
                            supportsRanges = o.optBoolean("supportsRanges", false),
                            stagedFileDeleted = o.optBoolean("stagedFileDeleted", false),
                            segmentCount = o.optInt("segmentCount", 1).coerceAtLeast(1),
                            ftpBufferKb = o.optInt("ftpBufferKb", 128).coerceAtLeast(32),
                            ftpFallbackUsed = o.optBoolean("ftpFallbackUsed", false),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveJobs(jobs: List<TransferJob>) {
        val arr = JSONArray()
        jobs.take(50).forEach { j ->
            val samplesArr = JSONArray()
            j.speedSamples.takeLast(24).forEach { samplesArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", j.id)
                    .put("fileName", j.fileName)
                    .put("sourceUrl", j.sourceUrl)
                    .put("localFilePath", j.localFilePath)
                    .put("profileId", j.profileId)
                    .put("profileName", j.profileName)
                    .put("targetDir", j.targetDir)
                    .put("chosenRoute", j.chosenRoute.id)
                    .put("status", j.status.id)
                    .put("bytesDone", j.bytesDone)
                    .put("totalBytes", j.totalBytes)
                    .put("speedSamples", samplesArr)
                    .put("sha256", j.sha256.orEmpty())
                    .put("routeReason", j.routeReason)
                    .put("errorMessage", j.errorMessage.orEmpty())
                    .put("supportsRanges", j.supportsRanges)
                    .put("stagedFileDeleted", j.stagedFileDeleted)
                    .put("segmentCount", j.segmentCount)
                    .put("ftpBufferKb", j.ftpBufferKb)
                    .put("ftpFallbackUsed", j.ftpFallbackUsed)
                    .put("createdAtMs", j.createdAtMs)
                    .put("updatedAtMs", j.updatedAtMs)
            )
        }
        prefs.edit().putString(KEY_JOBS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "noor_ps4_transfers_v1"
        private const val KEY_JOBS = "jobs_v1"
        private const val STAGING_FOLDER = "ps4_staging"

        fun stagingDir(context: Context): File {
            val dir = File(context.applicationContext.cacheDir, STAGING_FOLDER)
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

        fun stagingFiles(context: Context): List<File> =
            stagingDir(context).listFiles()?.filter { it.isFile }.orEmpty()

        fun stagingSizeBytes(context: Context): Long =
            stagingFiles(context).sumOf { it.length() }

        fun clearStaging(context: Context): Pair<Int, Long> {
            var count = 0
            var bytes = 0L
            stagingFiles(context).forEach { f ->
                val len = f.length()
                if (runCatching { f.delete() }.getOrDefault(false)) {
                    count++
                    bytes += len
                }
            }
            return count to bytes
        }

        fun safeFileName(raw: String, fallback: String = "package.pkg"): String {
            val base = raw.trim()
                .substringBefore('?')
                .substringBefore('#')
                .substringAfterLast('/')
                .replace(Regex("[^a-zA-Z0-9._\\-\\u0600-\\u06FF]"), "_")
                .replace("..", "_")
                .trim('.', '_')
            return base.ifBlank { fallback }.take(120)
        }

        fun exportProfilesJson(profiles: List<Ps4DeviceProfile>, includePasswords: Boolean = false): String {
            val arr = JSONArray()
            profiles.forEach { p ->
                arr.put(
                    JSONObject()
                        .put("name", p.name)
                        .put("hostIp", p.hostIp)
                        .put("ftpPort", p.ftpPort)
                        .put("pkgApiPort", p.pkgApiPort)
                        .put("pkgApiPath", p.pkgApiPath)
                        .put("binLoaderPort", p.binLoaderPort)
                        .put("ftpUsername", p.ftpUsername)
                        .put("ftpPassword", if (includePasswords) p.ftpPassword else "")
                        .put("payloadMode", p.payloadMode.id)
                )
            }
            return JSONObject()
                .put("format", "nooros-ps4-profiles")
                .put("version", "0.1.4")
                .put("profiles", arr)
                .toString(2)
        }

        fun importProfilesJson(json: String): List<Ps4DeviceProfile> {
            return try {
                val root = JSONObject(json)
                val arr = root.optJSONArray("profiles") ?: return emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val name = o.optString("name").trim()
                        val host = o.optString("hostIp").trim()
                        if (name.isBlank() || host.isBlank()) continue
                        add(
                            Ps4DeviceProfile(
                                name = name,
                                hostIp = host,
                                ftpPort = o.optInt("ftpPort", 2121).coerceIn(1, 65535),
                                pkgApiPort = o.optInt("pkgApiPort", 12800).coerceIn(1, 65535),
                                pkgApiPath = Ps4ProfileStore.normalizeApiPath(o.optString("pkgApiPath", "/api/install")),
                                binLoaderPort = o.optInt("binLoaderPort", 9090).coerceIn(1, 65535),
                                ftpUsername = o.optString("ftpUsername", "anonymous").ifBlank { "anonymous" },
                                ftpPassword = o.optString("ftpPassword", ""),
                                payloadMode = PkgPayloadMode.fromId(o.optString("payloadMode"))
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
