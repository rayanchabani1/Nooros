package com.example.system

import android.app.Activity
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings

data class AudioMixerState(
    val media: Int = 0,
    val mediaMax: Int = 15,
    val ring: Int = 0,
    val ringMax: Int = 7,
    val notification: Int = 0,
    val notificationMax: Int = 7,
    val alarm: Int = 0,
    val alarmMax: Int = 7,
    val ringerMode: Int = AudioManager.RINGER_MODE_NORMAL
)

data class GlobalSystemControlsState(
    val canWriteSettings: Boolean = false,
    val systemBrightness: Int = 128, // 0..255
    val autoBrightness: Boolean = false,
    val screenTimeoutMs: Int = 60_000,
    val airplaneModeOn: Boolean = false,
    val powerSaveModeOn: Boolean = false,
    val autoRotateOn: Boolean = false,
    val bluetoothEnabled: Boolean? = null,
    val hasTorch: Boolean = false,
    val isTorchOn: Boolean = false,
    val mixer: AudioMixerState = AudioMixerState()
)

data class QuickControlsState(
    val mediaVolume: Int = 0,
    val maxMediaVolume: Int = 15,
    val ringerMode: Int = AudioManager.RINGER_MODE_NORMAL,
    val brightnessFraction: Float = 0.7f,
    val bluetoothEnabled: Boolean? = null,
    val hasTorch: Boolean = false,
    val isTorchOn: Boolean = false
)

/**
 * Genuine Android system controls for Audio streams, Ringer Mode, Window & optional global
 * WRITE_SETTINGS Brightness/Auto-Brightness/Screen-Timeout, Bluetooth state, Flashlight Torch,
 * Haptic vibration, and safe launchers for every standard Android Settings panel.
 */
object SystemControlsHelper {

    @Volatile
    private var torchStateCache: Boolean = false

    fun readState(context: Context, currentWindowBrightness: Float? = null): QuickControlsState {
        val am = context.getSystemService(AudioManager::class.java)
        val mediaVol = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val maxMediaVol = (am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        val ringer = am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        val sysBrightness = readSystemBrightness(context) / 255f
        val effectiveBrightness = if (currentWindowBrightness != null && currentWindowBrightness >= 0f) {
            currentWindowBrightness.coerceIn(0.05f, 1f)
        } else {
            sysBrightness.coerceIn(0.05f, 1f)
        }

        return QuickControlsState(
            mediaVolume = mediaVol,
            maxMediaVolume = maxMediaVol,
            ringerMode = ringer,
            brightnessFraction = effectiveBrightness,
            bluetoothEnabled = readBluetoothEnabled(context),
            hasTorch = hasFlashlight(context),
            isTorchOn = torchStateCache
        )
    }

    fun readGlobalState(context: Context): GlobalSystemControlsState {
        val am = context.getSystemService(AudioManager::class.java)
        val mixer = AudioMixerState(
            media = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0,
            mediaMax = (am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1),
            ring = am?.getStreamVolume(AudioManager.STREAM_RING) ?: 0,
            ringMax = (am?.getStreamMaxVolume(AudioManager.STREAM_RING) ?: 7).coerceAtLeast(1),
            notification = am?.getStreamVolume(AudioManager.STREAM_NOTIFICATION) ?: 0,
            notificationMax = (am?.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION) ?: 7).coerceAtLeast(1),
            alarm = am?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 0,
            alarmMax = (am?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 7).coerceAtLeast(1),
            ringerMode = am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        )

        val airplane = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        } catch (_: Exception) {
            false
        }
        val powerSave = try {
            context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        } catch (_: Exception) {
            false
        }
        val autoRotate = try {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) != 0
        } catch (_: Exception) {
            false
        }

        return GlobalSystemControlsState(
            canWriteSettings = canWriteSystemSettings(context),
            systemBrightness = readSystemBrightness(context),
            autoBrightness = readAutoBrightness(context),
            screenTimeoutMs = readScreenTimeoutMs(context),
            airplaneModeOn = airplane,
            powerSaveModeOn = powerSave,
            autoRotateOn = autoRotate,
            bluetoothEnabled = readBluetoothEnabled(context),
            hasTorch = hasFlashlight(context),
            isTorchOn = torchStateCache,
            mixer = mixer
        )
    }

    fun canWriteSystemSettings(context: Context): Boolean {
        return try {
            Settings.System.canWrite(context)
        } catch (_: Exception) {
            false
        }
    }

    fun openWriteSettingsPermission(context: Context) {
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            openSettingsAction(context, Settings.ACTION_SETTINGS)
        }
    }

    fun readSystemBrightness(context: Context): Int {
        return try {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS).coerceIn(0, 255)
        } catch (_: Exception) {
            160
        }
    }

    fun setSystemBrightness(context: Context, value: Int): Boolean {
        if (!canWriteSystemSettings(context)) return false
        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value.coerceIn(10, 255)
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun readAutoBrightness(context: Context): Boolean {
        return try {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } catch (_: Exception) {
            false
        }
    }

    fun setAutoBrightness(context: Context, enabled: Boolean): Boolean {
        if (!canWriteSystemSettings(context)) return false
        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                if (enabled) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun readScreenTimeoutMs(context: Context): Int {
        return try {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 60_000)
        } catch (_: Exception) {
            60_000
        }
    }

    fun setScreenTimeoutMs(context: Context, timeoutMs: Int): Boolean {
        if (!canWriteSystemSettings(context)) return false
        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_OFF_TIMEOUT,
                timeoutMs.coerceIn(15_000, 1_800_000)
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun setAutoRotate(context: Context, enabled: Boolean): Boolean {
        if (!canWriteSystemSettings(context)) return false
        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (enabled) 1 else 0
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun setStreamVolume(context: Context, streamType: Int, volume: Int) {
        try {
            val am = context.getSystemService(AudioManager::class.java) ?: return
            val max = am.getStreamMaxVolume(streamType)
            am.setStreamVolume(streamType, volume.coerceIn(0, max), 0)
        } catch (_: SecurityException) {
        }
    }

    fun setMediaVolume(context: Context, volume: Int) {
        setStreamVolume(context, AudioManager.STREAM_MUSIC, volume)
    }

    fun setRingerMode(context: Context, mode: Int): Boolean {
        return try {
            val am = context.getSystemService(AudioManager::class.java) ?: return false
            am.ringerMode = mode
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun applyWindowBrightness(activity: Activity?, fraction: Float) {
        if (activity == null) return
        try {
            val lp = activity.window.attributes
            lp.screenBrightness = fraction.coerceIn(0.05f, 1f)
            activity.window.attributes = lp
        } catch (_: Exception) {
        }
    }

    fun toggleTorch(context: Context): Boolean? {
        return try {
            val cm = context.getSystemService(CameraManager::class.java) ?: return null
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return null
            val next = !torchStateCache
            cm.setTorchMode(cameraId, next)
            torchStateCache = next
            next
        } catch (_: Exception) {
            null
        }
    }

    private fun readBluetoothEnabled(context: Context): Boolean? {
        return try {
            val bm = context.getSystemService(BluetoothManager::class.java)
            bm?.adapter?.isEnabled
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun hasFlashlight(context: Context): Boolean {
        return try {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        } catch (_: Exception) {
            false
        }
    }

    fun openBluetoothSettings(context: Context) = openSettingsAction(context, Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openWifiSettings(context: Context) = openSettingsAction(context, Settings.ACTION_WIFI_SETTINGS)
    fun openDisplaySettings(context: Context) = openSettingsAction(context, Settings.ACTION_DISPLAY_SETTINGS)
    fun openSoundSettings(context: Context) = openSettingsAction(context, Settings.ACTION_SOUND_SETTINGS)

    fun openSettingsAction(context: Context, action: String) {
        try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
    }

    fun vibrateTick(context: Context, strong: Boolean = false) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
            if (vibrator == null || !vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val duration = if (strong) 65L else 20L
                val amp = if (strong) VibrationEffect.DEFAULT_AMPLITUDE else 110
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (strong) 65L else 20L)
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }
}
