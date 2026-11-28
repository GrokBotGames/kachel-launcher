package de.grokbotgames.kachel.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    val settings: Flow<LauncherSettings> = context.settingsDataStore.data.map { it.toSettings() }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs.toSettings()
            prefs.write(transform(current))
        }
    }

    suspend fun replace(snapshot: LauncherSettingsSnapshot) {
        context.settingsDataStore.edit { it.write(LauncherSettings.fromSnapshot(snapshot)) }
    }

    private fun Preferences.toSettings(): LauncherSettings = LauncherSettings(
        columnCount = (this[KEY_COLUMNS] ?: 6).coerceIn(4, 8),
        accentArgb = this[KEY_ACCENT] ?: DEFAULT_ACCENT,
        defaultTileAlpha = this[KEY_ALPHA] ?: 0.78f,
        wallpaperMode = runCatching {
            WallpaperMode.valueOf(this[KEY_WALLPAPER_MODE] ?: WallpaperMode.SYSTEM.name)
        }.getOrDefault(WallpaperMode.SYSTEM),
        customWallpaperUri = this[KEY_WALLPAPER_URI],
        scrimEnabled = this[KEY_SCRIM] ?: true,
        scrimAlpha = this[KEY_SCRIM_ALPHA] ?: 0.25f,
        showLabelsDefault = this[KEY_LABELS] ?: true,
        hapticEnabled = this[KEY_HAPTIC] ?: true,
        autoCompact = this[KEY_COMPACT] ?: true,
        useAppColor = this[KEY_APP_COLOR] ?: true,
        featureClock = this[KEY_F_CLOCK] ?: true,
        featurePhotos = this[KEY_F_PHOTOS] ?: true,
        featureBattery = this[KEY_F_BATTERY] ?: true,
        featureCalendar = this[KEY_F_CALENDAR] ?: true,
        featureGrok = this[KEY_F_GROK] ?: true,
        grokUseSystemAssistant = this[KEY_GROK_ASSIST] ?: false,
        featureSearch = this[KEY_F_SEARCH] ?: true,
        featureLetterJump = this[KEY_F_JUMP] ?: true,
        featureMultiPages = this[KEY_F_PAGES] ?: true,
        featurePinFromList = this[KEY_F_PIN] ?: true,
    )

    private fun androidx.datastore.preferences.core.MutablePreferences.write(s: LauncherSettings) {
        this[KEY_COLUMNS] = s.columnCount
        this[KEY_ACCENT] = s.accentArgb
        this[KEY_ALPHA] = s.defaultTileAlpha
        this[KEY_WALLPAPER_MODE] = s.wallpaperMode.name
        if (s.customWallpaperUri != null) this[KEY_WALLPAPER_URI] = s.customWallpaperUri else remove(KEY_WALLPAPER_URI)
        this[KEY_SCRIM] = s.scrimEnabled
        this[KEY_SCRIM_ALPHA] = s.scrimAlpha
        this[KEY_LABELS] = s.showLabelsDefault
        this[KEY_HAPTIC] = s.hapticEnabled
        this[KEY_COMPACT] = s.autoCompact
        this[KEY_APP_COLOR] = s.useAppColor
        this[KEY_F_CLOCK] = s.featureClock
        this[KEY_F_PHOTOS] = s.featurePhotos
        this[KEY_F_BATTERY] = s.featureBattery
        this[KEY_F_CALENDAR] = s.featureCalendar
        this[KEY_F_GROK] = s.featureGrok
        this[KEY_GROK_ASSIST] = s.grokUseSystemAssistant
        this[KEY_F_SEARCH] = s.featureSearch
        this[KEY_F_JUMP] = s.featureLetterJump
        this[KEY_F_PAGES] = s.featureMultiPages
        this[KEY_F_PIN] = s.featurePinFromList
    }

    private companion object {
        val KEY_COLUMNS = intPreferencesKey("columns")
        val KEY_ACCENT = longPreferencesKey("accent")
        val KEY_ALPHA = floatPreferencesKey("alpha")
        val KEY_WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val KEY_WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val KEY_SCRIM = booleanPreferencesKey("scrim")
        val KEY_SCRIM_ALPHA = floatPreferencesKey("scrim_alpha")
        val KEY_LABELS = booleanPreferencesKey("labels")
        val KEY_HAPTIC = booleanPreferencesKey("haptic")
        val KEY_COMPACT = booleanPreferencesKey("compact")
        val KEY_APP_COLOR = booleanPreferencesKey("app_color")
        val KEY_F_CLOCK = booleanPreferencesKey("f_clock")
        val KEY_F_PHOTOS = booleanPreferencesKey("f_photos")
        val KEY_F_BATTERY = booleanPreferencesKey("f_battery")
        val KEY_F_CALENDAR = booleanPreferencesKey("f_calendar")
        val KEY_F_GROK = booleanPreferencesKey("f_grok")
        val KEY_GROK_ASSIST = booleanPreferencesKey("grok_assist")
        val KEY_F_SEARCH = booleanPreferencesKey("f_search")
        val KEY_F_JUMP = booleanPreferencesKey("f_jump")
        val KEY_F_PAGES = booleanPreferencesKey("f_pages")
        val KEY_F_PIN = booleanPreferencesKey("f_pin")
    }
}
