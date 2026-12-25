package com.example.prayer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Calendar

data class AzanTriggerEvent(
    val prayerName: PrayerName,
    val prayerTimeText: String,
    val hijriDisplay: String,
    val isPreview: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

object AzanEventBus {
    private val _events = MutableSharedFlow<AzanTriggerEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<AzanTriggerEvent> = _events.asSharedFlow()

    fun emit(event: AzanTriggerEvent) {
        _events.tryEmit(event)
    }
}

object PrayerAlarmScheduler {
    const val ACTION_PRAYER_ALARM = "com.aistudio.nooros.kqzmxp.ACTION_PRAYER_ALARM"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_HIJRI_DATE = "extra_hijri_date"
    const val CHANNEL_AZAN_ID = "noor_azan_channel"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_AZAN_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_AZAN_ID,
                    context.getString(R.string.channel_azan_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيهات مواقيت الصلاة الهادئة"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleNextPrayer(
        context: Context,
        entry: PrayerEntry,
        hijriDisplay: String,
        use24Hour: Boolean
    ): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            putExtra(EXTRA_PRAYER_NAME, entry.name.name)
            putExtra(EXTRA_PRAYER_TIME, PrayerTimeCalculator.formatMinutes(entry.minutesFromMidnight, use24Hour))
            putExtra(EXTRA_HIJRI_DATE, hijriDisplay)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            entry.name.notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    entry.timeEpochMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    entry.timeEpochMillis,
                    pendingIntent
                )
            }
            true
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, entry.timeEpochMillis, pendingIntent)
            false
        }
    }

    fun scheduleUpcomingFromCurrentSettings(context: Context) {
        val now = Calendar.getInstance()
        val city = PrayerCities.presets.first()
        val today = PrayerTimeCalculator.calculateSchedule(now, city.latitude, city.longitude, city.id, city.defaultMethod)
        val tomorrowCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrow = PrayerTimeCalculator.calculateSchedule(tomorrowCal, city.latitude, city.longitude, city.id, city.defaultMethod)
        val next = today.prayers.firstOrNull { it.name.isObligatory && it.timeEpochMillis > now.timeInMillis }
            ?: tomorrow.prayers.first { it.name == PrayerName.FAJR }
        scheduleNextPrayer(context, next, today.hijriDisplay, use24Hour = true)
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return false
            return am.canScheduleExactAlarms()
        }
        return true
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerKey = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: PrayerName.DHUHR.name
        val prayerName = PrayerName.entries.firstOrNull { it.name == prayerKey } ?: PrayerName.DHUHR
        val prayerTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME).orEmpty()
        val hijri = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_HIJRI_DATE)
            ?: PrayerTimeCalculator.formatHijriDate(Calendar.getInstance())

        PrayerAlarmScheduler.ensureNotificationChannel(context)
        AzanEventBus.emit(
            AzanTriggerEvent(
                prayerName = prayerName,
                prayerTimeText = prayerTime,
                hijriDisplay = hijri,
                isPreview = false
            )
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, prayerName.name)
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME, prayerTime)
            putExtra(PrayerAlarmScheduler.EXTRA_HIJRI_DATE, hijri)
        }
        val pi = PendingIntent.getActivity(
            context,
            prayerName.notificationId + 200,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PrayerAlarmScheduler.CHANNEL_AZAN_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("حان الآن وقت صلاة ${prayerName.arabicName}")
            .setContentText("$prayerTime · $hijri")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val nm = context.getSystemService(NotificationManager::class.java)
        try {
            nm?.notify(prayerName.notificationId, notification)
        } catch (_: SecurityException) {
            // Notification permission not granted on Android 13+
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            PrayerAlarmScheduler.scheduleUpcomingFromCurrentSettings(context)
        }
    }
}
