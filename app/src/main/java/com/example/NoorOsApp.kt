package com.example

import android.app.Application
import com.example.data.NoorRepository
import com.example.data.local.NoorDatabase
import com.example.data.prefs.NoorPreferencesRepository
import com.example.launcher.InstalledAppsRepository
import com.example.prayer.PrayerAlarmScheduler
import com.example.system.SystemTelemetryProvider

class NoorOsApp : Application() {

    lateinit var repository: NoorRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = NoorDatabase.getInstance(this)
        val prefs = NoorPreferencesRepository(this)
        val appsRepo = InstalledAppsRepository(this)
        val telemetry = SystemTelemetryProvider(this)
        telemetry.startLiveObservers()
        repository = NoorRepository(
            context = this,
            database = database,
            prefs = prefs,
            appsRepo = appsRepo,
            telemetry = telemetry
        )
        PrayerAlarmScheduler.ensureNotificationChannel(this)
    }
}
