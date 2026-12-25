package com.example.ps4

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import com.example.files.FileManagerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPReply
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.URI
import android.os.Build
import java.time.Duration
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

enum class PkgPayloadMode(val id: String, val arabicLabel: String) {
    DIRECT_PACKAGES("direct_packages", "قائمة packages (RPI القياسي)"),
    SINGLE_URL("single_url", "رابط مفرد (url)");

    companion object {
        fun fromId(id: String?): PkgPayloadMode =
            entries.firstOrNull { it.id == id } ?: DIRECT_PACKAGES
    }
}

data class Ps4DeviceProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val hostIp: String,
    val ftpPort: Int = 2121,
    val pkgApiPort: Int = 12800,
    val pkgApiPath: String = "/api/install",
    val binLoaderPort: Int = 9090,
    val ftpUsername: String = "anonymous",
    val ftpPassword: String = "",
    val payloadMode: PkgPayloadMode = PkgPayloadMode.DIRECT_PACKAGES
)

data class Ps4PortProbe(
    val port: Int,
    val online: Boolean,
    val latencyMs: Long,
    val error: String? = null
)

data class Ps4ProbeResult(
    val hostIp: String,
    val ftp: Ps4PortProbe,
    val pkgApi: Ps4PortProbe,
    val binLoader: Ps4PortProbe,
    val checkedAtMs: Long = System.currentTimeMillis()
) {
    val anyOnline: Boolean get() = ftp.online || pkgApi.online || binLoader.online
}

data class Ps4DiscoveredDevice(
    val ip: String,
    val openPorts: List<Int>,
    val bestLatencyMs: Long
)

data class Ps4FtpEntry(
    val name: String,
    val fullPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long
)

data class Ps4PkgHeadInfo(
    val url: String,
    val reachable: Boolean,
    val httpCode: Int?,
    val contentLengthBytes: Long?,
    val contentType: String?,
    val warning: String?
)

data class Ps4PkgHistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val deviceName: String,
    val endpoint: String,
    val urls: List<String>,
    val success: Boolean,
    val summary: String
)

data class Ps4LogEntry(
    val category: String,
    val target: String,
    val success: Boolean,
    val latencyMs: Long,
    val summary: String,
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis()
)

data class Ps4OpResult<T>(
    val data: T?,
    val error: String? = null,
    val log: Ps4LogEntry
)

data class Ps4FtpDiagnostics(
    val banner: String,
    val systemType: String,
    val rttMs: Long,
    val phoneFreeBytes: Long
)

class Ps4ProfileStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProfiles(): List<Ps4DeviceProfile> {
        val raw = prefs.getString(KEY_PROFILES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val host = o.optString("hostIp").trim()
                    val name = o.optString("name").trim()
                    if (host.isBlank() || name.isBlank()) continue
                    add(
                        Ps4DeviceProfile(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = name,
                            hostIp = host,
                            ftpPort = o.optInt("ftpPort", 2121).coerceIn(1, 65535),
                            pkgApiPort = o.optInt("pkgApiPort", 12800).coerceIn(1, 65535),
                            pkgApiPath = o.optString("pkgApiPath", "/api/install").ifBlank { "/api/install" },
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

    fun saveProfiles(profiles: List<Ps4DeviceProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name.trim())
                    .put("hostIp", p.hostIp.trim())
                    .put("ftpPort", p.ftpPort)
                    .put("pkgApiPort", p.pkgApiPort)
                    .put("pkgApiPath", normalizeApiPath(p.pkgApiPath))
                    .put("binLoaderPort", p.binLoaderPort)
                    .put("ftpUsername", p.ftpUsername.ifBlank { "anonymous" })
                    .put("ftpPassword", p.ftpPassword)
                    .put("payloadMode", p.payloadMode.id)
            )
        }
        prefs.edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    fun getLastSelectedId(): String? = prefs.getString(KEY_LAST_ID, null)

    fun setLastSelectedId(id: String?) {
        prefs.edit().apply {
            if (id.isNullOrBlank()) remove(KEY_LAST_ID) else putString(KEY_LAST_ID, id)
        }.apply()
    }

    fun loadHistory(): List<Ps4PkgHistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val urlsArr = o.optJSONArray("urls") ?: JSONArray()
                    val urls = buildList {
                        for (j in 0 until urlsArr.length()) {
                            val u = urlsArr.optString(j)
                            if (u.isNotBlank()) add(u)
                        }
                    }
                    add(
                        Ps4PkgHistoryItem(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                            deviceName = o.optString("deviceName"),
                            endpoint = o.optString("endpoint"),
                            urls = urls,
                            success = o.optBoolean("success", false),
                            summary = o.optString("summary")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveHistory(items: List<Ps4PkgHistoryItem>) {
        val arr = JSONArray()
        items.take(30).forEach { item ->
            val uArr = JSONArray()
            item.urls.forEach { uArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("timestampMs", item.timestampMs)
                    .put("deviceName", item.deviceName)
                    .put("endpoint", item.endpoint)
                    .put("urls", uArr)
                    .put("success", item.success)
                    .put("summary", item.summary)
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "noor_ps4_bridge"
        private const val KEY_PROFILES = "profiles_v1"
        private const val KEY_LAST_ID = "last_id_v1"
        private const val KEY_HISTORY = "pkg_history_v1"

        fun normalizeApiPath(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return "/api/install"
            return if (trimmed.startsWith("/")) trimmed else "/$trimmed"
        }
    }
}

/**
 * Real PS4 / GoldHEN network engine for NoorOS v0.1.1:
 * - TCP probe & concurrent /24 LAN auto-scanner (no mock devices)
 * - Full Apache Commons Net FTP client on Dispatchers.IO (list, mkdir, rename, delete, upload, download)
 * - Multi-port Remote PKG Installer JSON client (strictly blocks port 9090 to protect BinLoader)
 * - Raw TCP BinLoader sender for .bin/.elf payloads on port 9090 (or custom)
 */
class Ps4BridgeClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun maskSecrets(text: String, profile: Ps4DeviceProfile?): String {
        val pwd = profile?.ftpPassword.orEmpty()
        return if (pwd.isNotBlank()) text.replace(pwd, "***") else text
    }

    fun isValidHost(host: String): Boolean {
        val h = host.trim()
        if (h.isEmpty() || h.length > 128) return false
        if (h.any { it.isWhitespace() || it.code < 0x20 || it == '/' || it == ':' }) return false
        return true
    }

    fun checkUrlForPs4Warning(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return "أدخل رابط .pkg مباشر أولاً"
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return "صيغة الرابط غير صالحة"
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            return "الرابط يجب أن يبدأ بـ http:// أو https://"
        }
        val host = uri.host?.lowercase().orEmpty()
        if (host.isBlank()) {
            return "اسم النطاق أو IP غير موجود في الرابط"
        }
        if (host == "localhost" || host == "127.0.0.1" || host == "0.0.0.0" || host == "::1") {
            return "تحذير: $host يشير للجهاز نفسه ولن يستطيع PS4 الوصول إليه! استخدم IP الشبكة المحلية (مثل 192.168.1.50)."
        }
        return null
    }

    fun buildInstallPayloadJson(urls: List<String>, mode: PkgPayloadMode): String {
        val clean = urls.map { it.trim() }.filter { it.isNotEmpty() }
        return when (mode) {
            PkgPayloadMode.DIRECT_PACKAGES -> {
                val arr = JSONArray()
                clean.forEach { arr.put(it) }
                JSONObject()
                    .put("type", "direct")
                    .put("packages", arr)
                    .toString(2)
            }
            PkgPayloadMode.SINGLE_URL -> {
                JSONObject()
                    .put("url", clean.firstOrNull().orEmpty())
                    .toString(2)
            }
        }
    }

    suspend fun probePort(host: String, port: Int, timeoutMs: Int = 1500): Ps4PortProbe =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            return@withContext try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host.trim(), port), timeoutMs)
                }
                val rtt = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                Ps4PortProbe(port = port, online = true, latencyMs = rtt)
            } catch (e: Exception) {
                val rtt = System.currentTimeMillis() - start
                Ps4PortProbe(port = port, online = false, latencyMs = rtt, error = e.message)
            }
        }

    suspend fun probeDevice(profile: Ps4DeviceProfile): Ps4OpResult<Ps4ProbeResult> =
        coroutineScope {
            val start = System.currentTimeMillis()
            val host = profile.hostIp.trim()
            if (!isValidHost(host)) {
                return@coroutineScope Ps4OpResult(
                    data = null,
                    error = "عنوان IP غير صالح",
                    log = Ps4LogEntry(
                        category = "TCP",
                        target = host.ifBlank { "-" },
                        success = false,
                        latencyMs = 0L,
                        summary = "عنوان IP غير صالح"
                    )
                )
            }
            val ftpDef = async { probePort(host, profile.ftpPort) }
            val pkgDef = async { probePort(host, profile.pkgApiPort) }
            val binDef = async { probePort(host, profile.binLoaderPort) }
            val res = Ps4ProbeResult(
                hostIp = host,
                ftp = ftpDef.await(),
                pkgApi = pkgDef.await(),
                binLoader = binDef.await()
            )
            val totalMs = System.currentTimeMillis() - start
            val summary = buildString {
                append("FTP:${profile.ftpPort}=${if (res.ftp.online) "ONLINE(${res.ftp.latencyMs}ms)" else "OFF"}")
                append(" | PKG:${profile.pkgApiPort}=${if (res.pkgApi.online) "ONLINE(${res.pkgApi.latencyMs}ms)" else "OFF"}")
                append(" | BIN:${profile.binLoaderPort}=${if (res.binLoader.online) "ONLINE(${res.binLoader.latencyMs}ms)" else "OFF"}")
            }
            Ps4OpResult(
                data = res,
                error = null,
                log = Ps4LogEntry(
                    category = "PROBE",
                    target = host,
                    success = res.anyOnline,
                    latencyMs = totalMs,
                    summary = summary
                )
            )
        }

    fun detectLocalIpv4Prefix(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (nif in interfaces) {
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                for (addr in addrs) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        val parts = ip.split('.')
                        if (parts.size == 4) return "${parts[0]}.${parts[1]}.${parts[2]}"
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun scanLanForPs4(
        prefix: String,
        ports: List<Int> = listOf(2121, 9090, 12800),
        onProgress: (scanned: Int, total: Int) -> Unit
    ): List<Ps4DiscoveredDevice> = withContext(Dispatchers.IO) {
        val cleanPrefix = prefix.trim().trimEnd('.')
        val parts = cleanPrefix.split('.')
        if (parts.size != 3 || parts.any { it.toIntOrNull() !in 0..255 }) {
            return@withContext emptyList()
        }
        val total = 254
        val doneCount = AtomicInteger(0)
        val sem = Semaphore(32)
        val uniquePorts = ports.distinct().filter { it in 1..65535 }

        coroutineScope {
            (1..total).map { octet ->
                async(Dispatchers.IO) {
                    sem.withPermit {
                        val ip = "$cleanPrefix.$octet"
                        val open = mutableListOf<Int>()
                        var best = Long.MAX_VALUE
                        for (port in uniquePorts) {
                            val probe = probePort(ip, port, timeoutMs = 260)
                            if (probe.online) {
                                open += port
                                if (probe.latencyMs < best) best = probe.latencyMs
                            }
                        }
                        val done = doneCount.incrementAndGet()
                        if (done % 8 == 0 || done == total) {
                            onProgress(done, total)
                        }
                        if (open.isNotEmpty()) {
                            Ps4DiscoveredDevice(ip = ip, openPorts = open, bestLatencyMs = best)
                        } else null
                    }
                }
            }.awaitAll().filterNotNull().sortedBy { it.bestLatencyMs }
        }
    }

    // ── Remote PKG Installer (HTTP JSON) ──

    suspend fun checkPkgUrlHead(rawUrl: String): Ps4PkgHeadInfo = withContext(Dispatchers.IO) {
        val warning = checkUrlForPs4Warning(rawUrl)
        val trimmed = rawUrl.trim()
        if (warning != null && !warning.startsWith("تحذير:")) {
            return@withContext Ps4PkgHeadInfo(trimmed, false, null, null, null, warning)
        }
        try {
            val req = Request.Builder().url(trimmed).head().build()
            httpClient.newCall(req).execute().use { res ->
                if (res.code == 405) {
                    val rangeReq = Request.Builder().url(trimmed).get().header("Range", "bytes=0-0").build()
                    httpClient.newCall(rangeReq).execute().use { r2 ->
                        val len = r2.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
                            ?: r2.header("Content-Length")?.toLongOrNull()
                        return@withContext Ps4PkgHeadInfo(
                            url = trimmed,
                            reachable = r2.isSuccessful || r2.code == 206,
                            httpCode = r2.code,
                            contentLengthBytes = len,
                            contentType = r2.header("Content-Type"),
                            warning = warning
                        )
                    }
                }
                val len = res.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0 }
                Ps4PkgHeadInfo(
                    url = trimmed,
                    reachable = res.isSuccessful,
                    httpCode = res.code,
                    contentLengthBytes = len,
                    contentType = res.header("Content-Type"),
                    warning = warning
                )
            }
        } catch (e: Exception) {
            Ps4PkgHeadInfo(
                url = trimmed,
                reachable = false,
                httpCode = null,
                contentLengthBytes = null,
                contentType = null,
                warning = warning ?: "فشل فحص الرابط: ${e.message ?: "خطأ شبكة"}"
            )
        }
    }

    suspend fun sendRemotePkgInstall(
        profile: Ps4DeviceProfile,
        urls: List<String>
    ): Ps4OpResult<String> = withContext(Dispatchers.IO) {
        val cleanUrls = urls.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanUrls.isEmpty()) {
            return@withContext Ps4OpResult(
                data = null,
                error = "أدخل رابط .pkg واحداً على الأقل",
                log = Ps4LogEntry("PKG", profile.hostIp, false, 0L, "لا توجد روابط لإرسالها")
            )
        }
        if (profile.pkgApiPort in setOf(9090, 9020, 9021) || profile.pkgApiPort == profile.binLoaderPort) {
            val guardMsg = "قفل أمان ثلاثي (9090/9020/9021): هذه المنافذ مخصصة حصراً لملفات البايلود الخام (.bin/.elf). تم منع إرسال PKG JSON لتفادي Invalid payload format. استخدم منفذ 12800 أو مسار FTP (2121)."
            return@withContext Ps4OpResult(
                data = null,
                error = guardMsg,
                log = Ps4LogEntry("GUARD ${profile.pkgApiPort}", "${profile.hostIp}:${profile.pkgApiPort}", false, 0L, guardMsg)
            )
        }
        val path = Ps4ProfileStore.normalizeApiPath(profile.pkgApiPath)
        val endpoint = "http://${profile.hostIp.trim()}:${profile.pkgApiPort}$path"
        val bodyJson = buildInstallPayloadJson(cleanUrls, profile.payloadMode)
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder()
                .url(endpoint)
                .post(bodyJson.toRequestBody(jsonMediaType))
                .header("Content-Type", "application/json")
                .build()
            httpClient.newCall(req).execute().use { res ->
                val latency = System.currentTimeMillis() - start
                val respText = res.body?.string().orEmpty().take(600)
                val summary = "HTTP ${res.code} (${latency}ms) • ${respText.ifBlank { "استجابة فارغة" }}"
                val ok = res.isSuccessful
                Ps4OpResult(
                    data = if (ok) summary else null,
                    error = if (ok) null else "رفض الخادم أو تعذر التثبيت: $summary",
                    log = Ps4LogEntry(
                        category = "PKG",
                        target = endpoint,
                        success = ok,
                        latencyMs = latency,
                        summary = summary
                    )
                )
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            val msg = "تعذّر الوصول لـ $endpoint — ${e.message ?: "تأكد من تفعيل خدمة PKG والمنفذ"}"
            Ps4OpResult(
                data = null,
                error = msg,
                log = Ps4LogEntry("PKG", endpoint, false, latency, msg)
            )
        }
    }

    // ── BinLoader Raw TCP Payload Sender (.bin / .elf) ──

    suspend fun sendBinPayload(
        profile: Ps4DeviceProfile,
        payloadStreamProvider: () -> InputStream?,
        label: String,
        expectedBytes: Long
    ): Ps4OpResult<Long> = withContext(Dispatchers.IO) {
        val target = "${profile.hostIp.trim()}:${profile.binLoaderPort}"
        val start = System.currentTimeMillis()
        try {
            val stream = payloadStreamProvider()
                ?: return@withContext Ps4OpResult(
                    data = null,
                    error = "تعذّرت قراءة ملف Payload المختار",
                    log = Ps4LogEntry("BIN", target, false, 0L, "فشل فتح تدفق الملف: $label")
                )
            var sentBytes = 0L
            stream.use { input ->
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(profile.hostIp.trim(), profile.binLoaderPort), 5000)
                    socket.soTimeout = 15000
                    BufferedOutputStream(socket.getOutputStream()).use { out ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val r = input.read(buf)
                            if (r <= 0) break
                            out.write(buf, 0, r)
                            sentBytes += r
                        }
                        out.flush()
                    }
                }
            }
            val latency = System.currentTimeMillis() - start
            val info = "تم إرسال «$label» (${FileManagerEngine.formatSize(sentBytes)}) إلى $target خلال ${latency}ms"
            Ps4OpResult(
                data = sentBytes,
                error = null,
                log = Ps4LogEntry("BIN", target, true, latency, info)
            )
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            val msg = "فشل إرسال Payload ($expectedBytes بايت): ${e.message ?: "تحقق من تفعيل BinLoader على ${profile.binLoaderPort}"}"
            Ps4OpResult(
                data = null,
                error = msg,
                log = Ps4LogEntry("BIN", target, false, latency, msg)
            )
        }
    }

    // ── Apache Commons Net FTP Client (GoldHEN :2121) ──

    private fun openConnectedFtp(profile: Ps4DeviceProfile): FTPClient {
        val ftp = FTPClient()
        ftp.controlEncoding = "UTF-8"
        ftp.connectTimeout = 5000
        ftp.defaultTimeout = 10000
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ftp.setDataTimeout(Duration.ofSeconds(18))
        } else {
            @Suppress("DEPRECATION")
            ftp.setDataTimeout(18000)
        }
        ftp.connect(profile.hostIp.trim(), profile.ftpPort)
        val reply = ftp.replyCode
        if (!FTPReply.isPositiveCompletion(reply)) {
            ftp.disconnect()
            throw IOException("خادم FTP رفض الاتصال (code $reply)")
        }
        val user = profile.ftpUsername.ifBlank { "anonymous" }
        val pass = profile.ftpPassword
        if (!ftp.login(user, pass)) {
            ftp.logout()
            ftp.disconnect()
            throw IOException("فشل تسجيل دخول FTP (${ftp.replyString.trim()})")
        }
        ftp.enterLocalPassiveMode()
        ftp.setFileType(FTP.BINARY_FILE_TYPE)
        return ftp
    }

    private fun closeQuietly(ftp: FTPClient?) {
        if (ftp == null) return
        runCatching { if (ftp.isConnected) ftp.logout() }
        runCatching { if (ftp.isConnected) ftp.disconnect() }
    }

    suspend fun ftpDiagnostics(profile: Ps4DeviceProfile): Ps4OpResult<Ps4FtpDiagnostics> =
        withContext(Dispatchers.IO) {
            val target = "${profile.hostIp.trim()}:${profile.ftpPort}"
            val start = System.currentTimeMillis()
            var ftp: FTPClient? = null
            try {
                ftp = openConnectedFtp(profile)
                val rtt = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                val sysType = runCatching { ftp.systemType }.getOrDefault("غير متاح")
                val banner = ftp.replyString?.trim().orEmpty().ifBlank { "متصل" }
                val phoneFree = runCatching { StatFs(Environment.getDataDirectory().path).availableBytes }.getOrDefault(0L)
                val diag = Ps4FtpDiagnostics(banner = banner, systemType = sysType, rttMs = rtt, phoneFreeBytes = phoneFree)
                Ps4OpResult(
                    data = diag,
                    error = null,
                    log = Ps4LogEntry("FTP", target, true, rtt, "جاهز • RTT ${rtt}ms • $sysType")
                )
            } catch (e: Exception) {
                val ms = System.currentTimeMillis() - start
                val msg = maskSecrets("فشل فحص FTP: ${e.message ?: "خطأ اتصال"}", profile)
                Ps4OpResult(null, msg, Ps4LogEntry("FTP", target, false, ms, msg))
            } finally {
                closeQuietly(ftp)
            }
        }

    suspend fun ftpList(profile: Ps4DeviceProfile, path: String): Ps4OpResult<List<Ps4FtpEntry>> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeFtpPath(path)
            val target = "${profile.hostIp.trim()}:${profile.ftpPort}$normalized"
            val start = System.currentTimeMillis()
            var ftp: FTPClient? = null
            try {
                ftp = openConnectedFtp(profile)
                val files = ftp.listFiles(normalized).orEmpty()
                val entries = files.mapNotNull { f ->
                    val name = f.name ?: return@mapNotNull null
                    if (name == "." || name == "..") return@mapNotNull null
                    val full = if (normalized == "/") "/$name" else "$normalized/$name"
                    Ps4FtpEntry(
                        name = name,
                        fullPath = full,
                        isDirectory = f.isDirectory,
                        sizeBytes = f.size.coerceAtLeast(0L),
                        lastModifiedMs = f.timestamp?.timeInMillis ?: 0L
                    )
                }.sortedWith(compareByDescending<Ps4FtpEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
                val ms = System.currentTimeMillis() - start
                Ps4OpResult(
                    data = entries,
                    error = null,
                    log = Ps4LogEntry("FTP LIST", target, true, ms, "${entries.size} عنصر (${ms}ms)")
                )
            } catch (e: Exception) {
                val ms = System.currentTimeMillis() - start
                val msg = maskSecrets("فشل تصفح $normalized: ${e.message ?: "خطأ"}", profile)
                Ps4OpResult(null, msg, Ps4LogEntry("FTP LIST", target, false, ms, msg))
            } finally {
                closeQuietly(ftp)
            }
        }

    suspend fun ftpCreateDirectory(profile: Ps4DeviceProfile, fullPath: String): Ps4OpResult<Boolean> =
        withContext(Dispatchers.IO) {
            val clean = normalizeFtpPath(fullPath)
            val start = System.currentTimeMillis()
            var ftp: FTPClient? = null
            try {
                ftp = openConnectedFtp(profile)
                val ok = ftp.makeDirectory(clean)
                val ms = System.currentTimeMillis() - start
                val reply = maskSecrets(ftp.replyString?.trim().orEmpty(), profile)
                Ps4OpResult(
                    data = ok,
                    error = if (ok) null else "تعذر إنشاء المجلد: $reply",
                    log = Ps4LogEntry("FTP MKDIR", clean, ok, ms, reply.ifBlank { if (ok) "تم" else "فشل" })
                )
            } catch (e: Exception) {
                val ms = System.currentTimeMillis() - start
                val msg = maskSecrets("فشل إنشاء المجلد: ${e.message ?: "خطأ"}", profile)
                Ps4OpResult(null, msg, Ps4LogEntry("FTP MKDIR", clean, false, ms, msg))
            } finally {
                closeQuietly(ftp)
            }
        }

    suspend fun ftpRename(profile: Ps4DeviceProfile, fromPath: String, toPath: String): Ps4OpResult<Boolean> =
        withContext(Dispatchers.IO) {
            val from = normalizeFtpPath(fromPath)
            val to = normalizeFtpPath(toPath)
            val start = System.currentTimeMillis()
            var ftp: FTPClient? = null
            try {
                ftp = openConnectedFtp(profile)
                val ok = ftp.rename(from, to)
                val ms = System.currentTimeMillis() - start
                val reply = maskSecrets(ftp.replyString?.trim().orEmpty(), profile)
                Ps4OpResult(
                    data = ok,
                    error = if (ok) null else "فشلت إعادة التسمية: $reply",
                    log = Ps4LogEntry("FTP REN", "$from -> $to", ok, ms, reply.ifBlank { if (ok) "تم" else "فشل" })
                )
            } catch (e: Exception) {
                val ms = System.currentTimeMillis() - start
                val msg = maskSecrets("فشلت إعادة التسمية: ${e.message ?: "خطأ"}", profile)
                Ps4OpResult(null, msg, Ps4LogEntry("FTP REN", from, false, ms, msg))
            } finally {
                closeQuietly(ftp)
            }
        }

    suspend fun ftpDelete(profile: Ps4DeviceProfile, fullPath: String, isDirectory: Boolean): Ps4OpResult<Boolean> =
        withContext(Dispatchers.IO) {
            val clean = normalizeFtpPath(fullPath)
            if (clean == "/") {
                return@withContext Ps4OpResult(
                    null,
                    "لا يمكن حذف المجلد الجذر /",
                    Ps4LogEntry("FTP DEL", clean, false, 0L, "محظور أمنياً")
                )
            }
            val start = System.currentTimeMillis()
            var ftp: FTPClient? = null
            try {
                ftp = openConnectedFtp(profile)
                val ok = if (isDirectory) ftp.removeDirectory(clean) else ftp.deleteFile(clean)
                val ms = System.currentTimeMillis() - start
                val reply = maskSecrets(ftp.replyString?.trim().orEmpty(), profile)
                Ps4OpResult(
                    data = ok,
                    error = if (ok) null else "تعذر الحذف: $reply",
                    log = Ps4LogEntry("FTP DEL", clean, ok, ms, reply.ifBlank { if (ok) "تم الحذف" else "فشل" })
                )
            } catch (e: Exception) {
                val ms = System.currentTimeMillis() - start
                val msg = maskSecrets("تعذر الحذف: ${e.message ?: "خطأ"}", profile)
                Ps4OpResult(null, msg, Ps4LogEntry("FTP DEL", clean, false, ms, msg))
            } finally {
                closeQuietly(ftp)
            }
        }

    suspend fun ftpUploadFromUri(
        profile: Ps4DeviceProfile,
        remoteDir: String,
        remoteFileName: String,
        resolver: ContentResolver,
        uri: Uri,
        onBytesTransferred: (Long) -> Unit
    ): Ps4OpResult<Long> = withContext(Dispatchers.IO) {
        uploadStream(
            profile = profile,
            remoteDir = remoteDir,
            remoteFileName = remoteFileName,
            streamProvider = { resolver.openInputStream(uri) },
            onBytesTransferred = onBytesTransferred
        )
    }

    suspend fun ftpUploadLocalFile(
        profile: Ps4DeviceProfile,
        remoteDir: String,
        localFile: File,
        onBytesTransferred: (Long) -> Unit
    ): Ps4OpResult<Long> = withContext(Dispatchers.IO) {
        uploadStream(
            profile = profile,
            remoteDir = remoteDir,
            remoteFileName = localFile.name,
            streamProvider = { FileInputStream(localFile) },
            onBytesTransferred = onBytesTransferred
        )
    }

    private fun uploadStream(
        profile: Ps4DeviceProfile,
        remoteDir: String,
        remoteFileName: String,
        streamProvider: () -> InputStream?,
        onBytesTransferred: (Long) -> Unit
    ): Ps4OpResult<Long> {
        val safeName = remoteFileName.trim().replace(Regex("[/\\\\]"), "_").replace("..", "_")
        val dir = normalizeFtpPath(remoteDir)
        val remoteFull = if (dir == "/") "/$safeName" else "$dir/$safeName"
        val start = System.currentTimeMillis()
        var ftp: FTPClient? = null
        return try {
            val input = streamProvider()
                ?: return Ps4OpResult(
                    null,
                    "تعذّر فتح الملف المحلي للرفع",
                    Ps4LogEntry("FTP PUT", remoteFull, false, 0L, "ملف غير قابل للقراءة")
                )
            ftp = openConnectedFtp(profile)
            var total = 0L
            input.use { src ->
                BufferedInputStream(src).use { bis ->
                    val out: OutputStream? = ftp.storeFileStream(remoteFull)
                    if (out == null) {
                        throw IOException("رفض خادم FTP إنشاء الملف: ${ftp.replyString?.trim()}")
                    }
                    out.use { dst ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val r = bis.read(buf)
                            if (r <= 0) break
                            dst.write(buf, 0, r)
                            total += r
                            if (total % (128 * 1024) == 0L) onBytesTransferred(total)
                        }
                        dst.flush()
                    }
                }
            }
            onBytesTransferred(total)
            val completed = ftp.completePendingCommand()
            val ms = System.currentTimeMillis() - start
            if (!completed) {
                val reply = maskSecrets(ftp.replyString?.trim().orEmpty(), profile)
                return Ps4OpResult(
                    null,
                    "لم يكتمل الرفع: $reply",
                    Ps4LogEntry("FTP PUT", remoteFull, false, ms, reply)
                )
            }
            val msg = "تم رفع ${FileManagerEngine.formatSize(total)} خلال ${ms}ms"
            Ps4OpResult(total, null, Ps4LogEntry("FTP PUT", remoteFull, true, ms, msg))
        } catch (e: Exception) {
            val ms = System.currentTimeMillis() - start
            val msg = maskSecrets("فشل الرفع: ${e.message ?: "خطأ"}", profile)
            Ps4OpResult(null, msg, Ps4LogEntry("FTP PUT", remoteFull, false, ms, msg))
        } finally {
            closeQuietly(ftp)
        }
    }

    suspend fun ftpDownloadToWorkspace(
        context: Context,
        profile: Ps4DeviceProfile,
        remotePath: String,
        fileName: String,
        onBytesTransferred: (Long) -> Unit
    ): Ps4OpResult<String> = withContext(Dispatchers.IO) {
        val safeName = fileName.trim().replace(Regex("[/\\\\]"), "_").replace("..", "_").ifBlank { "ps4_download" }
        val remote = normalizeFtpPath(remotePath)
        val outFile = File(FileManagerEngine.workspaceRoot(context), safeName)
        val start = System.currentTimeMillis()
        var ftp: FTPClient? = null
        try {
            ftp = openConnectedFtp(profile)
            var total = 0L
            val inStream = ftp.retrieveFileStream(remote)
                ?: throw IOException("تعذّر تنزيل الملف: ${ftp.replyString?.trim()}")
            inStream.use { src ->
                BufferedOutputStream(FileOutputStream(outFile)).use { dst ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val r = src.read(buf)
                        if (r <= 0) break
                        dst.write(buf, 0, r)
                        total += r
                        if (total % (128 * 1024) == 0L) onBytesTransferred(total)
                    }
                    dst.flush()
                }
            }
            onBytesTransferred(total)
            if (!ftp.completePendingCommand()) {
                throw IOException("لم يكتمل التنزيل: ${ftp.replyString?.trim()}")
            }
            val ms = System.currentTimeMillis() - start
            val msg = "تم تنزيل «$safeName» (${FileManagerEngine.formatSize(total)}) إلى مدير الملفات"
            Ps4OpResult(outFile.name, null, Ps4LogEntry("FTP GET", remote, true, ms, msg))
        } catch (e: Exception) {
            runCatching { outFile.delete() }
            val ms = System.currentTimeMillis() - start
            val msg = maskSecrets("فشل التنزيل: ${e.message ?: "خطأ"}", profile)
            Ps4OpResult(null, msg, Ps4LogEntry("FTP GET", remote, false, ms, msg))
        } finally {
            closeQuietly(ftp)
        }
    }

    companion object {
        fun normalizeFtpPath(raw: String): String {
            val cleaned = raw.trim().replace('\\', '/').ifEmpty { "/" }
            val withLead = if (cleaned.startsWith("/")) cleaned else "/$cleaned"
            val collapsed = withLead.replace(Regex("/+"), "/")
            return if (collapsed.length > 1) collapsed.trimEnd('/') else "/"
        }
    }
}
