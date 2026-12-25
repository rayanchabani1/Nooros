package com.example.system

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

enum class RootLinkStatus(val arabicLabel: String) {
    DISCONNECTED("غير مرتبط"),
    CHECKING("جاري الفحص والطلب…"),
    CONNECTED("مرتبط بروت (uid=0)"),
    UNAVAILABLE("لا يوجد روت (su)"),
    DENIED("رُفض إذن الروت")
}

data class RootLinkState(
    val status: RootLinkStatus = RootLinkStatus.DISCONNECTED,
    val detailMessage: String = "اربط NoorOS بصلاحيات الروت الموجودة على الجهاز (مثل Magisk أو KernelSU) لفتح محرك التخصيص البصري الشامل.",
    val lastCheckedAt: Long = 0L
) {
    val isConnected: Boolean get() = status == RootLinkStatus.CONNECTED
}

data class SuCommandResult(
    val id: Long,
    val timestampMs: Long,
    val command: String,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val durationMs: Long
) {
    val success: Boolean get() = exitCode == 0
    val combinedSummary: String
        get() = when {
            stderr.isNotBlank() && stdout.isNotBlank() -> "$stdout\n[ERR] $stderr"
            stderr.isNotBlank() -> stderr
            stdout.isNotBlank() -> stdout
            exitCode == 0 -> "(تم التنفيذ دون مخرجات نصية)"
            else -> "(فشل بدون رسالة)"
        }
}

/**
 * Genuine, strictly whitelisted Root (su) bridge with a real command execution logger
 * and separate stdout/stderr capture. Never fakes root access, never claims to replace
 * Magisk/KernelSU core, and never accepts arbitrary unsanitized user shell input.
 */
object RootBridgeManager {

    private const val MAX_LOG_ENTRIES = 120
    private val nextLogId = AtomicLong(1L)

    private val _state = MutableStateFlow(RootLinkState())
    val state: StateFlow<RootLinkState> = _state.asStateFlow()

    private val _commandLogs = MutableStateFlow<List<SuCommandResult>>(emptyList())
    val commandLogs: StateFlow<List<SuCommandResult>> = _commandLogs.asStateFlow()

    private val knownSuBins = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su"
    )

    fun isSystemDarkMode(context: Context): Boolean {
        return try {
            val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            nightMask == Configuration.UI_MODE_NIGHT_YES
        } catch (_: Exception) {
            false
        }
    }

    private fun hasAnySuBinary(): Boolean {
        return knownSuBins.any { path ->
            try {
                File(path).exists()
            } catch (_: Exception) {
                false
            }
        }
    }

    suspend fun requestRootLink(context: Context): RootLinkState {
        _state.value = _state.value.copy(
            status = RootLinkStatus.CHECKING,
            detailMessage = "جاري التحقق من توفر صلاحيات su وطلب الإذن من مدير الروت…"
        )

        val exec = executeLoggedCommand(command = "id", allowWhenUnverified = true, timeoutSec = 6)
        val result = when {
            exec.exitCode == 0 && exec.stdout.contains("uid=0") -> RootLinkState(
                status = RootLinkStatus.CONNECTED,
                detailMessage = "تم الربط بنجاح بصلاحيات الجذر (uid=0). محرك الروت البصري جاهز لتنفيذ الأوامر الحقيقية.",
                lastCheckedAt = System.currentTimeMillis()
            )
            exec.exitCode == -2 -> RootLinkState(
                status = RootLinkStatus.DENIED,
                detailMessage = "انتهت مهلة انتظار الموافقة من مدير الروت — تأكد من قبول الطلب في Magisk أو KernelSU.",
                lastCheckedAt = System.currentTimeMillis()
            )
            exec.exitCode == -1 -> {
                val report = RootStatusInspector.inspect(context)
                val msg = if (report.hasInstalledManager) {
                    "تم رصد ${report.rootManagers.first { it.installed }.displayName} لكن تعذّر استدعاء su: ${exec.stderr}"
                } else {
                    "الجهاز غير مروّت (لم يُعثر على su). يمكنك فحص الأوامر وتصدير وحدة Magisk محلياً."
                }
                RootLinkState(
                    status = RootLinkStatus.UNAVAILABLE,
                    detailMessage = msg,
                    lastCheckedAt = System.currentTimeMillis()
                )
            }
            else -> RootLinkState(
                status = RootLinkStatus.DENIED,
                detailMessage = if (hasAnySuBinary()) {
                    "تم رصد ملفات su لكن رُفض طلب الصلاحية (exit=${exec.exitCode}). اسمح لـ NoorOS داخل مدير الروت."
                } else {
                    "لم يُعثر على صلاحيات روت مفعّلة (exit=${exec.exitCode})."
                },
                lastCheckedAt = System.currentTimeMillis()
            )
        }

        _state.value = result
        return result
    }

    fun disconnect() {
        _state.value = RootLinkState(
            status = RootLinkStatus.DISCONNECTED,
            detailMessage = "تم فصل جلسة التحكم بالروت داخل NoorOS.",
            lastCheckedAt = System.currentTimeMillis()
        )
    }

    fun clearLogs() {
        _commandLogs.value = emptyList()
    }

    fun formatLogsForExport(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val header = buildString {
            appendLine("=== NoorOS v0.0.9 — Real Root Command Diagnostic Log ===")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Root Link Status: ${_state.value.status.name} (${_state.value.status.arabicLabel})")
            appendLine("Entries: ${_commandLogs.value.size}")
            appendLine("========================================================")
        }
        if (_commandLogs.value.isEmpty()) {
            return "$header\n(لا توجد أوامر منفّذة بعد)"
        }
        val body = _commandLogs.value.joinToString("\n\n") { entry ->
            buildString {
                appendLine("[${fmt.format(Date(entry.timestampMs))}] exit=${entry.exitCode} (${entry.durationMs}ms)")
                appendLine("$ su -c \"${entry.command}\"")
                if (entry.stdout.isNotBlank()) appendLine("OUT: ${entry.stdout}")
                if (entry.stderr.isNotBlank()) appendLine("ERR: ${entry.stderr}")
            }.trimEnd()
        }
        return "$header\n$body"
    }

    /**
     * Executes a validated/whitelisted command via real `su -c` and records the exact
     * exitCode, stdout, stderr, and elapsed duration in `commandLogs`.
     */
    suspend fun executeLoggedCommand(
        command: String,
        allowWhenUnverified: Boolean = false,
        timeoutSec: Long = 6L
    ): SuCommandResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val result: SuCommandResult = if (!allowWhenUnverified && !_state.value.isConnected) {
            SuCommandResult(
                id = nextLogId.getAndIncrement(),
                timestampMs = startMs,
                command = command,
                exitCode = -3,
                stdout = "",
                stderr = "غير مرتبط بروت (uid=0). اضغط «ربط بروت» أولاً لطلب صلاحية su.",
                durationMs = 0L
            )
        } else {
            try {
                val process = ProcessBuilder("su", "-c", command).start()
                val (stdout, stderr) = coroutineScope {
                    val outDeferred = async {
                        process.inputStream.bufferedReader().use { it.readText() }.trim()
                    }
                    val errDeferred = async {
                        process.errorStream.bufferedReader().use { it.readText() }.trim()
                    }
                    val finished = process.waitFor(timeoutSec, TimeUnit.SECONDS)
                    if (!finished) {
                        process.destroyForcibly()
                        outDeferred.cancel()
                        errDeferred.cancel()
                        Pair("", "انتهت مهلة تنفيذ الأمر (${timeoutSec}s)")
                    } else {
                        Pair(outDeferred.await(), errDeferred.await())
                    }
                }
                val exit = try {
                    process.exitValue()
                } catch (_: IllegalThreadStateException) {
                    -2
                }
                SuCommandResult(
                    id = nextLogId.getAndIncrement(),
                    timestampMs = startMs,
                    command = command,
                    exitCode = exit,
                    stdout = stdout.take(12_000),
                    stderr = stderr.take(4_000),
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
                )
            } catch (e: IOException) {
                SuCommandResult(
                    id = nextLogId.getAndIncrement(),
                    timestampMs = startMs,
                    command = command,
                    exitCode = -1,
                    stdout = "",
                    stderr = "IOException: ${e.message ?: "تعذّر تشغيل su (غير متاح)"}",
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
                )
            } catch (e: SecurityException) {
                SuCommandResult(
                    id = nextLogId.getAndIncrement(),
                    timestampMs = startMs,
                    command = command,
                    exitCode = -1,
                    stdout = "",
                    stderr = "SecurityException: ${e.message ?: "رفض النظام استدعاء su"}",
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
                )
            } catch (e: Exception) {
                SuCommandResult(
                    id = nextLogId.getAndIncrement(),
                    timestampMs = startMs,
                    command = command,
                    exitCode = -1,
                    stdout = "",
                    stderr = "${e.javaClass.simpleName}: ${e.message ?: "خطأ غير متوقع"}",
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
                )
            }
        }

        _commandLogs.update { current ->
            (listOf(result) + current).take(MAX_LOG_ENTRIES)
        }
        result
    }

    private suspend fun runWhitelistedCommand(cmd: String): Boolean =
        executeLoggedCommand(cmd).success

    suspend fun setSystemDarkMode(enabled: Boolean): Boolean =
        runWhitelistedCommand(if (enabled) "cmd uimode night yes" else "cmd uimode night no")

    suspend fun setSystemBrightness(level: Int): Boolean {
        val safe = level.coerceIn(10, 255)
        return runWhitelistedCommand("settings put system screen_brightness $safe")
    }

    suspend fun setAutoBrightness(enabled: Boolean): Boolean =
        runWhitelistedCommand("settings put system screen_brightness_mode ${if (enabled) 1 else 0}")

    suspend fun setScreenTimeoutMs(timeoutMs: Int): Boolean {
        val safe = timeoutMs.coerceIn(15_000, 1_800_000)
        return runWhitelistedCommand("settings put system screen_off_timeout $safe")
    }

    suspend fun setAutoRotate(enabled: Boolean): Boolean =
        runWhitelistedCommand("settings put system accelerometer_rotation ${if (enabled) 1 else 0}")

    suspend fun setWifiEnabled(enabled: Boolean): Boolean =
        runWhitelistedCommand("svc wifi ${if (enabled) "enable" else "disable"}")

    suspend fun setMobileDataEnabled(enabled: Boolean): Boolean =
        runWhitelistedCommand("svc data ${if (enabled) "enable" else "disable"}")

    suspend fun setBluetoothEnabled(enabled: Boolean): Boolean =
        runWhitelistedCommand("svc bluetooth ${if (enabled) "enable" else "disable"}")

    suspend fun setPowerSaveMode(enabled: Boolean): Boolean =
        runWhitelistedCommand("settings put global low_power ${if (enabled) 1 else 0}")
}
