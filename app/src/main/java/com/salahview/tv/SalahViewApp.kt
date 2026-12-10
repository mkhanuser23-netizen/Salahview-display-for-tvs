package com.salahview.tv

import android.app.Application
import com.salahview.tv.admin.AdminServerController
import com.salahview.tv.audio.PrayerAudioPlayer
import com.salahview.tv.data.BackgroundRepository
import com.salahview.tv.data.ContentRepository
import com.salahview.tv.data.SettingsRepository
import com.salahview.tv.data.WeatherService
import com.salahview.tv.demo.DemoController
import com.salahview.tv.update.UpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Process-wide singletons. Kept deliberately small and explicit (no DI framework). */
class SalahViewApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings = SettingsRepository(app, appScope)
    val content = ContentRepository(app)
    val demo = DemoController()
    val weather = WeatherService(app, settings.settings, demo.state, appScope)
    val audio = PrayerAudioPlayer(app)
    val khutbah = com.salahview.tv.audio.KhutbahPlayer(app, appScope)
    val speaker = com.salahview.tv.audio.PrayerSpeaker(app)
    val backgrounds = BackgroundRepository(app)
    val admin = AdminServerController(app, settings, backgrounds, appScope)
    val updates = UpdateManager(app, settings.settings, weather.isOnline, appScope)
}
