package de.grokbotgames.kachel.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class TileKind {
    APP,
    LIVE,
}

@Serializable
data class TileSize(
    val w: Int,
    val h: Int,
) {
    val label: String get() = "${w}×${h}"

    companion object {
        val S1x1 = TileSize(1, 1)
        val S2x1 = TileSize(2, 1)
        val S2x2 = TileSize(2, 2)
        val S2x3 = TileSize(2, 3)
        val S4x2 = TileSize(4, 2)
        val S4x4 = TileSize(4, 4)
        val S6x2 = TileSize(6, 2)
        val S6x3 = TileSize(6, 3)

        val ALL: List<TileSize> = listOf(S1x1, S2x1, S2x2, S2x3, S4x2, S4x4, S6x2, S6x3)

        fun of(w: Int, h: Int): TileSize =
            ALL.firstOrNull { it.w == w && it.h == h } ?: TileSize(w, h)
    }
}

@Serializable
data class Tile(
    val id: String,
    val kind: TileKind,
    val packageName: String? = null,
    val activityName: String? = null,
    val liveId: String? = null,
    val width: Int = 2,
    val height: Int = 2,
    val col: Int = 0,
    val row: Int = 0,
    val colorArgb: Long? = null,
    val useAppColor: Boolean = true,
    val alpha: Float = 0.78f,
    val showLabel: Boolean = true,
    val customLabel: String? = null,
    val liveConfig: String? = null,
) {
    val size: TileSize get() = TileSize.of(width, height)
}

@Serializable
data class TilePage(
    val id: String,
    val name: String,
    val tiles: List<Tile> = emptyList(),
)

@Serializable
data class LauncherLayout(
    val version: Int = 1,
    val pages: List<TilePage> = emptyList(),
)

@Serializable
data class BackupFile(
    val version: Int = 1,
    val exportedAtEpochMs: Long = 0L,
    val settings: LauncherSettingsSnapshot? = null,
    val layout: LauncherLayout,
)

@Serializable
data class LauncherSettingsSnapshot(
    val columnCount: Int = 6,
    val accentArgb: Long = DEFAULT_ACCENT,
    val defaultTileAlpha: Float = 0.78f,
    val wallpaperMode: String = "SYSTEM",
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
)

const val DEFAULT_ACCENT: Long = 0xFF00ABA9

fun newId(): String = UUID.randomUUID().toString()

fun defaultLayout(): LauncherLayout {
    val clock = Tile(
        id = newId(),
        kind = TileKind.LIVE,
        liveId = "clock",
        width = 6,
        height = 2,
        col = 0,
        row = 0,
        colorArgb = 0xFF00ABA9,
        useAppColor = false,
        alpha = 0.82f,
        showLabel = false,
    )
    val battery = Tile(
        id = newId(),
        kind = TileKind.LIVE,
        liveId = "battery",
        width = 2,
        height = 2,
        col = 0,
        row = 2,
        colorArgb = 0xFF2D7D9A,
        useAppColor = false,
        alpha = 0.82f,
        showLabel = true,
        customLabel = "Akku",
    )
    return LauncherLayout(
        version = 1,
        pages = listOf(TilePage(id = newId(), name = "Start", tiles = listOf(clock, battery))),
    )
}
