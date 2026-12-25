package com.example.system

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.File

data class RootManagerDetection(
    val packageName: String,
    val displayName: String,
    val installed: Boolean
)

data class RootStatusReport(
    val detectedSuPaths: List<String>,
    val rootManagers: List<RootManagerDetection>,
    val buildTags: String,
    val buildType: String,
    val isTestKeys: Boolean,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val deviceModel: String,
    val manufacturer: String,
    val hardware: String
) {
    val hasInstalledManager: Boolean get() = rootManagers.any { it.installed }
    val hasSuBinary: Boolean get() = detectedSuPaths.isNotEmpty()
    val statusTitle: String
        get() = when {
            rootManagers.any { it.installed && it.displayName.contains("Magisk") } -> "تم رصد مدير Magisk على الجهاز"
            hasInstalledManager -> "تم رصد مدير روت مثبت"
            hasSuBinary -> "تم العثور على ملفات su في النظام"
            isTestKeys -> "بصمة نظام غير رسمية (test-keys)"
            else -> "لم يُرصد روت ظاهر (نظام قياسي)"
        }
}

/**
 * Strictly READ-ONLY real environment inspector for Root / Magisk status.
 * Never executes privileged commands, never attempts exploits, and never fakes replacing Magisk.
 */
object RootStatusInspector {

    private val knownSuPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/data/local/su",
        "/su/bin/su"
    )

    private val knownManagers = listOf(
        "com.topjohnwu.magisk" to "Magisk",
        "io.github.vvb2060.magisk" to "Magisk (Alpha/Fork)",
        "me.weishu.kernelsu" to "KernelSU",
        "me.bmax.apatch" to "APatch",
        "eu.chainfire.supersu" to "SuperSU"
    )

    fun inspect(context: Context): RootStatusReport {
        val suHits = knownSuPaths.filter { path ->
            try {
                File(path).exists()
            } catch (_: SecurityException) {
                false
            } catch (_: Exception) {
                false
            }
        }

        val pm = context.packageManager
        val managers = knownManagers.map { (pkg, label) ->
            val installed = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            } catch (_: Exception) {
                false
            }
            RootManagerDetection(packageName = pkg, displayName = label, installed = installed)
        }

        val tags = Build.TAGS.orEmpty()
        val patch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.orEmpty()
        } else {
            "—"
        }

        return RootStatusReport(
            detectedSuPaths = suHits,
            rootManagers = managers,
            buildTags = tags.ifEmpty { "release-keys" },
            buildType = Build.TYPE.orEmpty(),
            isTestKeys = tags.contains("test-keys", ignoreCase = true),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = patch,
            deviceModel = Build.MODEL.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            hardware = Build.HARDWARE.orEmpty()
        )
    }
}
