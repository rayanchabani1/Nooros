package com.example.radio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuranStation(
    val id: String,
    val arabicName: String,
    val subtitle: String,
    val streamUrl: String
)

object QuranRadioStations {
    val stations: List<QuranStation> = listOf(
        QuranStation(
            id = "makkah_quran",
            arabicName = "إذاعة القرآن الكريم · مكة",
            subtitle = "بث مباشر على مدار الساعة",
            streamUrl = "https://stream.radiojar.com/0tpy1h0kxtzuv"
        ),
        QuranStation(
            id = "cairo_quran",
            arabicName = "إذاعة القرآن الكريم · القاهرة",
            subtitle = "تلاوات وبرامج دينية مباشرة",
            streamUrl = "https://n0e.radiojar.com/8s5u5tpdtwzuv"
        ),
        QuranStation(
            id = "maher_radio",
            arabicName = "إذاعة الشيخ ماهر المعيقلي",
            subtitle = "تلاوة متصلة هادئة",
            streamUrl = "https://backup.qurango.net/radio/maher"
        ),
        QuranStation(
            id = "afasy_radio",
            arabicName = "إذاعة الشيخ مشاري العفاسي",
            subtitle = "تلاوات مرتلة نقية",
            streamUrl = "https://backup.qurango.net/radio/mishary_alafasi"
        ),
        QuranStation(
            id = "abdulbasit_radio",
            arabicName = "إذاعة الشيخ عبدالباسط عبدالصمد",
            subtitle = "مجود · تسجيلات مختارة",
            streamUrl = "https://backup.qurango.net/radio/abdulbasit_abdulsamad_mojawwad"
        )
    )

    fun byId(id: String?): QuranStation =
        stations.firstOrNull { it.id == id } ?: stations.first()
}

enum class RadioPlaybackStatus {
    STOPPED,
    BUFFERING,
    PLAYING,
    ERROR
}

data class QuranRadioState(
    val status: RadioPlaybackStatus = RadioPlaybackStatus.STOPPED,
    val station: QuranStation = QuranRadioStations.stations.first(),
    val errorMessage: String? = null
)

object QuranRadioStateHolder {
    private val _state = MutableStateFlow(QuranRadioState())
    val state: StateFlow<QuranRadioState> = _state.asStateFlow()

    internal fun updateState(transform: (QuranRadioState) -> QuranRadioState) {
        _state.update(transform)
    }

    fun selectStation(stationId: String) {
        val station = QuranRadioStations.byId(stationId)
        _state.update { it.copy(station = station, errorMessage = null) }
    }
}

class QuranRadioService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var retryJob: Job? = null
    private var retryCount = 0
    private var currentStation: QuranStation = QuranRadioStations.stations.first()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val stationId = intent.getStringExtra(EXTRA_STATION_ID)
                currentStation = QuranRadioStations.byId(stationId)
                retryCount = 0
                startForeground(NOTIFICATION_ID, buildNotification(currentStation.arabicName, "جاري الاتصال بالبث…"))
                startStream(currentStation)
            }
            ACTION_STOP -> {
                stopStream()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startStream(station: QuranStation) {
        retryJob?.cancel()
        releasePlayer()

        QuranRadioStateHolder.updateState {
            it.copy(
                status = RadioPlaybackStatus.BUFFERING,
                station = station,
                errorMessage = null
            )
        }

        val player = MediaPlayer().apply {
            setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnPreparedListener { mp ->
                retryCount = 0
                mp.start()
                QuranRadioStateHolder.updateState {
                    it.copy(status = RadioPlaybackStatus.PLAYING, station = station, errorMessage = null)
                }
                updateNotification(station.arabicName, "بث مباشر نشط")
            }
            setOnErrorListener { _, _, _ ->
                scheduleRetry(station)
                true
            }
            setOnCompletionListener {
                scheduleRetry(station)
            }
        }

        mediaPlayer = player
        try {
            player.setDataSource(station.streamUrl)
            player.prepareAsync()
        } catch (_: Exception) {
            scheduleRetry(station)
        }
    }

    private fun scheduleRetry(station: QuranStation) {
        releasePlayer()
        if (retryCount < 2) {
            retryCount += 1
            QuranRadioStateHolder.updateState {
                it.copy(
                    status = RadioPlaybackStatus.BUFFERING,
                    station = station,
                    errorMessage = "إعادة الاتصال ($retryCount/2)…"
                )
            }
            retryJob = scope.launch {
                delay(2_200L)
                startStream(station)
            }
        } else {
            QuranRadioStateHolder.updateState {
                it.copy(
                    status = RadioPlaybackStatus.ERROR,
                    station = station,
                    errorMessage = "تعذر الاتصال بالبث. تحقق من الإنترنت وحاول مجدداً."
                )
            }
            updateNotification(station.arabicName, "توقف البث مؤقتاً")
            stopForeground(STOP_FOREGROUND_DETACH)
        }
    }

    private fun stopStream() {
        retryJob?.cancel()
        releasePlayer()
        QuranRadioStateHolder.updateState {
            it.copy(status = RadioPlaybackStatus.STOPPED, errorMessage = null)
        }
    }

    private fun releasePlayer() {
        try {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        } catch (_: Exception) {
            // Safe cleanup
        } finally {
            mediaPlayer = null
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.channel_radio_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "التحكم في بث إذاعة القرآن الكريم"
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun updateNotification(title: String, text: String) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        try {
            nm.notify(NOTIFICATION_ID, buildNotification(title, text))
        } catch (_: SecurityException) {
            // Notification permission may be denied
        }
    }

    private fun buildNotification(title: String, subtitle: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            201,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, QuranRadioService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            202,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(android.R.drawable.ic_media_pause, "إيقاف", stopPi)
            .build()
    }

    override fun onDestroy() {
        stopStream()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.aistudio.nooros.kqzmxp.RADIO_PLAY"
        const val ACTION_STOP = "com.aistudio.nooros.kqzmxp.RADIO_STOP"
        const val EXTRA_STATION_ID = "extra_station_id"
        private const val CHANNEL_ID = "noor_quran_radio_channel"
        private const val NOTIFICATION_ID = 2001

        fun play(context: Context, stationId: String) {
            val intent = Intent(context, QuranRadioService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_STATION_ID, stationId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, QuranRadioService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
