package com.example.ps4

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import com.example.files.FileManagerEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPReply
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.net.SocketException
import java.net.URI
import java.security.MessageDigest
import java.time.Duration
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * NoorOS v0.1.1 Smart PS4 Transfer Engine:
 * - Multi-URL extraction/deduplication from single-line or multi-line input
 * - Auto-probes 12800 (RPI), 2121 (FTP), and 9090 (BinLoader ONLY) & selects fastest route honestly
 * - Strict Port 9090 isolation: blocks sending PKG JSON to BinLoader to prevent Invalid payload format
 * - Route 1: Direct RPI 12800/api/install with HEAD check + automatic retry (zero phone storage)
 * - Route 2a: Hybrid Staged FTP (fixed 4-part HTTP Range download > 8MB with .parts.json resume + 128KB TCP_NODELAY FTP -> automatic 64KB fallback + auto-cleanup)
 * - Route 2b: Ghost Stream FTP (HTTP -> FTP direct pipe with zero disk usage on phone)
 */
class Ps4SmartTransferEngine(
    private val context: Context,
    private val bridgeClient: Ps4BridgeClient = Ps4BridgeClient(),
    val config: TransferConfig = TransferConfig()
) {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // ── Multi-URL Extractor & HEAD Analyzer ──

    fun extractUrlsFromText(raw: String): UrlBatchAnalysis {
        val urlRegex = Regex("""https?://[^\s,;"'<>()]+""", RegexOption.IGNORE_CASE)
        val found = urlRegex.findAll(raw).map { it.value.trim().trimEnd('.', ',', ';') }.toList()
        val seen = linkedSetOf<String>()
        val invalid = mutableListOf<String>()
        var dupes = 0
        for (candidate in found) {
            val warn = bridgeClient.checkUrlForPs4Warning(candidate)
            if (warn != null && !warn.startsWith("تحذير:")) {
                invalid += "$candidate ($warn)"
                continue
            }
            if (!seen.add(candidate)) dupes++
        }
        return UrlBatchAnalysis(
            validUrls = seen.toList(),
            invalidEntries = invalid,
            duplicatesRemoved = dupes
        )
    }

    fun inferFileName(url: String, contentDisposition: String? = null): String {
        val fromHeader = contentDisposition
            ?.let { Regex("""filename\*?=(?:UTF-8'')?"?([^";]+)"?""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1) }
            ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
        val raw = fromHeader ?: url.substringBefore('?').substringBefore('#').substringAfterLast('/')
        val clean = Ps4TransferStore.safeFileName(raw, fallback = "ps4_package_${System.currentTimeMillis()}.pkg")
        return if (!clean.contains('.') && url.contains(".pkg", ignoreCase = true)) "$clean.pkg" else clean
    }

    suspend fun inspectPkgUrl(rawUrl: String): Triple<Ps4PkgHeadInfo, Boolean, String> = withContext(Dispatchers.IO) {
        val head = bridgeClient.checkPkgUrlHead(rawUrl)
        var acceptsRanges = false
        var suggestedName = inferFileName(rawUrl)
        if (head.reachable) {
            runCatching {
                val req = Request.Builder().url(rawUrl.trim()).head().build()
                httpClient.newCall(req).execute().use { r ->
                    acceptsRanges = r.header("Accept-Ranges")?.contains("bytes", ignoreCase = true) == true
                    val cd = r.header("Content-Disposition")
                    if (!cd.isNullOrBlank()) suggestedName = inferFileName(rawUrl, cd)
                }
            }
        }
        Triple(head, acceptsRanges, suggestedName)
    }

    // ── Smart Route Selection (with strict port 9090 guard) ──

    suspend fun decideBestRoute(
        profile: Ps4DeviceProfile,
        expectedSizeBytes: Long,
        settings: TransferSettings,
        forPayloadOnly: Boolean = false
    ): SmartRouteDecision {
        val probeRes = bridgeClient.probeDevice(profile)
        val probe = probeRes.data ?: Ps4ProbeResult(
            hostIp = profile.hostIp,
            ftp = Ps4PortProbe(profile.ftpPort, false, 0, probeRes.error),
            pkgApi = Ps4PortProbe(profile.pkgApiPort, false, 0, probeRes.error),
            binLoader = Ps4PortProbe(profile.binLoaderPort, false, 0, probeRes.error)
        )

        if (forPayloadOnly) {
            return if (probe.binLoader.online) {
                SmartRouteDecision(
                    route = TransferRoute.BINLOADER_9090,
                    reason = "منفذ BinLoader (${profile.binLoaderPort}) متاح لإرسال ملفات .bin/.elf فقط (${probe.binLoader.latencyMs}ms).",
                    probe = probe
                )
            } else {
                SmartRouteDecision(
                    route = TransferRoute.UNAVAILABLE,
                    reason = "منفذ BinLoader (${profile.binLoaderPort}) مغلق حالياً. فعّل BinLoader من إعدادات GoldHEN.",
                    probe = probe
                )
            }
        }

        // Strict guard: never route PKG JSON to BinLoader port 9090
        val pkgIsOnBinLoader = profile.pkgApiPort == profile.binLoaderPort || profile.pkgApiPort == 9090
        val rpiUsable = probe.pkgApi.online && !pkgIsOnBinLoader

        if (rpiUsable) {
            return SmartRouteDecision(
                route = TransferRoute.RPI_DIRECT_12800,
                reason = "Remote Package Installer (${profile.pkgApiPort}) متاح (${probe.pkgApi.latencyMs}ms) — أسرع مسار دون استهلاك مساحة الهاتف.",
                probe = probe
            )
        }

        val rpiClosedHint = when {
            pkgIsOnBinLoader -> "تنبيه أمان: المنفذ 9090 مخصص لـ BinLoader (.bin) فقط ولا يقبل أوامر PKG JSON لتفادي Warning: Invalid payload format. اضبط منفذ PKG على 12800 أو استخدم FTP."
            else -> "المنفذ ${profile.pkgApiPort} (Remote Package Installer) مغلق على PS4. تم التحويل تلقائياً إلى مسار FTP (${profile.ftpPort}) بدون الحاجة لأي تطبيق خارجي. لتفعيل التثبيت المباشر لاحقاً، شغّل تطبيق RPI على PS4."
        }

        if (probe.ftp.online) {
            val phoneFree = runCatching { StatFs(context.cacheDir.path).availableBytes }.getOrDefault(0L)
            val enoughSpace = expectedSizeBytes > 0L && phoneFree > (expectedSizeBytes * 115L / 100L)
            return if (settings.preferGhostStream || !enoughSpace) {
                SmartRouteDecision(
                    route = TransferRoute.FTP_STREAM_2121,
                    reason = "التحويل إلى البث المباشر HTTP → FTP (${profile.ftpPort}) لتفادي امتلاء مساحة الهاتف (${FileManagerEngine.formatSize(phoneFree)} حرة).",
                    probe = probe,
                    rpiClosedHint = rpiClosedHint
                )
            } else {
                SmartRouteDecision(
                    route = TransferRoute.FTP_STAGED_2121,
                    reason = "التحويل إلى مسار FTP الهجين: تنزيل سريع مجزأ داخل ذاكرة مؤقتة + رفع محسّن إلى /data/pkg ثم حذف تلقائي.",
                    probe = probe,
                    rpiClosedHint = rpiClosedHint
                )
            }
        }

        return SmartRouteDecision(
            route = TransferRoute.UNAVAILABLE,
            reason = "المنافذ ${profile.pkgApiPort} و${profile.ftpPort} غير متاحة على ${profile.hostIp}. تأكد من تشغيل GoldHEN FTP (2121) وتطابق IP الشبكة.",
            probe = probe,
            rpiClosedHint = rpiClosedHint
        )
    }

    // ── Execute Single Transfer Job ──

    suspend fun executeJob(
        job: TransferJob,
        profile: Ps4DeviceProfile,
        settings: TransferSettings,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean,
        onUpdate: (TransferJob) -> Unit,
        onLog: (Ps4LogEntry) -> Unit
    ): TransferJob = withContext(Dispatchers.IO) {
        val wakeLock = if (settings.keepWakeLock) acquireWakeLock() else null
        try {
            val probingJob = job.copy(status = TransferJobStatus.PROBING, errorMessage = null, updatedAtMs = System.currentTimeMillis())
            onUpdate(probingJob)

            // Determine best route if AUTO or local upload
            val isLocalOnly = job.localFilePath.isNotBlank() && job.sourceUrl.isBlank()
            val headTriple = if (job.sourceUrl.isNotBlank()) inspectPkgUrl(job.sourceUrl) else null
            val totalKnown = when {
                isLocalOnly -> File(job.localFilePath).length().coerceAtLeast(0L)
                headTriple?.first?.contentLengthBytes != null -> headTriple.first.contentLengthBytes!!
                else -> job.totalBytes
            }
            val acceptsRanges = headTriple?.second ?: job.supportsRanges
            val resolvedName = if (job.fileName.isNotBlank()) job.fileName else (headTriple?.third ?: "package.pkg")

            if (headTriple != null && !headTriple.first.reachable) {
                val err = headTriple.first.warning ?: "الرابط غير متاح أو ميت (HTTP ${headTriple.first.httpCode ?: "ERR"})"
                onLog(Ps4LogEntry("HEAD", job.sourceUrl, false, 0L, err))
                return@withContext probingJob.copy(
                    status = TransferJobStatus.FAILED,
                    errorMessage = err,
                    updatedAtMs = System.currentTimeMillis()
                ).also(onUpdate)
            }

            val decision = if (isLocalOnly) {
                val ftpProbe = bridgeClient.probePort(profile.hostIp, profile.ftpPort)
                SmartRouteDecision(
                    route = if (ftpProbe.online) TransferRoute.FTP_STAGED_2121 else TransferRoute.UNAVAILABLE,
                    reason = if (ftpProbe.online) "رفع ملف محلي عبر FTP (${profile.ftpPort}) إلى ${job.targetDir}" else "منفذ FTP (${profile.ftpPort}) مغلق",
                    probe = Ps4ProbeResult(profile.hostIp, ftpProbe, Ps4PortProbe(profile.pkgApiPort, false, 0), Ps4PortProbe(profile.binLoaderPort, false, 0))
                )
            } else {
                decideBestRoute(profile, totalKnown, settings)
            }

            if (decision.route == TransferRoute.UNAVAILABLE) {
                onLog(Ps4LogEntry("ROUTE", profile.hostIp, false, 0L, decision.reason))
                return@withContext probingJob.copy(
                    chosenRoute = TransferRoute.UNAVAILABLE,
                    routeReason = decision.reason,
                    status = TransferJobStatus.FAILED,
                    errorMessage = decision.reason,
                    updatedAtMs = System.currentTimeMillis()
                ).also(onUpdate)
            }

            // Force strict port 9090 block if someone somehow selected RPI on 9090
            val activeRoute = if (decision.route == TransferRoute.RPI_DIRECT_12800 &&
                (profile.pkgApiPort == 9090 || profile.pkgApiPort == profile.binLoaderPort)
            ) {
                TransferRoute.FTP_STREAM_2121
            } else decision.route

            var working = probingJob.copy(
                fileName = resolvedName,
                totalBytes = totalKnown,
                supportsRanges = acceptsRanges,
                chosenRoute = activeRoute,
                routeReason = decision.reason,
                updatedAtMs = System.currentTimeMillis()
            )
            onUpdate(working)

            // Route 1: Direct RPI (12800/api/install) with retry
            if (activeRoute == TransferRoute.RPI_DIRECT_12800) {
                var lastErr: String? = null
                repeat(3) { attempt ->
                    if (cancelFlag.get()) return@withContext markCancelled(working, onUpdate)
                    val res = bridgeClient.sendRemotePkgInstall(profile, listOf(job.sourceUrl))
                    onLog(res.log)
                    if (res.error == null) {
                        return@withContext working.copy(
                            status = TransferJobStatus.COMPLETED,
                            bytesDone = totalKnown.coerceAtLeast(1L),
                            totalBytes = totalKnown.coerceAtLeast(1L),
                            speedBytesPerSec = 0L,
                            etaSeconds = 0L,
                            errorMessage = null,
                            updatedAtMs = System.currentTimeMillis()
                        ).also(onUpdate)
                    }
                    lastErr = res.error
                    if (attempt < 2) delay(900L * (attempt + 1))
                }
                // Honest fallback notice if RPI failed despite port open
                return@withContext working.copy(
                    status = TransferJobStatus.FAILED,
                    errorMessage = lastErr ?: "تعذّر التثبيت عبر RPI (${profile.pkgApiPort})",
                    updatedAtMs = System.currentTimeMillis()
                ).also(onUpdate)
            }

            // Route 2b: Ghost Stream HTTP -> FTP (zero phone disk usage)
            if (activeRoute == TransferRoute.FTP_STREAM_2121) {
                return@withContext runGhostStreamHttpToFtp(
                    working = working,
                    profile = profile,
                    settings = settings,
                    pauseFlag = pauseFlag,
                    cancelFlag = cancelFlag,
                    onUpdate = onUpdate,
                    onLog = onLog
                )
            }

            // Route 2a: Hybrid Staged FTP (parallel HTTP Range download -> optional SHA-256 -> tuned FTP upload -> auto-cleanup)
            val stagingFile = if (isLocalOnly) {
                File(job.localFilePath)
            } else {
                File(Ps4TransferStore.stagingDir(context), "${job.id}_${resolvedName}.part")
            }

            if (!isLocalOnly) {
                val dlOutcome = downloadHttpToStaging(
                    working = working,
                    destFile = stagingFile,
                    acceptsRanges = acceptsRanges,
                    settings = settings,
                    pauseFlag = pauseFlag,
                    cancelFlag = cancelFlag,
                    onUpdate = { working = it; onUpdate(it) },
                    onLog = onLog
                )
                if (dlOutcome != null) return@withContext dlOutcome
            }

            // Optional SHA-256 integrity hash
            if (settings.computeSha256 && stagingFile.exists()) {
                working = working.copy(status = TransferJobStatus.VERIFYING, updatedAtMs = System.currentTimeMillis())
                onUpdate(working)
                val hash = computeSha256(stagingFile)
                working = working.copy(sha256 = hash, updatedAtMs = System.currentTimeMillis())
                onUpdate(working)
                onLog(Ps4LogEntry("SHA256", resolvedName, true, 0L, hash.take(24) + "..."))
            }

            if (pauseFlag.get()) return@withContext markPaused(working, onUpdate)
            if (cancelFlag.get()) {
                if (!isLocalOnly) runCatching { stagingFile.delete() }
                return@withContext markCancelled(working, onUpdate)
            }

            // Probe FTP capabilities honestly before upload
            val caps = probeFtpCapabilities(profile)
            onLog(
                Ps4LogEntry(
                    "FTP FEAT",
                    "${profile.hostIp}:${profile.ftpPort}",
                    true,
                    0L,
                    "REST=${caps.supportsRest} APPE=${caps.supportsAppe} SIZE=${caps.supportsSize}"
                )
            )

            val uploadOutcome = uploadStagingFileToFtp(
                working = working,
                localFile = stagingFile,
                isTempStaging = !isLocalOnly,
                profile = profile,
                caps = caps,
                settings = settings,
                pauseFlag = pauseFlag,
                cancelFlag = cancelFlag,
                onUpdate = { working = it; onUpdate(it) },
                onLog = onLog
            )
            uploadOutcome
        } catch (_: CancellationException) {
            markPaused(job, onUpdate)
        } catch (e: Exception) {
            val msg = bridgeClient.maskSecrets(e.message ?: "خطأ غير متوقع أثناء النقل", profile)
            onLog(Ps4LogEntry("ENGINE", job.fileName, false, 0L, msg))
            job.copy(
                status = TransferJobStatus.FAILED,
                errorMessage = msg,
                speedBytesPerSec = 0L,
                etaSeconds = null,
                updatedAtMs = System.currentTimeMillis()
            ).also(onUpdate)
        } finally {
            runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
        }
    }

    private fun acquireWakeLock(): PowerManager.WakeLock? = runCatching {
        val pm = context.getSystemService(PowerManager::class.java) ?: return null
        pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NoorOS:Ps4Transfer").apply {
            setReferenceCounted(false)
            acquire(60 * 60 * 1000L) // safety cap 60 min
        }
    }.getOrNull()

    private fun markPaused(job: TransferJob, onUpdate: (TransferJob) -> Unit): TransferJob =
        job.copy(
            status = TransferJobStatus.PAUSED,
            speedBytesPerSec = 0L,
            etaSeconds = null,
            updatedAtMs = System.currentTimeMillis()
        ).also(onUpdate)

    private fun markCancelled(job: TransferJob, onUpdate: (TransferJob) -> Unit): TransferJob =
        job.copy(
            status = TransferJobStatus.CANCELLED,
            speedBytesPerSec = 0L,
            etaSeconds = null,
            updatedAtMs = System.currentTimeMillis()
        ).also(onUpdate)

    // ── Tuned FTP Helper (Adaptive 128KB -> 64KB buffer + TCP_NODELAY) ──

    private fun openTunedFtp(profile: Ps4DeviceProfile, bufferBytes: Int = config.initialFtpBufferBytes): FTPClient {
        val ftp = FTPClient()
        ftp.controlEncoding = "UTF-8"
        ftp.connectTimeout = 6000
        ftp.defaultTimeout = 15000
        ftp.bufferSize = bufferBytes.coerceIn(32 * 1024, 256 * 1024)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ftp.setDataTimeout(Duration.ofSeconds(30))
        } else {
            @Suppress("DEPRECATION")
            ftp.setDataTimeout(30000)
        }
        ftp.connect(profile.hostIp.trim(), profile.ftpPort)
        runCatching { ftp.tcpNoDelay = true }
        if (!FTPReply.isPositiveCompletion(ftp.replyCode)) {
            ftp.disconnect()
            throw IOException("خادم FTP رفض الاتصال (code ${ftp.replyCode})")
        }
        val user = profile.ftpUsername.ifBlank { "anonymous" }
        if (!ftp.login(user, profile.ftpPassword)) {
            ftp.logout()
            ftp.disconnect()
            throw IOException("فشل تسجيل دخول FTP: ${ftp.replyString?.trim()}")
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

    suspend fun probeFtpCapabilities(profile: Ps4DeviceProfile): FtpCapabilities = withContext(Dispatchers.IO) {
        var ftp: FTPClient? = null
        try {
            ftp = openTunedFtp(profile)
            val featCode = runCatching { ftp.feat() }.getOrDefault(-1)
            val raw = if (FTPReply.isPositiveCompletion(featCode)) ftp.replyString.orEmpty() else ""
            val upper = raw.uppercase()
            FtpCapabilities(
                supportsRest = upper.contains("REST STREAM") || upper.contains("REST"),
                supportsAppe = upper.contains("APPE"),
                supportsSize = upper.contains("SIZE"),
                rawFeatures = raw.trim().take(240)
            )
        } catch (_: Exception) {
            FtpCapabilities()
        } finally {
            closeQuietly(ftp)
        }
    }

    // ── Ghost Stream HTTP -> FTP (Zero disk space used on phone) ──

    private suspend fun runGhostStreamHttpToFtp(
        working: TransferJob,
        profile: Ps4DeviceProfile,
        settings: TransferSettings,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean,
        onUpdate: (TransferJob) -> Unit,
        onLog: (Ps4LogEntry) -> Unit
    ): TransferJob {
        val dir = Ps4BridgeClient.normalizeFtpPath(working.targetDir)
        val remoteFull = if (dir == "/") "/${working.fileName}" else "$dir/${working.fileName}"
        val start = System.currentTimeMillis()
        var ftp: FTPClient? = null
        return try {
            val req = Request.Builder().url(working.sourceUrl).get().build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw IOException("فشل فتح الرابط HTTP ${res.code}")
                val body = res.body ?: throw IOException("استجابة HTTP فارغة")
                val total = body.contentLength().takeIf { it > 0 } ?: working.totalBytes
                ftp = openTunedFtp(profile)
                runCatching { ftp!!.makeDirectory(dir) }
                val out: OutputStream = ftp!!.storeFileStream(remoteFull)
                    ?: throw IOException("رفض FTP إنشاء الملف: ${ftp!!.replyString?.trim()}")

                val meter = SpeedMeter(total)
                var done = 0L
                val samples = ArrayDeque<Long>()
                var current = working.copy(status = TransferJobStatus.UPLOADING, totalBytes = total)
                onUpdate(current)

                body.byteStream().use { src ->
                    out.use { dst ->
                        val buf = ByteArray(128 * 1024)
                        while (true) {
                            if (cancelFlag.get()) {
                                closeQuietly(ftp)
                                return markCancelled(current, onUpdate)
                            }
                            if (pauseFlag.get()) {
                                closeQuietly(ftp)
                                return markPaused(current.copy(bytesDone = done), onUpdate)
                            }
                            val r = src.read(buf)
                            if (r <= 0) break
                            dst.write(buf, 0, r)
                            done += r
                            throttleIfNeeded(settings.bandwidthLimitKbPerSec, r, start, done)
                            meter.tick(done)?.let { (speed, eta) ->
                                samples.addLast(speed)
                                if (samples.size > 24) samples.removeFirst()
                                current = current.copy(
                                    bytesDone = done,
                                    speedBytesPerSec = speed,
                                    etaSeconds = eta,
                                    speedSamples = samples.toList(),
                                    updatedAtMs = System.currentTimeMillis()
                                )
                                onUpdate(current)
                            }
                        }
                        dst.flush()
                    }
                }
                if (!ftp!!.completePendingCommand()) {
                    throw IOException("لم يكتمل البث إلى FTP: ${ftp!!.replyString?.trim()}")
                }
                val ms = System.currentTimeMillis() - start
                onLog(Ps4LogEntry("GHOST FTP", remoteFull, true, ms, "تم البث المباشر (${FileManagerEngine.formatSize(done)})"))
                current.copy(
                    status = TransferJobStatus.COMPLETED,
                    bytesDone = done,
                    totalBytes = total.coerceAtLeast(done),
                    speedBytesPerSec = 0L,
                    etaSeconds = 0L,
                    updatedAtMs = System.currentTimeMillis()
                ).also(onUpdate)
            }
        } catch (e: Exception) {
            val ms = System.currentTimeMillis() - start
            val msg = bridgeClient.maskSecrets("فشل البث المباشر: ${e.message}", profile)
            onLog(Ps4LogEntry("GHOST FTP", remoteFull, false, ms, msg))
            working.copy(
                status = TransferJobStatus.FAILED,
                errorMessage = msg,
                speedBytesPerSec = 0L,
                etaSeconds = null,
                updatedAtMs = System.currentTimeMillis()
            ).also(onUpdate)
        } finally {
            closeQuietly(ftp)
        }
    }

    // ── Parallel HTTP Range Download to App-Private Staging ──

    private suspend fun downloadHttpToStaging(
        working: TransferJob,
        destFile: File,
        acceptsRanges: Boolean,
        settings: TransferSettings,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean,
        onUpdate: (TransferJob) -> Unit,
        onLog: (Ps4LogEntry) -> Unit
    ): TransferJob? {
        val total = working.totalBytes
        var current = working.copy(status = TransferJobStatus.DOWNLOADING, updatedAtMs = System.currentTimeMillis())
        onUpdate(current)

        val partsMetaFile = File(destFile.parentFile, "${destFile.name}.parts.json")
        val useParallel = acceptsRanges && total > config.minSegmentedSizeBytes && (!destFile.exists() || partsMetaFile.exists())
        val meter = SpeedMeter(total)
        val samples = ArrayDeque<Long>(working.speedSamples)
        val dlStart = System.currentTimeMillis()

        if (useParallel) {
            val segCount = config.parallelSegments.coerceIn(2, 4)
            current = current.copy(segmentCount = segCount, supportsRanges = true, updatedAtMs = System.currentTimeMillis())
            onUpdate(current)
            val chunkSize = total / segCount
            val completedParts = loadDoneParts(partsMetaFile, total, segCount).toMutableSet()
            val preDoneBytes = completedParts.sumOf { idx ->
                val s = idx * chunkSize
                val e = if (idx == segCount - 1) total - 1 else (s + chunkSize - 1)
                (e - s + 1)
            }
            val doneAtomic = AtomicLong(preDoneBytes)
            val failedFlag = AtomicBoolean(false)
            try {
                RandomAccessFile(destFile, "rw").use { if (it.length() != total) it.setLength(total) }
                if (completedParts.isNotEmpty()) {
                    onLog(Ps4LogEntry("RESUME", working.fileName, true, 0L, "استئناف الأجزاء المتبقية (${completedParts.size}/$segCount مكتملة مسبقاً)"))
                }
                coroutineScope {
                    (0 until segCount).filter { it !in completedParts }.map { idx ->
                        async(Dispatchers.IO) {
                            val startByte = idx * chunkSize
                            val endByte = if (idx == segCount - 1) total - 1 else (startByte + chunkSize - 1)
                            val req = Request.Builder()
                                .url(working.sourceUrl)
                                .header("Range", "bytes=$startByte-$endByte")
                                .build()
                            httpClient.newCall(req).execute().use { res ->
                                if (res.code != 206 && !res.isSuccessful) {
                                    failedFlag.set(true)
                                    throw IOException("Range HTTP ${res.code}")
                                }
                                val body = res.body ?: throw IOException("Empty Range body")
                                var partCompleted = true
                                RandomAccessFile(destFile, "rw").use { raf ->
                                    raf.seek(startByte)
                                    body.byteStream().use { src ->
                                        val buf = ByteArray(64 * 1024)
                                        while (true) {
                                            if (cancelFlag.get() || pauseFlag.get() || failedFlag.get()) {
                                                partCompleted = false
                                                break
                                            }
                                            val r = src.read(buf)
                                            if (r <= 0) break
                                            raf.write(buf, 0, r)
                                            val agg = doneAtomic.addAndGet(r.toLong())
                                            throttleIfNeeded(settings.bandwidthLimitKbPerSec, r, dlStart, (agg - preDoneBytes).coerceAtLeast(0L))
                                            meter.tick(agg)?.let { (speed, eta) ->
                                                synchronized(samples) {
                                                    samples.addLast(speed)
                                                    if (samples.size > 24) samples.removeFirst()
                                                    current = current.copy(
                                                        bytesDone = agg,
                                                        speedBytesPerSec = speed,
                                                        etaSeconds = eta,
                                                        speedSamples = samples.toList(),
                                                        updatedAtMs = System.currentTimeMillis()
                                                    )
                                                }
                                                onUpdate(current)
                                            }
                                        }
                                    }
                                }
                                if (partCompleted) {
                                    synchronized(completedParts) {
                                        completedParts += idx
                                        saveDoneParts(partsMetaFile, total, segCount, completedParts)
                                    }
                                }
                            }
                        }
                    }.awaitAll()
                }
                if (cancelFlag.get()) {
                    runCatching { destFile.delete() }
                    runCatching { partsMetaFile.delete() }
                    return markCancelled(current, onUpdate)
                }
                if (pauseFlag.get()) {
                    return markPaused(current, onUpdate)
                }
                runCatching { partsMetaFile.delete() }
                onLog(Ps4LogEntry("HTTP x$segCount", working.fileName, true, System.currentTimeMillis() - dlStart, "اكتمل التنزيل المجزأ (${FileManagerEngine.formatSize(total)})"))
                return null
            } catch (e: Exception) {
                // Safe automatic fallback to single-stream download
                runCatching { partsMetaFile.delete() }
                runCatching { destFile.delete() }
                current = current.copy(segmentCount = 1)
                onLog(Ps4LogEntry("HTTP", working.fileName, false, 0L, "تعذر التنزيل المجزأ x$segCount، التحويل لبث واحد: ${e.message}"))
            }
        }

        // Single-stream with resume when staging .part already exists
        return try {
            val existing = if (destFile.exists()) destFile.length() else 0L
            val reqBuilder = Request.Builder().url(working.sourceUrl)
            if (existing > 0L && acceptsRanges && existing < total) {
                reqBuilder.header("Range", "bytes=$existing-")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { res ->
                if (!res.isSuccessful && res.code != 206) {
                    throw IOException("فشل التنزيل HTTP ${res.code}")
                }
                val resuming = res.code == 206 && existing > 0L
                val expectedTotal = if (resuming) total else (res.body?.contentLength()?.takeIf { it > 0 } ?: total)
                var done = if (resuming) existing else 0L
                RandomAccessFile(destFile, "rw").use { raf ->
                    if (!resuming) raf.setLength(0L)
                    raf.seek(done)
                    val src = res.body?.byteStream() ?: throw IOException("استجابة HTTP فارغة")
                    src.use { input ->
                        val buf = ByteArray(128 * 1024)
                        while (true) {
                            if (cancelFlag.get()) {
                                runCatching { destFile.delete() }
                                return markCancelled(current, onUpdate)
                            }
                            if (pauseFlag.get()) {
                                return markPaused(current.copy(bytesDone = done, totalBytes = expectedTotal), onUpdate)
                            }
                            val r = input.read(buf)
                            if (r <= 0) break
                            raf.write(buf, 0, r)
                            done += r
                            throttleIfNeeded(settings.bandwidthLimitKbPerSec, r, dlStart, done)
                            meter.tick(done)?.let { (speed, eta) ->
                                samples.addLast(speed)
                                if (samples.size > 24) samples.removeFirst()
                                current = current.copy(
                                    bytesDone = done,
                                    totalBytes = expectedTotal,
                                    speedBytesPerSec = speed,
                                    etaSeconds = eta,
                                    speedSamples = samples.toList(),
                                    updatedAtMs = System.currentTimeMillis()
                                )
                                onUpdate(current)
                            }
                        }
                    }
                }
                onUpdate(current.copy(bytesDone = done, totalBytes = expectedTotal.coerceAtLeast(done)))
                null
            }
        } catch (e: Exception) {
            val msg = "فشل تنزيل الرابط: ${e.message ?: "خطأ شبكة"}"
            onLog(Ps4LogEntry("HTTP", working.fileName, false, System.currentTimeMillis() - dlStart, msg))
            current.copy(
                status = TransferJobStatus.FAILED,
                errorMessage = msg,
                speedBytesPerSec = 0L,
                etaSeconds = null,
                updatedAtMs = System.currentTimeMillis()
            ).also(onUpdate)
        }
    }

    // ── Tuned FTP Upload with Safe Fallback to Clean Single Stream ──

    private suspend fun uploadStagingFileToFtp(
        working: TransferJob,
        localFile: File,
        isTempStaging: Boolean,
        profile: Ps4DeviceProfile,
        caps: FtpCapabilities,
        settings: TransferSettings,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean,
        onUpdate: (TransferJob) -> Unit,
        onLog: (Ps4LogEntry) -> Unit
    ): TransferJob {
        val dir = Ps4BridgeClient.normalizeFtpPath(working.targetDir)
        val remoteFull = if (dir == "/") "/${working.fileName}" else "$dir/${working.fileName}"
        val total = localFile.length().coerceAtLeast(0L)
        val attemptResume = settings.trySegmentedFtp && caps.supportsRest && caps.supportsAppe

        val initBufKb = (config.initialFtpBufferBytes / 1024).coerceAtLeast(32)
        val fallbackBufKb = (config.fallbackFtpBufferBytes / 1024).coerceAtLeast(32)
        val firstRes = doFtpUploadPass(
            working = working.copy(ftpBufferKb = initBufKb, ftpFallbackUsed = false),
            localFile = localFile,
            remoteDir = dir,
            remoteFull = remoteFull,
            total = total,
            profile = profile,
            settings = settings,
            allowAppendResume = attemptResume,
            bufferBytes = config.initialFtpBufferBytes,
            pauseFlag = pauseFlag,
            cancelFlag = cancelFlag,
            onUpdate = onUpdate
        )

        val finalJob = if (firstRes.status == TransferJobStatus.FAILED && !pauseFlag.get() && !cancelFlag.get()) {
            // Honest automatic fallback: clean single stream with adaptive 64KB buffer on rejection / 426
            onLog(Ps4LogEntry("FTP ${fallbackBufKb}KB", remoteFull, false, 0L, "تراجع تلقائي من ${initBufKb}KB إلى ${fallbackBufKb}KB (بث واحد مستقر)"))
            doFtpUploadPass(
                working = firstRes.copy(ftpBufferKb = fallbackBufKb, ftpFallbackUsed = true, errorMessage = null),
                localFile = localFile,
                remoteDir = dir,
                remoteFull = remoteFull,
                total = total,
                profile = profile,
                settings = settings,
                allowAppendResume = false,
                bufferBytes = config.fallbackFtpBufferBytes,
                pauseFlag = pauseFlag,
                cancelFlag = cancelFlag,
                onUpdate = onUpdate
            )
        } else firstRes

        if (finalJob.status == TransferJobStatus.COMPLETED) {
            var deleted = false
            if (isTempStaging && localFile.exists()) {
                deleted = runCatching { localFile.delete() }.getOrDefault(false)
                runCatching { File(localFile.parentFile, "${localFile.name}.parts.json").delete() }
            }
            onLog(
                Ps4LogEntry(
                    "FTP UP",
                    remoteFull,
                    true,
                    0L,
                    "اكتمل الرفع (${FileManagerEngine.formatSize(total)} • بفر ${finalJob.ftpBufferKb}KB)" +
                        if (deleted) " • حُذف الملف المؤقت تلقائياً" else ""
                )
            )
            return finalJob.copy(stagedFileDeleted = deleted, updatedAtMs = System.currentTimeMillis()).also(onUpdate)
        }
        if (finalJob.status == TransferJobStatus.FAILED) {
            onLog(Ps4LogEntry("FTP UP", remoteFull, false, 0L, finalJob.errorMessage ?: "فشل الرفع"))
        }
        return finalJob
    }

    private fun doFtpUploadPass(
        working: TransferJob,
        localFile: File,
        remoteDir: String,
        remoteFull: String,
        total: Long,
        profile: Ps4DeviceProfile,
        settings: TransferSettings,
        allowAppendResume: Boolean,
        bufferBytes: Int,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean,
        onUpdate: (TransferJob) -> Unit
    ): TransferJob {
        var ftp: FTPClient? = null
        val start = System.currentTimeMillis()
        val meter = SpeedMeter(total)
        val samples = ArrayDeque<Long>()
        val safeBuf = bufferBytes.coerceIn(32 * 1024, 256 * 1024)
        return try {
            ftp = openTunedFtp(profile, bufferBytes = safeBuf)
            runCatching { ftp.makeDirectory(remoteDir) }

            var offset = 0L
            if (allowAppendResume) {
                val remoteSize = runCatching { ftp.mlistFile(remoteFull)?.size ?: -1L }.getOrDefault(-1L)
                if (remoteSize in 1 until total) {
                    offset = remoteSize
                }
            }

            var current = working.copy(
                status = TransferJobStatus.UPLOADING,
                bytesDone = offset,
                totalBytes = total,
                ftpBufferKb = safeBuf / 1024,
                updatedAtMs = System.currentTimeMillis()
            )
            onUpdate(current)

            val out: OutputStream? = if (offset > 0L && allowAppendResume) {
                ftp.appendFileStream(remoteFull)
            } else {
                ftp.storeFileStream(remoteFull)
            }
            if (out == null) {
                throw IOException("رفض خادم FTP فتح الملف: ${ftp.replyString?.trim()}")
            }

            var done = offset
            BufferedInputStream(FileInputStream(localFile), safeBuf).use { src ->
                if (offset > 0L) {
                    var toSkip = offset
                    while (toSkip > 0L) {
                        val s = src.skip(toSkip)
                        if (s <= 0L) break
                        toSkip -= s
                    }
                }
                out.use { dst ->
                    val buf = ByteArray(safeBuf)
                    while (true) {
                        if (cancelFlag.get()) {
                            closeQuietly(ftp)
                            return markCancelled(current, onUpdate)
                        }
                        if (pauseFlag.get()) {
                            closeQuietly(ftp)
                            return markPaused(current.copy(bytesDone = done), onUpdate)
                        }
                        val r = src.read(buf)
                        if (r <= 0) break
                        dst.write(buf, 0, r)
                        done += r
                        throttleIfNeeded(settings.bandwidthLimitKbPerSec, r, start, done - offset)
                        meter.tick(done)?.let { (speed, eta) ->
                            samples.addLast(speed)
                            if (samples.size > 24) samples.removeFirst()
                            current = current.copy(
                                bytesDone = done,
                                speedBytesPerSec = speed,
                                etaSeconds = eta,
                                speedSamples = samples.toList(),
                                updatedAtMs = System.currentTimeMillis()
                            )
                            onUpdate(current)
                        }
                    }
                    dst.flush()
                }
            }
            if (!ftp.completePendingCommand()) {
                throw IOException("لم يكتمل الرفع على PS4: ${ftp.replyString?.trim()}")
            }
            current.copy(
                status = TransferJobStatus.COMPLETED,
                bytesDone = total,
                totalBytes = total,
                speedBytesPerSec = 0L,
                etaSeconds = 0L,
                errorMessage = null,
                updatedAtMs = System.currentTimeMillis()
            ).also(onUpdate)
        } catch (e: SocketException) {
            val msg = bridgeClient.maskSecrets("انقطع اتصال FTP (426/Socket): ${e.message}", profile)
            working.copy(status = TransferJobStatus.FAILED, errorMessage = msg, speedBytesPerSec = 0L, etaSeconds = null, updatedAtMs = System.currentTimeMillis()).also(onUpdate)
        } catch (e: Exception) {
            val msg = bridgeClient.maskSecrets("فشل الرفع عبر FTP: ${e.message}", profile)
            working.copy(status = TransferJobStatus.FAILED, errorMessage = msg, speedBytesPerSec = 0L, etaSeconds = null, updatedAtMs = System.currentTimeMillis()).also(onUpdate)
        } finally {
            closeQuietly(ftp)
        }
    }

    private fun computeSha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        BufferedInputStream(FileInputStream(file), 64 * 1024).use { src ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val r = src.read(buf)
                if (r <= 0) break
                md.update(buf, 0, r)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun throttleIfNeeded(limitKbPerSec: Int, @Suppress("UNUSED_PARAMETER") chunkBytes: Int, startMs: Long, movedBytes: Long) {
        if (limitKbPerSec <= 0) return
        val limitBps = limitKbPerSec.toLong() * 1024L
        val expectedElapsedMs = (movedBytes * 1000L) / limitBps
        val actualElapsedMs = System.currentTimeMillis() - startMs
        val sleepMs = expectedElapsedMs - actualElapsedMs
        if (sleepMs in 1..400L) {
            runCatching { Thread.sleep(sleepMs) }
        }
    }

    private fun loadDoneParts(metaFile: File, totalBytes: Long, segCount: Int): Set<Int> {
        if (!metaFile.exists()) return emptySet()
        return runCatching {
            val o = JSONObject(metaFile.readText())
            if (o.optLong("totalBytes") != totalBytes || o.optInt("segCount") != segCount) return emptySet()
            val arr = o.optJSONArray("done") ?: return emptySet()
            (0 until arr.length()).map { arr.optInt(it) }.toSet()
        }.getOrDefault(emptySet())
    }

    private fun saveDoneParts(metaFile: File, totalBytes: Long, segCount: Int, done: Set<Int>) {
        runCatching {
            val arr = JSONArray()
            done.sorted().forEach { arr.put(it) }
            val obj = JSONObject()
                .put("totalBytes", totalBytes)
                .put("segCount", segCount)
                .put("done", arr)
            metaFile.writeText(obj.toString())
        }
    }

    private class SpeedMeter(private val totalBytes: Long) {
        private var lastTickMs = System.currentTimeMillis()
        private var lastBytes = 0L

        fun tick(nowBytes: Long): Pair<Long, Long?>? {
            val now = System.currentTimeMillis()
            val dt = now - lastTickMs
            if (dt < 380L) return null
            val db = (nowBytes - lastBytes).coerceAtLeast(0L)
            val speed = (db * 1000L) / dt.coerceAtLeast(1L)
            val eta = if (totalBytes > nowBytes && speed > 0L) (totalBytes - nowBytes) / speed else null
            lastTickMs = now
            lastBytes = nowBytes
            return speed to eta
        }
    }
}
