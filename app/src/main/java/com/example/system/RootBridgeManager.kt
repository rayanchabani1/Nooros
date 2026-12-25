package com.example.system

import android.content.Context
import android.content.res.Configuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

enum class RootLinkStatus(val arabicLabel: String) {
    DISCONNECTED("غير مرتبط"),
    CHECKING("جاري الفحص والطلب…"),
    CONNECTED("مرتبط بروت (uid=0)"),
    UNAVAILABLE("لا يوجد روت (su)"),
    DENIED("رُفض إذن الروت")
}

data class RootLinkState(
    val status: RootLinkStatus = RootLinkStatus.DISCONNECTED,
    val detailMessage: String = "اربط NoorOS بصلاحيات الروت الموجودة على الجهاز (مثل Magisk أو KernelSU) لفتح التحكم الشامل بالنظام.",
    val lastCheckedAt: Long = 0L
) {
    val isConnected: Boolean get() = status == RootLinkStatus.CONNECTED
}

/**
 * Genuine, strictly whitelisted Root (su) bridge and real Dark Mode status helper.
 * Never fakes root access, never runs exploits, and never accepts arbitrary shell commands.
 */
object RootBridgeManager {

    private val _state = MutableStateFlow(RootLinkState())
    val state: StateFlow<RootLinkState> = _state.asStateFlow()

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

    suspend fun requestRootLink(context: Context): RootLinkState = withContext(Dispatchers.IO) {
        _state.value = _state.value.copy(
            status = RootLinkStatus.CHECKING,
            detailMessage = "جاري التحقق من توفر صلاحيات su وطلب الإذن من مدير الروت…"
        )

        val result = try {
            val process = ProcessBuilder("su", "-c", "id")
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(6, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                RootLinkState(
                    status = RootLinkStatus.DENIED,
                    detailMessage = "انتهت مهلة انتظار الموافقة من مدير الروت — تأكد من قبول الطلب في Magisk أو KernelSU.",
                    lastCheckedAt = System.currentTimeMillis()
                )
            } else {
                val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
                val exit = process.exitValue()
                if (exit == 0 && output.contains("uid=0")) {
                    RootLinkState(
                        status = RootLinkStatus.CONNECTED,
                        detailMessage = "تم الربط بنجاح بصلاحيات الجذر (uid=0). أصبح بإمكانك تفعيل الوضع الداكن والسطوع والاتصالات مباشرة.",
                        lastCheckedAt = System.currentTimeMillis()
                    )
                } else {
                    RootLinkState(
                        status = RootLinkStatus.DENIED,
                        detailMessage = if (hasAnySuBinary()) {
                            "تم رصد ملفات su لكن رُفض طلب الصلاحية. اسمح لـ NoorOS داخل مدير الروت ثم أعد المحاولة."
                        } else {
                            "لم يُعثر على صلاحيات روت مفعّلة على هذا الجهاز. يعمل التطبيق حالياً بصلاحيات أندرويد القياسية."
                        },
                        lastCheckedAt = System.currentTimeMillis()
                    )
                }
            }
        } catch (_: IOException) {
            val report = RootStatusInspector.inspect(context)
            val msg = if (report.hasInstalledManager) {
                "تم رصد ${report.rootManagers.first { it.installed }.displayName} لكن تعذّر استدعاء su. افتح مدير الروت وتحقق من التفعيل."
            } else {
                "الجهاز غير مروّت (لم يُعثر على su). يعمل NoorOS بالكامل دون روت عبر إعدادات أندرويد الرسمية."
            }
            RootLinkState(
                status = RootLinkStatus.UNAVAILABLE,
                detailMessage = msg,
                lastCheckedAt = System.currentTimeMillis()
            )
        } catch (_: SecurityException) {
            RootLinkState(
                status = RootLinkStatus.DENIED,
                detailMessage = "منع النظام استدعاء صلاحيات الروت.",
                lastCheckedAt = System.currentTimeMillis()
            )
        } catch (_: Exception) {
            RootLinkState(
                status = RootLinkStatus.UNAVAILABLE,
                detailMessage = "تعذّر الربط بصلاحيات الروت على هذا الجهاز.",
                lastCheckedAt = System.currentTimeMillis()
            )
        }

        _state.value = result
        result
    }

    fun disconnect() {
        _state.value = RootLinkState(
            status = RootLinkStatus.DISCONNECTED,
            detailMessage = "تم فصل جلسة التحكم بالروت داخل NoorOS.",
            lastCheckedAt = System.currentTimeMillis()
        )
    }

    private suspend fun runWhitelistedCommand(cmd: String): Boolean = withContext(Dispatchers.IO) {
        if (!_state.value.isConnected) return@withContext false
        try {
            val process = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(5, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@withContext false
            }
            process.exitValue() == 0
        } catch (_: Exception) {
            false
        }
    }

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
