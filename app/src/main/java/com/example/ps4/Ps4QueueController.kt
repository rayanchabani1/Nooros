package com.example.ps4

import android.content.Context
import com.example.system.SystemControlsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lifecycle-safe queue controller held by NoorViewModel so smart PS4 transfers
 * continue smoothly across screen navigation, persist across restarts, emit progress
 * notifications & haptic cues, and trigger automatic /data/pkg FTP refreshes.
 */
class Ps4QueueController(
    context: Context,
    private val scope: CoroutineScope,
    private val onToast: (String) -> Unit
) {
    private val appContext = context.applicationContext
    val store = Ps4TransferStore(appContext)
    val profileStore = Ps4ProfileStore(appContext)
    val bridgeClient = Ps4BridgeClient()
    val transferConfig = TransferConfig()
    val sourcesStore = PkgSourcesStore(appContext)
    val sourcesClient = PkgSourcesClient(bridgeClient, transferConfig)
    val hubStore = NoorHubStore(appContext)
    val hubProbe = NoorHubProbe(appContext)
    val hubSessionManager = NoorHubSessionManager(hubProbe, hubStore)
    val hubEngine = NoorHubEngine(appContext, hubProbe, hubSessionManager)
    val fastEngine = FastPs4TransferEngine(appContext, bridgeClient, transferConfig, sourcesClient)
    val engine = fastEngine.core

    private val _jobs = MutableStateFlow(store.loadJobs())
    val jobs: StateFlow<List<TransferJob>> = _jobs

    private val _settings = MutableStateFlow(store.loadSettings())
    val settings: StateFlow<TransferSettings> = _settings

    private val _logs = MutableStateFlow<List<Ps4LogEntry>>(emptyList())
    val logs: StateFlow<List<Ps4LogEntry>> = _logs

    private val _ftpRefreshTick = MutableStateFlow(0L)
    val ftpRefreshTick: StateFlow<Long> = _ftpRefreshTick

    private val _pkgSources = MutableStateFlow(sourcesStore.loadSources())
    val pkgSources: StateFlow<List<PkgSource>> = _pkgSources

    private val _pkgItems = MutableStateFlow(sourcesStore.loadItems())
    val pkgItems: StateFlow<List<PkgCatalogItem>> = _pkgItems

    private val _pkgCacheUpdatedMs = MutableStateFlow(sourcesStore.cacheUpdatedAtMs())
    val pkgCacheUpdatedMs: StateFlow<Long> = _pkgCacheUpdatedMs

    private val _pkgSearchHistory = MutableStateFlow(sourcesStore.loadSearchHistory())
    val pkgSearchHistory: StateFlow<List<String>> = _pkgSearchHistory

    private val _pkgSyncBusy = MutableStateFlow(false)
    val pkgSyncBusy: StateFlow<Boolean> = _pkgSyncBusy

    private val _pkgCheckProgress = MutableStateFlow<String?>(null)
    val pkgCheckProgress: StateFlow<String?> = _pkgCheckProgress

    // Unified NoorHub 0.1.3 StateFlows (single source of truth shared by /noorhub & /ps4)
    private val _hubReadiness = MutableStateFlow(NoorHubReadinessScore())
    val hubReadiness: StateFlow<NoorHubReadinessScore> = _hubReadiness

    private val _hubStorageSummary = MutableStateFlow(
        NoorHubFtpStorageSummary(localStagingBytes = hubProbe.getLocalStagingBytes())
    )
    val hubStorageSummary: StateFlow<NoorHubFtpStorageSummary> = _hubStorageSummary

    private val _companionMonitor = MutableStateFlow(NoorHubCompanionMonitorState())
    val companionMonitor: StateFlow<NoorHubCompanionMonitorState> = _companionMonitor

    private val _hubSessionHistory = MutableStateFlow(hubStore.loadSessionHistory())
    val hubSessionHistory: StateFlow<List<NoorHubSessionHistoryEntry>> = _hubSessionHistory

    private var companionMonitorJob: Job? = null

    private val pauseFlags = ConcurrentHashMap<String, AtomicBoolean>()
    private val cancelFlags = ConcurrentHashMap<String, AtomicBoolean>()
    private var runnerJob: Job? = null
    private var lastPersistMs = 0L

    fun updateSettings(next: TransferSettings) {
        _settings.value = next
        store.saveSettings(next)
    }

    fun appendLog(entry: Ps4LogEntry) {
        _logs.update { (listOf(entry) + it).take(100) }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun enqueueUrls(urls: List<String>, profile: Ps4DeviceProfile, targetDir: String = "/data/pkg") {
        if (urls.isEmpty()) return
        val newJobs = urls.map { url ->
            TransferJob(
                fileName = engine.inferFileName(url),
                sourceUrl = url.trim(),
                profileId = profile.id,
                profileName = profile.name,
                targetDir = targetDir,
                chosenRoute = TransferRoute.AUTO,
                status = TransferJobStatus.QUEUED
            )
        }
        _jobs.update { newJobs + it }
        persistNow()
        onToast("أُضيفت ${newJobs.size} مهمة إلى طابور النقل الذكي")
        pumpQueue()
    }

    fun enqueueLocalFile(file: File, profile: Ps4DeviceProfile, targetDir: String = "/data/pkg") {
        val job = TransferJob(
            fileName = file.name,
            sourceUrl = "",
            localFilePath = file.absolutePath,
            profileId = profile.id,
            profileName = profile.name,
            targetDir = targetDir,
            chosenRoute = TransferRoute.FTP_STAGED_2121,
            status = TransferJobStatus.QUEUED,
            totalBytes = file.length().coerceAtLeast(0L)
        )
        _jobs.update { listOf(job) + it }
        persistNow()
        onToast("أُضيف «${file.name}» إلى طابور الرفع")
        pumpQueue()
    }

    fun pauseJob(jobId: String) {
        pauseFlags[jobId]?.set(true)
        _jobs.update { list ->
            list.map {
                if (it.id == jobId && (it.status.isActive || it.status == TransferJobStatus.QUEUED)) {
                    it.copy(status = TransferJobStatus.PAUSED, speedBytesPerSec = 0L, etaSeconds = null, updatedAtMs = System.currentTimeMillis())
                } else it
            }
        }
        persistNow()
    }

    fun resumeOrRetryJob(jobId: String) {
        pauseFlags[jobId]?.set(false)
        cancelFlags[jobId]?.set(false)
        _jobs.update { list ->
            list.map {
                if (it.id == jobId && (it.status == TransferJobStatus.PAUSED || it.status == TransferJobStatus.FAILED || it.status == TransferJobStatus.CANCELLED)) {
                    it.copy(status = TransferJobStatus.QUEUED, errorMessage = null, updatedAtMs = System.currentTimeMillis())
                } else it
            }
        }
        persistNow()
        pumpQueue()
    }

    fun cancelJob(jobId: String) {
        cancelFlags[jobId]?.set(true)
        val target = _jobs.value.firstOrNull { it.id == jobId }
        if (target != null && target.sourceUrl.isNotBlank()) {
            // Clean up partial staging & resume metadata for cancelled URL download
            runCatching {
                val part = File(Ps4TransferStore.stagingDir(appContext), "${target.id}_${target.fileName}.part")
                part.delete()
                File(part.parentFile, "${part.name}.parts.json").delete()
            }
        }
        _jobs.update { list ->
            list.map {
                if (it.id == jobId && !it.status.isTerminal) {
                    it.copy(status = TransferJobStatus.CANCELLED, speedBytesPerSec = 0L, etaSeconds = null, updatedAtMs = System.currentTimeMillis())
                } else it
            }
        }
        persistNow()
    }

    fun removeJob(jobId: String) {
        cancelFlags[jobId]?.set(true)
        _jobs.update { list -> list.filterNot { it.id == jobId } }
        persistNow()
    }

    fun clearFinished() {
        _jobs.update { list -> list.filterNot { it.status.isTerminal } }
        persistNow()
    }

    private fun pumpQueue() {
        if (runnerJob?.isActive == true) return
        runnerJob = scope.launch {
            while (true) {
                val next = _jobs.value.lastOrNull { it.status == TransferJobStatus.QUEUED } ?: break
                val profile = profileStore.loadProfiles().firstOrNull { it.id == next.profileId }
                if (profile == null) {
                    updateJob(
                        next.copy(
                            status = TransferJobStatus.FAILED,
                            errorMessage = "تم حذف بروفايل الجهاز المرتبط بهذه المهمة",
                            updatedAtMs = System.currentTimeMillis()
                        ),
                        forcePersist = true
                    )
                    continue
                }
                val pauseFlag = AtomicBoolean(false)
                val cancelFlag = AtomicBoolean(false)
                pauseFlags[next.id] = pauseFlag
                cancelFlags[next.id] = cancelFlag

                val result = fastEngine.executeAcceleratedJob(
                    job = next,
                    profile = profile,
                    settings = _settings.value,
                    pauseFlag = pauseFlag,
                    cancelFlag = cancelFlag,
                    onUpdate = { updated ->
                        updateJob(updated, forcePersist = false)
                        if (updated.status.isActive) {
                            Ps4TransferNotificationHelper.showProgress(appContext, updated)
                        }
                    },
                    onLog = { entry -> appendLog(entry) }
                )

                pauseFlags.remove(next.id)
                cancelFlags.remove(next.id)
                updateJob(result, forcePersist = true)

                when (result.status) {
                    TransferJobStatus.COMPLETED -> {
                        if (_settings.value.hapticFeedback) {
                            SystemControlsHelper.vibrateTick(appContext, strong = false)
                        }
                        val note = when (result.chosenRoute) {
                            TransferRoute.RPI_DIRECT_12800 -> "تم إرسال أمر التثبيت المباشر إلى PS4"
                            else -> "تم النقل إلى ${result.targetDir}" + if (result.stagedFileDeleted) " وحُذف المؤقت" else ""
                        }
                        Ps4TransferNotificationHelper.showFinished(appContext, result.fileName, true, note)
                        onToast("اكتمل نقل «${result.fileName}»")
                        if (result.chosenRoute != TransferRoute.RPI_DIRECT_12800) {
                            _ftpRefreshTick.update { it + 1L }
                        }
                    }
                    TransferJobStatus.FAILED -> {
                        if (_settings.value.hapticFeedback) {
                            SystemControlsHelper.vibrateTick(appContext, strong = true)
                        }
                        Ps4TransferNotificationHelper.showFinished(appContext, result.fileName, false, result.errorMessage ?: "فشل النقل")
                        onToast(result.errorMessage ?: "فشل نقل «${result.fileName}»")
                    }
                    TransferJobStatus.PAUSED, TransferJobStatus.CANCELLED -> {
                        Ps4TransferNotificationHelper.dismiss(appContext)
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun updateJob(updated: TransferJob, forcePersist: Boolean) {
        _jobs.update { list -> list.map { if (it.id == updated.id) updated else it } }
        val now = System.currentTimeMillis()
        if (forcePersist || now - lastPersistMs > 2500L) {
            lastPersistMs = now
            store.saveJobs(_jobs.value)
        }
    }

    private fun persistNow() {
        lastPersistMs = System.currentTimeMillis()
        store.saveJobs(_jobs.value)
    }

    // ── v0.1.1 PKG Sources Hub Operations ──

    fun currentNetworkKind(): ActiveNetworkKind = fastEngine.currentNetwork()

    fun enqueueCatalogItem(item: PkgCatalogItem, profile: Ps4DeviceProfile, targetDir: String = "/data/pkg") {
        val job = fastEngine.buildJobFromCatalogItem(item, profile, targetDir)
        _jobs.update { listOf(job) + it }
        persistNow()
        val cellularHint = if (fastEngine.shouldWarnCellular(item.sizeBytes)) " (تنبيه: بيانات الهاتف!)" else ""
        onToast("أُضيف «${item.title}» إلى الطابور$cellularHint")
        pumpQueue()
    }

    fun upsertSource(source: PkgSource) {
        _pkgSources.update { list ->
            val exists = list.any { it.id == source.id }
            val next = if (exists) list.map { if (it.id == source.id) source else it } else list + source
            sourcesStore.saveSources(next)
            next
        }
        onToast("تم حفظ المصدر «${source.name}»")
    }

    fun deleteSource(sourceId: String) {
        _pkgSources.update { list ->
            val next = list.filterNot { it.id == sourceId }
            sourcesStore.saveSources(next)
            next
        }
        onToast("تم حذف المصدر")
    }

    fun restoreDefaultPsPkgSource() {
        val next = sourcesStore.restoreDefaultSource()
        _pkgSources.value = next
        onToast("تمت استعادة مصدر PSPKG Arabic الافتراضي")
    }

    fun addManualCatalogItem(item: PkgCatalogItem) {
        _pkgItems.update { list ->
            val deduped = list.filterNot { it.url.equals(item.url, ignoreCase = true) }
            val next = listOf(item) + deduped
            sourcesStore.saveItems(next, touchCacheTimestamp = true)
            _pkgCacheUpdatedMs.value = sourcesStore.cacheUpdatedAtMs()
            next
        }
        onToast("تمت إضافة «${item.title}» إلى الفهرس")
    }

    fun addBatchUrlsToCatalog(rawText: String, sourceName: String = "لصق سريع") {
        val analysis = engine.extractUrlsFromText(rawText)
        if (analysis.validUrls.isEmpty()) {
            onToast("لم يُعثر على روابط صالحة")
            return
        }
        val newItems = analysis.validUrls.map { url ->
            sourcesClient.itemFromUrl(url, sourceId = "manual_batch", sourceName = sourceName)
        }
        _pkgItems.update { current ->
            val existingUrls = current.map { it.url.lowercase() }.toSet()
            val added = newItems.filterNot { it.url.lowercase() in existingUrls }
            val next = added + current
            sourcesStore.saveItems(next, touchCacheTimestamp = true)
            _pkgCacheUpdatedMs.value = sourcesStore.cacheUpdatedAtMs()
            next
        }
        onToast("أُضيف ${newItems.size} رابط (حُذف ${analysis.duplicatesRemoved} مكرر)")
    }

    fun importCatalogJsonText(rawJson: String, sourceName: String = "استيراد JSON"): Int {
        val (importedSources, importedItems) = runCatching {
            sourcesClient.parseHubImportJson(rawJson)
        }.getOrElse {
            emptyList<PkgSource>() to sourcesClient.parseCatalogJson(rawJson, "json_import", sourceName)
        }
        if (importedSources.isNotEmpty()) {
            _pkgSources.update { current ->
                val known = current.map { it.url.lowercase() }.toSet()
                val next = current + importedSources.filterNot { it.url.lowercase() in known }
                sourcesStore.saveSources(next)
                next
            }
        }
        if (importedItems.isNotEmpty()) {
            _pkgItems.update { current ->
                val known = current.map { it.url.lowercase() }.toSet()
                val next = importedItems.filterNot { it.url.lowercase() in known } + current
                sourcesStore.saveItems(next, touchCacheTimestamp = true)
                _pkgCacheUpdatedMs.value = sourcesStore.cacheUpdatedAtMs()
                next
            }
        }
        return importedSources.size + importedItems.size
    }

    fun toggleFavorite(itemId: String) {
        _pkgItems.update { list ->
            val next = list.map { if (it.id == itemId) it.copy(isFavorite = !it.isFavorite) else it }
            sourcesStore.saveItems(next)
            next
        }
    }

    fun deleteCatalogItem(itemId: String) {
        _pkgItems.update { list ->
            val next = list.filterNot { it.id == itemId }
            sourcesStore.saveItems(next)
            next
        }
    }

    fun pushSearchHistory(query: String) {
        _pkgSearchHistory.value = sourcesStore.pushSearchHistory(query)
    }

    fun clearSearchHistory() {
        sourcesStore.clearSearchHistory()
        _pkgSearchHistory.value = emptyList()
    }

    fun clearCatalogCache() {
        sourcesStore.clearCache()
        _pkgCacheUpdatedMs.value = 0L
        onToast("تم تصفير مؤقت كاش الفهرس")
    }

    fun syncHttpsSources(force: Boolean = false) {
        if (_pkgSyncBusy.value) return
        if (!force && !sourcesStore.isCacheExpired(transferConfig.cacheTtlMs)) {
            onToast("الكاش لا يزال صالحاً (6 ساعات) — اضغط «تحديث قسري» للمزامنة")
            return
        }
        val targets = _pkgSources.value.filter { it.enabled && it.type == PkgSourceType.JSON_HTTPS }
        if (targets.isEmpty()) {
            _pkgCacheUpdatedMs.value = System.currentTimeMillis()
            onToast("لا توجد مصادر JSON مفعّلة للمزامنة التلقائية")
            return
        }
        scope.launch {
            _pkgSyncBusy.value = true
            var addedCount = 0
            var failCount = 0
            val updatedSources = _pkgSources.value.toMutableList()
            val mergedItems = _pkgItems.value.toMutableList()
            targets.forEach { src ->
                val res = sourcesClient.fetchHttpsJsonSource(src)
                val idx = updatedSources.indexOfFirst { it.id == src.id }
                if (idx >= 0) updatedSources[idx] = res.source
                if (res.error != null) {
                    failCount++
                    appendLog(Ps4LogEntry("PKG HUB", src.name, false, 0L, res.error))
                } else {
                    val knownUrls = mergedItems.map { it.url.lowercase() }.toSet()
                    val fresh = res.items.filterNot { it.url.lowercase() in knownUrls }
                    mergedItems.addAll(0, fresh)
                    addedCount += fresh.size
                    appendLog(Ps4LogEntry("PKG HUB", src.name, true, 0L, "تمت المزامنة: ${res.items.size} عنصر (${fresh.size} جديد)"))
                }
            }
            sourcesStore.saveSources(updatedSources)
            _pkgSources.value = updatedSources
            sourcesStore.saveItems(mergedItems, touchCacheTimestamp = true)
            _pkgItems.value = mergedItems
            _pkgCacheUpdatedMs.value = sourcesStore.cacheUpdatedAtMs()
            _pkgSyncBusy.value = false
            onToast("انتهت المزامنة: +$addedCount عنصر${if (failCount > 0) " • فشل $failCount" else ""}")
        }
    }

    fun validateCatalogItem(itemId: String, onDone: ((PkgUrlCheckResult) -> Unit)? = null) {
        val target = _pkgItems.value.firstOrNull { it.id == itemId } ?: return
        scope.launch {
            val res = sourcesClient.validateLink(target.url)
            applyCheckResult(target.id, res)
            appendLog(Ps4LogEntry("HEAD CHECK", target.title, res.status != PkgLinkStatus.DEAD, 0L, res.note))
            onDone?.invoke(res)
        }
    }

    fun validateVisibleItems(itemIds: List<String>) {
        if (itemIds.isEmpty() || _pkgSyncBusy.value) return
        scope.launch {
            _pkgSyncBusy.value = true
            itemIds.forEachIndexed { idx, id ->
                val target = _pkgItems.value.firstOrNull { it.id == id } ?: return@forEachIndexed
                _pkgCheckProgress.value = "${idx + 1}/${itemIds.size}: ${target.title.take(22)}"
                val res = sourcesClient.validateLink(target.url)
                applyCheckResult(id, res)
            }
            _pkgCheckProgress.value = null
            _pkgSyncBusy.value = false
            onToast("اكتمل فحص ${itemIds.size} رابط")
        }
    }

    private fun applyCheckResult(itemId: String, res: PkgUrlCheckResult) {
        _pkgItems.update { list ->
            val next = list.map {
                if (it.id != itemId) it
                else it.copy(
                    linkStatus = res.status,
                    finalUrl = res.finalUrl,
                    redirectHops = res.redirectHops,
                    contentType = res.contentType,
                    acceptsRanges = res.acceptsRanges,
                    sizeBytes = if (res.contentLength > 0L) res.contentLength else it.sizeBytes,
                    titleId = it.titleId.ifBlank { res.inferredTitleId },
                    statusNote = res.note,
                    lastCheckedMs = System.currentTimeMillis()
                )
            }
            sourcesStore.saveItems(next)
            next
        }
    }

    fun exportHubJson(): String = sourcesStore.exportHubJson(_pkgSources.value, _pkgItems.value)

    // ── NoorHub 0.1.3 Unified State Actions ──

    fun updateReadinessFromReport(report: NoorHubCapabilityReport?) {
        _hubReadiness.value = hubProbe.computeReadinessScore(report)
        _hubStorageSummary.update { it.copy(localStagingBytes = hubProbe.getLocalStagingBytes()) }
    }

    fun refreshFtpStorage(profile: Ps4DeviceProfile) {
        scope.launch {
            val summary = hubProbe.inspectFtpStorage(profile)
            _hubStorageSummary.value = summary
            appendLog(
                Ps4LogEntry(
                    category = "STORAGE",
                    target = "${profile.hostIp}/data/pkg",
                    success = summary.error == null,
                    latencyMs = 0L,
                    summary = summary.error ?: "${summary.pkgFileCount} ملف • ${com.example.files.FileManagerEngine.formatSize(summary.pkgTotalBytes)}"
                )
            )
        }
    }

    fun refreshLocalStagingSize() {
        _hubStorageSummary.update { it.copy(localStagingBytes = hubProbe.getLocalStagingBytes()) }
    }

    fun cleanupStagingCacheAndRefresh(): Long {
        val (count, cleared) = Ps4TransferStore.clearStaging(appContext)
        _hubStorageSummary.update { it.copy(localStagingBytes = hubProbe.getLocalStagingBytes()) }
        appendLog(
            Ps4LogEntry("CACHE", "ps4_staging", true, 0L, "تم تنظيف $count ملف (${com.example.files.FileManagerEngine.formatSize(cleared)})")
        )
        return cleared
    }

    fun updateSessionHistory(next: List<NoorHubSessionHistoryEntry>) {
        _hubSessionHistory.value = next
    }

    fun clearSessionHistory() {
        hubStore.clearSessionHistory()
        _hubSessionHistory.value = emptyList()
    }

    fun startCompanionMonitor(hostIp: String, port: Int = 9095, intervalMs: Long = 5000L) {
        stopCompanionMonitor()
        val cleanHost = hostIp.trim()
        if (cleanHost.isBlank()) return
        _companionMonitor.value = NoorHubCompanionMonitorState(
            running = true,
            statusMessage = "جارٍ مراقبة $cleanHost:$port..."
        )
        companionMonitorJob = scope.launch {
            var failures = 0
            var alerted = false
            while (isActive) {
                val json = hubProbe.readCompanionStatus(cleanHost, port)
                if (!json.isNullOrBlank()) {
                    failures = 0
                    alerted = false
                    _companionMonitor.value = NoorHubCompanionMonitorState(
                        running = true,
                        online = true,
                        latestJson = json,
                        lastOkMs = System.currentTimeMillis(),
                        consecutiveFailures = 0,
                        disconnectAlert = false,
                        statusMessage = "متصل • تحديث حي كل ${intervalMs / 1000}ث"
                    )
                } else {
                    failures++
                    val shouldAlert = failures >= 2
                    _companionMonitor.update { prev ->
                        prev.copy(
                            running = true,
                            online = false,
                            consecutiveFailures = failures,
                            disconnectAlert = shouldAlert,
                            statusMessage = if (shouldAlert) "انقطاع! ($failures محاولات فاشلة)" else "لم يستجب المنفذ $port"
                        )
                    }
                    if (shouldAlert && !alerted) {
                        alerted = true
                        onToast("تنبيه: انقطع الاتصال بخادم NoorOS Companion ($port)")
                    }
                }
                delay(intervalMs)
            }
        }
    }

    fun stopCompanionMonitor() {
        companionMonitorJob?.cancel()
        companionMonitorJob = null
        _companionMonitor.update {
            it.copy(running = false, disconnectAlert = false, statusMessage = "متوقف")
        }
    }
}
