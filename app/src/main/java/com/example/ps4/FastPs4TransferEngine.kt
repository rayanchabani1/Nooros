package com.example.ps4

import android.content.Context
import java.util.concurrent.atomic.AtomicBoolean

/**
 * NoorOS v0.1.1 FastPs4TransferEngine:
 * High-level Smart Accelerator facade unifying PKG Sources Hub link checks,
 * fixed 4-part HTTP Range downloads (> 8 MB) with .parts.json resume,
 * adaptive FTP buffer upload (128 KB -> automatic fallback to 64 KB on 426/rejection),
 * and strict Port 9090 isolation for .bin/.elf payloads only.
 */
class FastPs4TransferEngine(
    private val context: Context,
    val bridgeClient: Ps4BridgeClient = Ps4BridgeClient(),
    val config: TransferConfig = TransferConfig(),
    val sourcesClient: PkgSourcesClient = PkgSourcesClient(bridgeClient, config)
) {
    val core: Ps4SmartTransferEngine = Ps4SmartTransferEngine(context, bridgeClient, config)

    fun currentNetwork(): ActiveNetworkKind = Ps4NetworkObserver.currentNetworkKind(context)

    fun shouldWarnCellular(sizeBytes: Long): Boolean {
        val net = currentNetwork()
        return config.warnOnCellularBigFile && net.isMeteredRisk && sizeBytes >= config.cellularWarnThresholdBytes
    }

    suspend fun inspectCatalogItem(item: PkgCatalogItem): PkgUrlCheckResult =
        sourcesClient.validateLink(item.url)

    suspend fun executeAcceleratedJob(
        job: TransferJob,
        profile: Ps4DeviceProfile,
        settings: TransferSettings,
        pauseFlag: AtomicBoolean,
        cancelFlag: AtomicBoolean,
        onUpdate: (TransferJob) -> Unit,
        onLog: (Ps4LogEntry) -> Unit
    ): TransferJob = core.executeJob(
        job = job,
        profile = profile,
        settings = settings,
        pauseFlag = pauseFlag,
        cancelFlag = cancelFlag,
        onUpdate = onUpdate,
        onLog = onLog
    )

    fun buildJobFromCatalogItem(
        item: PkgCatalogItem,
        profile: Ps4DeviceProfile,
        targetDir: String = "/data/pkg"
    ): TransferJob {
        val safeUrl = item.finalUrl.ifBlank { item.url }.trim()
        val rawName = if (item.title.endsWith(".pkg", ignoreCase = true)) item.title else core.inferFileName(safeUrl)
        return TransferJob(
            fileName = Ps4TransferStore.safeFileName(rawName, fallback = "package.pkg"),
            sourceUrl = safeUrl,
            profileId = profile.id,
            profileName = profile.name,
            targetDir = targetDir,
            chosenRoute = TransferRoute.AUTO,
            status = TransferJobStatus.QUEUED,
            totalBytes = item.sizeBytes.coerceAtLeast(0L),
            supportsRanges = item.acceptsRanges,
            segmentCount = if (item.acceptsRanges && item.sizeBytes > config.minSegmentedSizeBytes) config.parallelSegments else 1,
            ftpBufferKb = config.initialFtpBufferBytes / 1024
        )
    }
}
