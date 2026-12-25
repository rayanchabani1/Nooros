package com.example.ps4

import java.util.UUID

enum class TransferRoute(val id: String, val arabicLabel: String, val shortBadge: String) {
    AUTO("auto", "اختيار تلقائي ذكي", "AUTO"),
    RPI_DIRECT_12800("rpi_12800", "تثبيت مباشر RPI (12800)", "RPI 12800"),
    FTP_STREAM_2121("ftp_stream", "بث مباشر FTP (2121)", "GHOST FTP"),
    FTP_STAGED_2121("ftp_staged", "تنزيل مؤقت ثم رفع FTP (2121)", "FTP 2121"),
    BINLOADER_9090("bin_9090", "BinLoader (.bin فقط 9090)", "BIN 9090"),
    UNAVAILABLE("unavailable", "لا يوجد مسار متاح", "OFFLINE");

    companion object {
        fun fromId(id: String?): TransferRoute =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class TransferJobStatus(val id: String, val arabicLabel: String) {
    QUEUED("queued", "في الانتظار"),
    PROBING("probing", "فحص المسار"),
    DOWNLOADING("downloading", "جارٍ التنزيل للهاتف"),
    VERIFYING("verifying", "فحص SHA-256"),
    UPLOADING("uploading", "جارٍ الرفع إلى PS4"),
    PAUSED("paused", "متوقف مؤقتاً"),
    COMPLETED("completed", "مكتمل"),
    FAILED("failed", "فشل"),
    CANCELLED("cancelled", "ملغى");

    val isActive: Boolean
        get() = this == PROBING || this == DOWNLOADING || this == VERIFYING || this == UPLOADING

    val isTerminal: Boolean
        get() = this == COMPLETED || this == CANCELLED

    companion object {
        fun fromId(id: String?): TransferJobStatus =
            entries.firstOrNull { it.id == id } ?: QUEUED
    }
}

data class TransferJob(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val sourceUrl: String = "",
    val localFilePath: String = "",
    val profileId: String,
    val profileName: String,
    val targetDir: String = "/data/pkg",
    val chosenRoute: TransferRoute = TransferRoute.AUTO,
    val status: TransferJobStatus = TransferJobStatus.QUEUED,
    val bytesDone: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long? = null,
    val speedSamples: List<Long> = emptyList(),
    val sha256: String? = null,
    val routeReason: String = "",
    val errorMessage: String? = null,
    val supportsRanges: Boolean = false,
    val stagedFileDeleted: Boolean = false,
    val segmentCount: Int = 1,
    val ftpBufferKb: Int = 128,
    val ftpFallbackUsed: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (bytesDone.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class TransferSettings(
    val keepWakeLock: Boolean = true,
    val computeSha256: Boolean = false,
    val bandwidthLimitKbPerSec: Int = 0, // 0 = unlimited
    val preferGhostStream: Boolean = false,
    val trySegmentedFtp: Boolean = true,
    val hapticFeedback: Boolean = true
)

data class FtpCapabilities(
    val supportsRest: Boolean = false,
    val supportsAppe: Boolean = false,
    val supportsSize: Boolean = false,
    val rawFeatures: String = ""
)

data class SmartRouteDecision(
    val route: TransferRoute,
    val reason: String,
    val probe: Ps4ProbeResult,
    val rpiClosedHint: String? = null
)

data class UrlBatchAnalysis(
    val validUrls: List<String>,
    val invalidEntries: List<String>,
    val duplicatesRemoved: Int
)
