package com.example.ps4

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.net.ftp.FTPClient
import java.io.ByteArrayInputStream

/**
 * NoorHubSessionManager (NoorOS 0.1.3):
 * Dedicated safe manager for the temporary PS4 Settings-styled NoorHub web panel.
 *
 * Security Guarantees:
 * - Path lock: strictly allows reads/writes/deletes inside "/data/noorhub" ONLY.
 *   Never touches /system, /system_ex, /user, or SceShellUI memory.
 * - Zero passwords in config.json, index.html, history, or QR codes.
 * - Dual quick-launch URLs: direct PS4 Browser link & websrv (:8080) link.
 */
class NoorHubSessionManager(
    private val probe: NoorHubProbe,
    private val store: NoorHubStore
) {
    private val forbiddenSegments = listOf("..", "/system", "SceShellUI", "/app0", "/preinst")

    fun assertSafeRemoteDir(dir: String): String {
        val clean = dir.trim().trimEnd('/')
        require(clean == NoorHubTempSession.SAFE_REMOTE_DIR) {
            "قفل الأمان: يُمنع أي وصول خارج ${NoorHubTempSession.SAFE_REMOTE_DIR}"
        }
        require(forbiddenSegments.none { clean.contains(it, ignoreCase = true) }) {
            "تم حظر مسار غير آمن"
        }
        return clean
    }

    fun buildDualLaunchUrls(hostIp: String, webUiPort: Int): Pair<String, String> {
        val cleanIp = hostIp.trim()
        val webSrvUrl = "http://$cleanIp:$webUiPort/noorhub/index.html"
        val browserUrl = "http://$cleanIp:$webUiPort/"
        return browserUrl to webSrvUrl
    }

    suspend fun checkRemoteSessionInstalled(profile: Ps4DeviceProfile): Boolean =
        withContext(Dispatchers.IO) {
            val targetDir = assertSafeRemoteDir(NoorHubTempSession.SAFE_REMOTE_DIR)
            var ftp: FTPClient? = null
            try {
                ftp = probe.openFtp(profile)
                val files = ftp.listNames(targetDir)
                files?.any { it.endsWith(NoorHubTempSession.CONFIG_FILE, ignoreCase = true) } == true
            } catch (_: Exception) {
                false
            } finally {
                runCatching { ftp?.logout() }
                runCatching { ftp?.disconnect() }
            }
        }

    suspend fun deployTempSession(
        profile: Ps4DeviceProfile,
        meta: NoorHubDeviceMeta,
        report: NoorHubCapabilityReport?,
        duration: NoorHubSessionDuration
    ): Result<Pair<NoorHubTempSession, List<NoorHubSessionHistoryEntry>>> = withContext(Dispatchers.IO) {
        val targetDir = assertSafeRemoteDir(NoorHubTempSession.SAFE_REMOTE_DIR)
        var ftp: FTPClient? = null
        try {
            val started = System.currentTimeMillis()
            val html = NoorHubHtmlGenerator.buildSettingsStyledHtml(profile, meta, report, duration)
            val cfg = NoorHubHtmlGenerator.buildConfigJson(profile, meta, duration, started)

            ftp = probe.openFtp(profile)
            runCatching { ftp.makeDirectory("/data") }
            runCatching { ftp.makeDirectory(targetDir) }

            val htmlOk = ftp.storeFile(
                "$targetDir/${NoorHubTempSession.ENTRY_FILE}",
                ByteArrayInputStream(html.toByteArray(Charsets.UTF_8))
            )
            val cfgOk = ftp.storeFile(
                "$targetDir/${NoorHubTempSession.CONFIG_FILE}",
                ByteArrayInputStream(cfg.toByteArray(Charsets.UTF_8))
            )
            if (!htmlOk || !cfgOk) {
                throw IllegalStateException("تعذّر حفظ ملفات الجلسة داخل $targetDir: ${ftp.replyString?.trim()}")
            }

            val (_, webSrvUrl) = buildDualLaunchUrls(profile.hostIp, meta.webUiPort)
            val session = NoorHubTempSession(
                profileId = profile.id,
                active = true,
                hostIp = profile.hostIp.trim(),
                duration = duration,
                startedAtMs = started,
                remoteDir = targetDir,
                entryUrl = webSrvUrl
            )
            store.saveTempSession(session)

            val history = store.appendSessionHistory(
                NoorHubSessionHistoryEntry(
                    profileId = profile.id,
                    profileName = profile.name,
                    hostIp = profile.hostIp.trim(),
                    model = meta.model,
                    stack = meta.preferredStack,
                    duration = duration,
                    startedAtMs = started,
                    entryUrl = webSrvUrl,
                    statusLabel = "نُشرت بأمان في /data/noorhub/"
                )
            )
            Result.success(session to history)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { ftp?.logout() }
            runCatching { ftp?.disconnect() }
        }
    }

    suspend fun removeTempSession(profile: Ps4DeviceProfile): Result<List<NoorHubSessionHistoryEntry>> =
        withContext(Dispatchers.IO) {
            val targetDir = assertSafeRemoteDir(NoorHubTempSession.SAFE_REMOTE_DIR)
            var ftp: FTPClient? = null
            try {
                ftp = probe.openFtp(profile)
                runCatching { ftp.deleteFile("$targetDir/${NoorHubTempSession.ENTRY_FILE}") }
                runCatching { ftp.deleteFile("$targetDir/${NoorHubTempSession.CONFIG_FILE}") }
                runCatching { ftp.removeDirectory(targetDir) }
                store.saveTempSession(NoorHubTempSession(profileId = profile.id, active = false))
                val updatedHistory = store.appendSessionHistory(
                    NoorHubSessionHistoryEntry(
                        profileId = profile.id,
                        profileName = profile.name,
                        hostIp = profile.hostIp.trim(),
                        model = NoorHubConsoleModel.SLIM,
                        stack = NoorHubStackMode.AUTO_HYBRID,
                        duration = NoorHubSessionDuration.MANUAL,
                        startedAtMs = System.currentTimeMillis(),
                        entryUrl = "",
                        statusLabel = "أُنهيت ونُظّفت من /data/noorhub/"
                    )
                )
                Result.success(updatedHistory)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                runCatching { ftp?.logout() }
                runCatching { ftp?.disconnect() }
            }
        }
}
