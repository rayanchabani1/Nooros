package com.example.system

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent

/**
 * Real Android media playback detection and hardware-standard media key control.
 * Shows the smart media bar ONLY when real audio/radio is actively playing.
 */
object MediaStatusMonitor {

    fun isExternalAudioActive(context: Context): Boolean {
        return try {
            val am = context.getSystemService(AudioManager::class.java)
            am?.isMusicActive == true
        } catch (_: Exception) {
            false
        }
    }

    fun sendMediaKey(context: Context, keyCode: Int) {
        try {
            val am = context.getSystemService(AudioManager::class.java) ?: return
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        } catch (_: Exception) {
        }
    }

    fun playPause(context: Context) = sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun next(context: Context) = sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    fun previous(context: Context) = sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
}
