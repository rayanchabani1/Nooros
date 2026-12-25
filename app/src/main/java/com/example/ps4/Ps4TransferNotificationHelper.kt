package com.example.ps4

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.ui.components.formatEta
import com.example.ui.components.formatSpeedMb

object Ps4TransferNotificationHelper {
    private const val CHANNEL_ID = "nooros_ps4_transfers"
    private const val NOTIF_ID = 4109

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                mgr.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "نقل ملفات PS4",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "إشعارات تقدم وسرعة نقل ملفات PKG إلى PS4"
                        setShowBadge(false)
                    }
                )
            }
        }
    }

    private fun canNotify(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    fun showProgress(context: Context, job: TransferJob) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val pct = (job.progressFraction * 100).toInt()
        val detail = "${job.status.arabicLabel} • ${formatSpeedMb(job.speedBytesPerSec)} • ETA ${formatEta(job.etaSeconds)}"
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle(job.fileName)
            .setContentText(detail)
            .setOnlyAlertOnce(true)
            .setOngoing(job.status.isActive)
            .setProgress(100, pct, job.totalBytes <= 0L)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIF_ID, notif) }
    }

    fun showFinished(context: Context, fileName: String, success: Boolean, message: String) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(
                if (success) android.R.drawable.stat_sys_upload_done
                else android.R.drawable.stat_notify_error
            )
            .setContentTitle(if (success) "اكتمل النقل: $fileName" else "تعذّر النقل: $fileName")
            .setContentText(message)
            .setAutoCancel(true)
            .setOngoing(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIF_ID, notif) }
    }

    fun dismiss(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_ID) }
    }
}
