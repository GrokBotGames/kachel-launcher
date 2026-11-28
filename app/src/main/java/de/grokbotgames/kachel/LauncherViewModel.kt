package de.grokbotgames.kachel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import de.grokbotgames.kachel.apps.AppInfo
import de.grokbotgames.kachel.apps.InstalledAppsRepository
import de.grokbotgames.kachel.data.BackupFile
import de.grokbotgames.kachel.data.LauncherLayout
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileKind
import de.grokbotgames.kachel.data.TilePage
import de.grokbotgames.kachel.data.TileSize
import de.grokbotgames.kachel.data.WallpaperMode
import de.grokbotgames.kachel.data.PinRules
import de.grokbotgames.kachel.data.newId
import de.grokbotgames.kachel.grid.GridPacker
import de.grokbotgames.kachel.live.GrokLauncher
import de.grokbotgames.kachel.live.LiveTileRegistry
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as KachelApplication).container

    val layout: StateFlow<LauncherLayout> = container.layout.layout

    val settings: StateFlow<LauncherSettings> = container.settings.settings.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        LauncherSettings(),
    )

    val apps: StateFlow<List<AppInfo>> = container.apps.apps

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun isDefaultHome(): Boolean {
        val ctx = getApplication<Application>()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val res = ctx.packageManager.resolveActivity(intent, 0)
        val pkg = res?.activityInfo?.packageName ?: return false
        return pkg == ctx.packageName
    }

    fun openHomeSettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }

    fun launch(app: AppInfo) = container.apps.launch(app)

    fun launchTile(tile: Tile) {
        if (tile.kind == TileKind.APP) {
            container.apps.launch(tile.packageName ?: return, tile.activityName)
            return
        }
        if (tile.liveId == "grok") {
            GrokLauncher.open(getApplication(), settings.value.grokUseSystemAssistant)
        }
    }

    fun openAppInfo(packageName: String) = container.apps.openAppInfo(packageName)

    fun findApp(packageName: String?, activityName: String?): AppInfo? {
        if (packageName == null) return null
        return container.apps.find(packageName, activityName)
    }

    fun pinApp(app: AppInfo, pageId: String, size: TileSize = TileSize.S2x2) {
        if (!settings.value.featurePinFromList) return
        if (PinRules.hasApp(layout.value, pageId, app.packageName, app.activityName)) {
            _messages.tryEmit("Diese App ist auf dieser Seite schon angeheftet.")
            return
        }
        viewModelScope.launch {
            val s = settings.value
            container.layout.update { current ->
                current.updatePage(pageId) { page ->
                    if (PinRules.hasApp(page, app.packageName, app.activityName)) return@updatePage page
                    val tile = Tile(
                        id = newId(),
                        kind = TileKind.APP,
                        packageName = app.packageName,
                        activityName = app.activityName,
                        width = size.w,
                        height = size.h,
                        useAppColor = s.useAppColor,
                        alpha = s.defaultTileAlpha,
                        showLabel = s.showLabelsDefault,
                    )
                    page.copy(tiles = GridPacker.place(page.tiles, tile, s.columnCount))
                }
            }
        }
    }

    fun addLiveTile(pageId: String, liveId: String, size: TileSize? = null, liveConfig: String? = null) {
        val provider = LiveTileRegistry.get(liveId) ?: return
        if (!LiveTileRegistry.isEnabled(liveId, settings.value)) return
        if (PinRules.hasLive(layout.value, pageId, liveId)) {
            _messages.tryEmit("Diese Live-Kachel ist auf dieser Seite schon vorhanden.")
            return
        }
        val sz = size ?: provider.spec.defaultSize
        viewModelScope.launch {
            val s = settings.value
            container.layout.update { current ->
                current.updatePage(pageId) { page ->
                    if (PinRules.hasLive(page, liveId)) return@updatePage page
                    val tile = Tile(
                        id = newId(),
                        kind = TileKind.LIVE,
                        liveId = liveId,
                        width = sz.w,
                        height = sz.h,
                        colorArgb = if (liveId == "grok") 0xFF1A1A1AL else s.accentArgb,
                        useAppColor = false,
                        alpha = if (liveId == "grok") 0.92f else s.defaultTileAlpha,
                        showLabel = liveId != "clock" && liveId != "grok",
                        customLabel = provider.spec.name,
                        liveConfig = liveConfig,
                    )
                    page.copy(tiles = GridPacker.place(page.tiles, tile, s.columnCount))
                }
            }
        }
    }

    fun unpin(pageId: String, tileId: String) {
        viewModelScope.launch {
            val compact = settings.value.autoCompact
            val columns = settings.value.columnCount
            container.layout.update { current ->
                current.updatePage(pageId) { page ->
                    val next = page.tiles.filter { it.id != tileId }
                    page.copy(tiles = if (compact) GridPacker.compact(next, columns) else next)
                }
            }
        }
    }

    fun updateTile(pageId: String, tile: Tile, reflow: Boolean = false) {
        viewModelScope.launch {
            val columns = settings.value.columnCount
            container.layout.update { current ->
                current.updatePage(pageId) { page ->
                    val others = page.tiles.filter { it.id != tile.id }
                    val placed = if (reflow) {
                        GridPacker.place(others, tile, columns, tile.col, tile.row).firstOrNull { it.id == tile.id }
                            ?: GridPacker.place(others, tile, columns).firstOrNull { it.id == tile.id }
                            ?: tile
                    } else {
                        tile
                    }
                    // If we didn't use place() for the whole list:
                    val list = if (reflow) GridPacker.place(others, placed, columns, placed.col, placed.row) else others + placed
                    page.copy(tiles = list)
                }
            }
        }
    }

    fun resizeTile(pageId: String, tileId: String, size: TileSize) {
        viewModelScope.launch {
            val columns = settings.value.columnCount
            container.layout.update { current ->
                current.updatePage(pageId) { page ->
                    val tile = page.tiles.firstOrNull { it.id == tileId } ?: return@updatePage page
                    val resized = tile.copy(width = size.w, height = size.h)
                    page.copy(tiles = GridPacker.place(page.tiles, resized, columns, tile.col, tile.row))
                }
            }
        }
    }

    fun moveTile(pageId: String, tileId: String, col: Int, row: Int) {
        viewModelScope.launch {
            val columns = settings.value.columnCount
            container.layout.update { current ->
                current.updatePage(pageId) { page ->
                    val tile = page.tiles.firstOrNull { it.id == tileId } ?: return@updatePage page
                    page.copy(tiles = GridPacker.place(page.tiles, tile, columns, col, row))
                }
            }
        }
    }

    fun compactPage(pageId: String) {
        viewModelScope.launch {
            val columns = settings.value.columnCount
            container.layout.update { current ->
                current.updatePage(pageId) { page ->
                    page.copy(tiles = GridPacker.compact(page.tiles, columns))
                }
            }
        }
    }

    fun addPage(name: String = "Seite") {
        if (!settings.value.featureMultiPages) return
        viewModelScope.launch {
            container.layout.update { current ->
                val n = current.pages.size + 1
                current.copy(pages = current.pages + TilePage(id = newId(), name = "$name $n"))
            }
        }
    }

    fun removePage(pageId: String) {
        viewModelScope.launch {
            container.layout.update { current ->
                if (current.pages.size <= 1) current
                else current.copy(pages = current.pages.filter { it.id != pageId })
            }
        }
    }

    fun renamePage(pageId: String, name: String) {
        viewModelScope.launch {
            container.layout.update { current ->
                current.updatePage(pageId) { it.copy(name = name.ifBlank { it.name }) }
            }
        }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { container.settings.update(transform) }
    }

    fun setCustomWallpaper(uri: Uri?) {
        viewModelScope.launch {
            container.settings.update {
                if (uri == null) {
                    it.copy(wallpaperMode = WallpaperMode.SYSTEM, customWallpaperUri = null)
                } else {
                    it.copy(wallpaperMode = WallpaperMode.CUSTOM, customWallpaperUri = uri.toString())
                }
            }
        }
    }

    fun exportBackup(): String {
        val backup = BackupFile(
            version = 1,
            exportedAtEpochMs = System.currentTimeMillis(),
            settings = settings.value.toSnapshot(),
            layout = layout.value,
        )
        return container.layout.encodeBackup(backup)
    }

    fun importBackup(text: String): Result<Unit> = runCatching {
        val trimmed = text.trim()
        if ("\"layout\"" in trimmed) {
            val backup = container.layout.decodeBackup(trimmed)
            viewModelScope.launch {
                container.layout.replace(backup.layout)
                backup.settings?.let { container.settings.replace(it) }
            }
        } else {
            val parsed = container.layout.decodeLayout(trimmed)
            viewModelScope.launch { container.layout.replace(parsed) }
        }
    }

    suspend fun load() {
        container.layout.load()
        container.apps.reload()
    }

    companion object {
        fun factory(app: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LauncherViewModel(app) as T
                }
            }
    }
}

private fun LauncherLayout.updatePage(pageId: String, transform: (TilePage) -> TilePage): LauncherLayout =
    copy(pages = pages.map { if (it.id == pageId) transform(it) else it })
