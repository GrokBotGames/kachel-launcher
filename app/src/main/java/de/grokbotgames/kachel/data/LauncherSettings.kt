package de.grokbotgames.kachel.data

enum class WallpaperMode {
    SYSTEM,
    CUSTOM,
}

data class LauncherSettings(
    val columnCount: Int = 6,
    val accentArgb: Long = DEFAULT_ACCENT,
    val defaultTileAlpha: Float = 0.78f,
    val wallpaperMode: WallpaperMode = WallpaperMode.SYSTEM,
    val customWallpaperUri: String? = null,
    val scrimEnabled: Boolean = true,
    val scrimAlpha: Float = 0.25f,
    val showLabelsDefault: Boolean = true,
    val hapticEnabled: Boolean = true,
    val autoCompact: Boolean = true,
    val useAppColor: Boolean = true,
    val featureClock: Boolean = true,
    val featurePhotos: Boolean = true,
    val featureBattery: Boolean = true,
    val featureCalendar: Boolean = true,
    val featureGrok: Boolean = true,
    val grokUseSystemAssistant: Boolean = false,
    val featureSearch: Boolean = true,
    val featureLetterJump: Boolean = true,
    val featureMultiPages: Boolean = true,
    val featurePinFromList: Boolean = true,
) {
    fun toSnapshot(): LauncherSettingsSnapshot = LauncherSettingsSnapshot(
        columnCount = columnCount,
        accentArgb = accentArgb,
        defaultTileAlpha = defaultTileAlpha,
        wallpaperMode = wallpaperMode.name,
        customWallpaperUri = customWallpaperUri,
        scrimEnabled = scrimEnabled,
        scrimAlpha = scrimAlpha,
        showLabelsDefault = showLabelsDefault,
        hapticEnabled = hapticEnabled,
        autoCompact = autoCompact,
        useAppColor = useAppColor,
        featureClock = featureClock,
        featurePhotos = featurePhotos,
        featureBattery = featureBattery,
        featureCalendar = featureCalendar,
        featureGrok = featureGrok,
        grokUseSystemAssistant = grokUseSystemAssistant,
        featureSearch = featureSearch,
        featureLetterJump = featureLetterJump,
        featureMultiPages = featureMultiPages,
        featurePinFromList = featurePinFromList,
    )

    companion object {
        fun fromSnapshot(s: LauncherSettingsSnapshot): LauncherSettings = LauncherSettings(
            columnCount = s.columnCount.coerceIn(4, 8),
            accentArgb = s.accentArgb,
            defaultTileAlpha = s.defaultTileAlpha.coerceIn(0.3f, 1f),
            wallpaperMode = runCatching { WallpaperMode.valueOf(s.wallpaperMode) }.getOrDefault(WallpaperMode.SYSTEM),
            customWallpaperUri = s.customWallpaperUri,
            scrimEnabled = s.scrimEnabled,
            scrimAlpha = s.scrimAlpha.coerceIn(0f, 0.7f),
            showLabelsDefault = s.showLabelsDefault,
            hapticEnabled = s.hapticEnabled,
            autoCompact = s.autoCompact,
            useAppColor = s.useAppColor,
            featureClock = s.featureClock,
            featurePhotos = s.featurePhotos,
            featureBattery = s.featureBattery,
            featureCalendar = s.featureCalendar,
            featureGrok = s.featureGrok,
            grokUseSystemAssistant = s.grokUseSystemAssistant,
            featureSearch = s.featureSearch,
            featureLetterJump = s.featureLetterJump,
            featureMultiPages = s.featureMultiPages,
            featurePinFromList = s.featurePinFromList,
        )
    }
}

object AccentPalette {
    val colors: List<Pair<String, Long>> = listOf(
        "Türkis" to 0xFF00ABA9,
        "Kobalt" to 0xFF0050EF,
        "Magenta" to 0xFFD80073,
        "Violett" to 0xFFA200FF,
        "Limette" to 0xFFA4C400,
        "Grün" to 0xFF60A917,
        "Orange" to 0xFFFA6800,
        "Rot" to 0xFFE51400,
        "Pink" to 0xFFF472D0,
        "Braun" to 0xFF825A2C,
        "Indigo" to 0xFF6A00FF,
        "Amber" to 0xFFF0A30A,
        "Smaragd" to 0xFF008A00,
        "Stahl" to 0xFF647687,
        "Mauve" to 0xFF76608A,
        "Cyan" to 0xFF1BA1E2,
        "Dunkelblau" to 0xFF2D7D9A,
        "Karmin" to 0xFFA50040,
    )
}
