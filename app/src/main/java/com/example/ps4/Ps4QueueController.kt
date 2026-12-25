package com.example.ps4

import android.content.Context
import com.example.system.SystemControlsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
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
    val engine = Ps4SmartTransferEngine(appContext, bridgeClient)

    private val _jobs = MutableStateFlow(store.loadJobs())
    val jobs: StateFlow<List<TransferJob>> = _jobs

    private val _settings = MutableStateFlow(store.loadSettings())
    val settings: StateFlow<TransferSettings> = _settings

    private val _logs = MutableStateFlow<List<Ps4LogEntry>>(emptyList())
    val logs: StateFlow<List<Ps4LogEntry>> = _logs

    private val _ftpRefreshTick = MutableStateFlow(0L)
    val ftpRefreshTick: StateFlow<Long> = _ftpRefreshTick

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
            // Clean up partial staging file for cancelled URL download
            runCatching {
                File(Ps4TransferStore.stagingDir(appContext), "${target.id}_${target.fileName}.part").delete()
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

                val result = engine.executeJob(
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
}
