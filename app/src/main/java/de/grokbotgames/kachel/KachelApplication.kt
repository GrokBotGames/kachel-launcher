package de.grokbotgames.kachel

import android.app.Application
import de.grokbotgames.kachel.apps.InstalledAppsRepository
import de.grokbotgames.kachel.data.LayoutRepository
import de.grokbotgames.kachel.data.SettingsRepository
import de.grokbotgames.kachel.live.BatteryLiveTile
import de.grokbotgames.kachel.live.CalendarLiveTile
import de.grokbotgames.kachel.live.ClockLiveTile
import de.grokbotgames.kachel.live.GrokLiveTile
import de.grokbotgames.kachel.live.LiveTileRegistry
import de.grokbotgames.kachel.live.PhotosLiveTile

class KachelApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        registerLiveTiles()
        container = AppContainer(this)
        container.apps.start()
    }

    companion object {
        fun registerLiveTiles() {
            if (LiveTileRegistry.all().isNotEmpty()) return
            LiveTileRegistry.register(ClockLiveTile())
            LiveTileRegistry.register(PhotosLiveTile())
            LiveTileRegistry.register(BatteryLiveTile())
            LiveTileRegistry.register(CalendarLiveTile())
            LiveTileRegistry.register(GrokLiveTile())
        }
    }
}

class AppContainer(app: Application) {
    val layout = LayoutRepository(app)
    val settings = SettingsRepository(app)
    val apps = InstalledAppsRepository(app)
}
