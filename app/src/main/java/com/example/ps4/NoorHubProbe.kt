package com.example.ps4

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPReply
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.time.Duration
import kotlin.math.abs

/**
 * NoorHubProbe (NoorOS 0.1.3):
 * Dedicated concurrent network capability scanner for PS4 (GoldHEN + ps4-payload-dev stack).
 * - Triple TCP Ping (avgMs & jitterMs) for 2121, 9090, 9020/9021, 8080, 12800, 9095
 * - Smart Connection Health Score & Readiness Grade (0–100)
 * - Live read-only Companion (9095) JSON status reader
 * - FTP /data/pkg storage inspection + local ps4_staging cache byte counter
 * - Zero-secret diagnostics formatter for GitHub Issues (TXT/Markdown & JSON)
 */
class NoorHubProbe(private val context: Context) {

    fun getPhoneLanIpv4(): String? = runCatching {
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
        for (iface in ifaces) {
            if (!iface.isUp || iface.isLoopback) continue
            for (addr in iface.inetAddresses) {
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    return@runCatching addr.hostAddress
                }
            }
        }
        null
    }.getOrNull()

    fun subnetMatches(phoneIp: String?, ps4Ip: String): Boolean? {
        if (phoneIp.isNullOrBlank()) return null
        val p1 = phoneIp.trim().split('.')
        val p2 = ps4Ip.trim().split('.')
        if (p1.size != 4 || p2.size != 4) return null
        return p1[0] == p2[0] && p1[1] == p2[1] && p1[2] == p2[2]
    }

    fun tripleTcpPing(host: String, port: Int, timeoutMs: Int = 900): Triple<Boolean, Long, Long> {
        val times = mutableListOf<Long>()
        repeat(3) {
            val t0 = System.currentTimeMillis()
            val ok = runCatching {
                Socket().use { s ->
                    s.connect(InetSocketAddress(host, port), timeoutMs)
                    true
                }
            }.getOrDefault(false)
            if (ok) {
                times += (System.currentTimeMillis() - t0).coerceAtLeast(1L)
            } else if (times.isEmpty()) {
                return Triple(false, 0L, 0L)
            }
        }
        if (times.isEmpty()) return Triple(false, 0L, 0L)
        val avg = times.average().toLong()
        val jitter = if (times.size > 1) {
            times.zipWithNext { a, b -> abs(a - b) }.average().toLong()
        } else 0L
        return Triple(true, avg, jitter)
    }

    suspend fun readCompanionStatus(host: String, port: Int = 9095, timeoutMs: Int = 1500): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                Socket().use { s ->
                    s.soTimeout = timeoutMs
                    s.connect(InetSocketAddress(host.trim(), port), 1200)
                    val bytes = ByteArray(2048)
                    val n = s.getInputStream().read(bytes)
                    if (n > 0) String(bytes, 0, n, Charsets.UTF_8).trim() else null
                }
            }.getOrNull()
        }

    suspend fun probeAllCapabilities(
        profile: Ps4DeviceProfile,
        meta: NoorHubDeviceMeta,
        checkSessionRemote: suspend (Ps4DeviceProfile) -> Boolean
    ): NoorHubCapabilityReport = withContext(Dispatchers.IO) {
        val host = profile.hostIp.trim()
        val phoneIp = getPhoneLanIpv4()
        val portSpecs = listOf(
            Triple(profile.ftpPort, "FTP / ftpsrv", "2121"),
            Triple(profile.pkgApiPort, "Remote PKG API", "RPI"),
            Triple(profile.binLoaderPort, "GoldHEN BinLoader", "GH"),
            Triple(meta.elfldrPort, "Open-Source elfldr", "OPEN"),
            Triple(9020, "elfldr (بديل)", "OPEN"),
            Triple(meta.webUiPort, "Open-Source websrv", "WEB"),
            Triple(meta.companionPort, "NoorOS Companion", "STATUS")
        ).distinctBy { it.first }

        val statuses = coroutineScope {
            portSpecs.map { (port, label, stackTag) ->
                async(Dispatchers.IO) {
                    val (open, avg, jitter) = tripleTcpPing(host, port)
                    val hint = when {
                        open -> "مفتوح وجاهز"
                        port == 2121 -> "فعّل FTP أو ftpsrv على PS4"
                        port == 12800 -> "فعّل Remote PKG Installer أو استخدم FTP"
                        port == 9090 -> "فعّل BinLoader من إعدادات GoldHEN"
                        port == 9021 || port == 9020 -> "اختياري: شغّل elfldr المفتوح المصدر"
                        port == 8080 -> "اختياري: شغّل websrv لواجهة الويب"
                        port == 9095 -> "اختياري: شغّل NoorOS Companion (قراءة فقط)"
                        else -> "المنفذ مغلق حالياً"
                    }
                    NoorHubPortStatus(port, label, stackTag, open, avg, jitter, hint)
                }
            }.awaitAll()
        }

        val companionJson = if (statuses.any { it.port == meta.companionPort && it.open }) {
            readCompanionStatus(host, meta.companionPort)
        } else null

        val remoteSessionExists = if (statuses.any { it.port == profile.ftpPort && it.open }) {
            checkSessionRemote(profile)
        } else null

        val openTimes = statuses.filter { it.open && it.avgMs > 0L }
        val overallAvg = if (openTimes.isNotEmpty()) openTimes.map { it.avgMs }.average().toLong() else 0L
        val overallJitter = if (openTimes.isNotEmpty()) openTimes.map { it.jitterMs }.average().toLong() else 0L

        val detectedStack = when {
            statuses.any { (it.port == meta.elfldrPort || it.port == 9020 || it.port == meta.webUiPort) && it.open } &&
                !statuses.any { (it.port == profile.binLoaderPort || it.port == profile.pkgApiPort) && it.open } ->
                NoorHubStackMode.OPEN_SOURCE_STACK
            statuses.any { (it.port == profile.binLoaderPort || it.port == profile.pkgApiPort) && it.open } &&
                !statuses.any { (it.port == meta.elfldrPort || it.port == meta.webUiPort) && it.open } ->
                NoorHubStackMode.GOLDHEN
            else -> NoorHubStackMode.AUTO_HYBRID
        }

        NoorHubCapabilityReport(
            hostIp = host,
            checkedAtMs = System.currentTimeMillis(),
            ports = statuses,
            detectedStack = detectedStack,
            companionJson = companionJson,
            remoteSessionInstalled = remoteSessionExists,
            phoneIp = phoneIp,
            subnetMatches = subnetMatches(phoneIp, host),
            averageMs = overallAvg,
            jitterMs = overallJitter
        )
    }

    fun computeReadinessScore(report: NoorHubCapabilityReport?): NoorHubReadinessScore {
        if (report == null) {
            return NoorHubReadinessScore(
                score = 0,
                gradeLabel = "غير مفحوص",
                tips = listOf("اضغط «فحص 7 منافذ» لتقييم جاهزية الكونسول والشبكة.")
            )
        }
        var score = 0
        val tips = mutableListOf<String>()

        // Subnet match (15 pts)
        when (report.subnetMatches) {
            true -> score += 15
            false -> tips += "الهاتف وPS4 ليسا على نفس الشبكة الفرعية (Subnet)."
            null -> tips += "تحقق من اتصال Wi-Fi المحلي."
        }

        // Latency & jitter stability (20 pts)
        if (report.openCount > 0) {
            score += when {
                report.averageMs <= 15L -> 15
                report.averageMs <= 45L -> 11
                report.averageMs <= 100L -> 7
                else -> 3
            }
            score += when {
                report.jitterMs <= 8L -> 5
                report.jitterMs <= 25L -> 3
                else -> 1
            }
            if (report.jitterMs > 25L) {
                tips += "التذبذب (jitter) مرتفع (${report.jitterMs}ms)؛ يُفضّل Ethernet للكونسول."
            }
        } else {
            tips += "لا توجد منافذ مفتوحة حالياً — تأكد من عنوان IP وتشغيل الخدمات على PS4."
        }

        // Transfer routes (30 pts)
        if (report.ftpOpen) score += 20 else tips += "فعّل FTP/ftpsrv (2121) للجلسة المؤقتة والنقل الاحتياطي."
        if (report.rpiOpen) score += 10 else tips += "RPI (12800) مغلق — سيعمل FTP تلقائياً عند النقل."

        // Payload loader (20 pts)
        if (report.binLoaderOpen || report.elfldrOpen) {
            score += 20
        } else {
            tips += "فعّل BinLoader (9090) أو elfldr (9021/9020) لإرسال ملفات .bin/.elf."
        }

        // Bonus ecosystem services (15 pts)
        if (report.webSrvOpen) score += 8
        if (report.companionOpen) score += 7

        val finalScore = score.coerceIn(0, 100)
        val grade = when {
            finalScore >= 85 -> "ممتاز • جاهز بالكامل"
            finalScore >= 60 -> "جيد • جاهز للنقل"
            finalScore >= 30 -> "جزئي • يحتاج خدمات"
            else -> "منخفض • غير جاهز"
        }
        return NoorHubReadinessScore(
            score = finalScore,
            gradeLabel = grade,
            tips = tips.take(4),
            isReadyForTransfer = report.ftpOpen || report.rpiOpen,
            isReadyForPayload = report.binLoaderOpen || report.elfldrOpen
        )
    }

    fun getLocalStagingBytes(): Long = runCatching {
        val dir = File(context.cacheDir, "ps4_staging")
        if (!dir.exists()) return@runCatching 0L
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)

    suspend fun inspectFtpStorage(profile: Ps4DeviceProfile): NoorHubFtpStorageSummary =
        withContext(Dispatchers.IO) {
            val localBytes = getLocalStagingBytes()
            var ftp: FTPClient? = null
            try {
                ftp = openFtp(profile)
                val pkgFiles = runCatching { ftp.listFiles("/data/pkg") }.getOrNull()
                val pkgExists = pkgFiles != null
                val realFiles = pkgFiles?.filter { it.isFile } ?: emptyList()
                val totalPkgBytes = realFiles.sumOf { it.size.coerceAtLeast(0L) }
                val hubNames = runCatching { ftp.listNames(NoorHubTempSession.SAFE_REMOTE_DIR) }.getOrNull()
                val sessionInstalled = hubNames?.any {
                    it.endsWith(NoorHubTempSession.CONFIG_FILE, ignoreCase = true)
                } == true

                NoorHubFtpStorageSummary(
                    pkgDirExists = pkgExists,
                    pkgFileCount = realFiles.size,
                    pkgTotalBytes = totalPkgBytes,
                    sessionInstalled = sessionInstalled,
                    localStagingBytes = localBytes,
                    checkedAtMs = System.currentTimeMillis()
                )
            } catch (e: Exception) {
                NoorHubFtpStorageSummary(
                    localStagingBytes = localBytes,
                    checkedAtMs = System.currentTimeMillis(),
                    error = e.message ?: "تعذّر فحص FTP"
                )
            } finally {
                runCatching { ftp?.logout() }
                runCatching { ftp?.disconnect() }
            }
        }

    internal fun openFtp(profile: Ps4DeviceProfile): FTPClient {
        val ftp = FTPClient()
        ftp.controlEncoding = "UTF-8"
        ftp.connectTimeout = 5000
        ftp.defaultTimeout = 10000
        ftp.bufferSize = 64 * 1024
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ftp.setDataTimeout(Duration.ofSeconds(15))
        } else {
            @Suppress("DEPRECATION")
            ftp.setDataTimeout(15000)
        }
        ftp.connect(profile.hostIp.trim(), profile.ftpPort)
        if (!FTPReply.isPositiveCompletion(ftp.replyCode)) {
            ftp.disconnect()
            throw IllegalStateException("FTP rejected (${ftp.replyCode})")
        }
        val user = profile.ftpUsername.ifBlank { "anonymous" }
        if (!ftp.login(user, profile.ftpPassword)) {
            ftp.disconnect()
            throw IllegalStateException("فشل تسجيل دخول FTP")
        }
        ftp.enterLocalPassiveMode()
        ftp.setFileType(FTP.BINARY_FILE_TYPE)
        return ftp
    }

    fun formatFullDiagnostics(
        profile: Ps4DeviceProfile,
        meta: NoorHubDeviceMeta,
        report: NoorHubCapabilityReport?,
        readiness: NoorHubReadinessScore = computeReadinessScore(report)
    ): String = buildString {
        appendLine("=== NoorOS v0.1.3 — NoorHub Diagnostics (GitHub Issue Ready) ===")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) | ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Device: ${profile.name} (${meta.model.arabicLabel} / ${meta.model.codeLabel})")
        if (meta.firmwareNote.isNotBlank()) appendLine("FW Ref: ${meta.firmwareNote}")
        appendLine("Host IP: ${profile.hostIp}")
        appendLine("Preferred Stack: ${meta.preferredStack.shortTag}")
        appendLine("Readiness Score: ${readiness.score}/100 (${readiness.gradeLabel})")
        report?.let { r ->
            appendLine("Phone LAN IP: ${r.phoneIp ?: "unknown"}")
            appendLine("Subnet Match: ${r.subnetMatches ?: "unknown"}")
            appendLine("Detected Stack: ${r.detectedStack.shortTag}")
            appendLine("Avg Latency: ${r.averageMs}ms | Jitter: ${r.jitterMs}ms")
            appendLine("Remote /data/noorhub/: ${r.remoteSessionInstalled ?: "unchecked"}")
            appendLine("Ports:")
            r.ports.forEach { p ->
                appendLine("  :${p.port} [${p.stackTag}] ${if (p.open) "ONLINE (${p.avgMs}ms, jitter ${p.jitterMs}ms)" else "CLOSED"} - ${p.label}")
            }
            if (!r.companionJson.isNullOrBlank()) {
                appendLine("Companion 9095 JSON: ${r.companionJson}")
            }
        } ?: appendLine("(لم يُنفّذ فحص بعد)")
        appendLine("Safety: 9090/9020/9021 block PKG JSON | /data/noorhub only | Passwords omitted")
    }

    fun formatDiagnosticsJson(
        profile: Ps4DeviceProfile,
        meta: NoorHubDeviceMeta,
        report: NoorHubCapabilityReport?,
        readiness: NoorHubReadinessScore = computeReadinessScore(report),
        storage: NoorHubFtpStorageSummary? = null
    ): String {
        val portsArr = JSONArray()
        report?.ports?.forEach { p ->
            portsArr.put(
                JSONObject()
                    .put("port", p.port)
                    .put("stack", p.stackTag)
                    .put("label", p.label)
                    .put("open", p.open)
                    .put("avgMs", p.avgMs)
                    .put("jitterMs", p.jitterMs)
            )
        }
        return JSONObject()
            .put("schema", "noorhub.diagnostics.v1")
            .put("appVersion", "0.1.3")
            .put("versionCode", 13)
            .put("androidApi", Build.VERSION.SDK_INT)
            .put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}")
            .put("consoleName", profile.name)
            .put("consoleModel", meta.model.id)
            .put("firmwareRef", meta.firmwareNote)
            .put("hostIp", profile.hostIp)
            .put("preferredStack", meta.preferredStack.id)
            .put("detectedStack", report?.detectedStack?.id ?: "unknown")
            .put("readinessScore", readiness.score)
            .put("readinessGrade", readiness.gradeLabel)
            .put("subnetMatches", report?.subnetMatches)
            .put("avgLatencyMs", report?.averageMs ?: 0L)
            .put("jitterMs", report?.jitterMs ?: 0L)
            .put("remoteSessionInstalled", report?.remoteSessionInstalled)
            .put("localStagingBytes", storage?.localStagingBytes ?: getLocalStagingBytes())
            .put("ports", portsArr)
            .put("safetyNote", "Passwords and secrets strictly excluded")
            .toString(2)
    }

    fun isBatteryLowForBigTransfer(): Boolean = runCatching {
        val intent = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
            status == android.os.BatteryManager.BATTERY_STATUS_FULL
        if (level < 0 || scale <= 0 || charging) false else (level * 100 / scale) < 15
    }.getOrDefault(false)
}
