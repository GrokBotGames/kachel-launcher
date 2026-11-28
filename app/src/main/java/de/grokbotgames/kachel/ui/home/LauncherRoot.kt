package de.grokbotgames.kachel.ui.home

import android.Manifest
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.grokbotgames.kachel.LauncherViewModel
import de.grokbotgames.kachel.apps.AppInfo
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TilePage
import de.grokbotgames.kachel.live.CalendarLiveTile
import de.grokbotgames.kachel.live.PhotosConfig
import de.grokbotgames.kachel.live.PhotosLiveTile
import de.grokbotgames.kachel.ui.applist.AppListScreen
import de.grokbotgames.kachel.ui.settings.SettingsScreen
import de.grokbotgames.kachel.util.vibrateTick
import kotlinx.coroutines.launch

enum class Overlay {
    None, Settings, TileMenu, EmptyMenu, AddLive, PinMenu
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherRoot(vm: LauncherViewModel) {
    val layout by vm.layout.collectAsState()
    val settings by vm.settings.collectAsState()
    val apps by vm.apps.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var overlay by remember { mutableStateOf(Overlay.None) }
    var menuTile by remember { mutableStateOf<Tile?>(null) }
    var menuPageId by remember { mutableStateOf<String?>(null) }
    var pinApp by remember { mutableStateOf<AppInfo?>(null) }
    var pendingPhotosTile by remember { mutableStateOf<Pair<String, String>?>(null) } // pageId, tileId or "new"
    var pendingCalendarPage by remember { mutableStateOf<String?>(null) }
    var lastTilePageIndex by remember { mutableStateOf(0) }
    var editMode by remember { mutableStateOf(false) }
    var stayOnPageKey by remember { mutableStateOf<String?>(null) }

    val pages = layout.pages
    val showExtraPages = settings.featureMultiPages
    // Datenseiten: pages[0] ist die Hauptseite. Anzeige von links nach rechts:
    // weitere Seiten (rechts wischen) · Hauptseite · App-Liste (links wischen).
    val visiblePages = if (showExtraPages) pages else pages.take(1)
    val displayPages: List<TilePage> = if (visiblePages.isEmpty()) {
        emptyList()
    } else {
        visiblePages.drop(1).asReversed() + visiblePages.first()
    }
    val homePagerIndex = (displayPages.size - 1).coerceAtLeast(0)
    val appListIndex = displayPages.size
    val pageCount = displayPages.size + 1
    val pagerState = rememberPagerState(initialPage = homePagerIndex, pageCount = { pageCount })
    val appListKey = "__applist__"

    fun keyForPagerIndex(index: Int): String? =
        if (index == appListIndex) appListKey else displayPages.getOrNull(index)?.id

    fun indexForPageKey(key: String?): Int {
        if (key == null) return homePagerIndex
        if (key == appListKey) return appListIndex
        val found = displayPages.indexOfFirst { it.id == key }
        return if (found >= 0) found else homePagerIndex
    }

    LaunchedEffect(pagerState.settledPage) {
        stayOnPageKey = keyForPagerIndex(pagerState.settledPage)
        val idx = pagerState.settledPage
        if (idx in displayPages.indices) {
            val page = displayPages[idx]
            lastTilePageIndex = visiblePages.indexOfFirst { it.id == page.id }.coerceAtLeast(0)
        }
    }

    // Nach „Neue Seite“ die sichtbare Seite behalten (Indizes verschieben sich nach links).
    LaunchedEffect(displayPages.map { it.id }, appListIndex) {
        val target = indexForPageKey(stayOnPageKey)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val currentPage: TilePage? = when {
        pagerState.currentPage in displayPages.indices -> displayPages[pagerState.currentPage]
        else -> visiblePages.getOrNull(lastTilePageIndex) ?: visiblePages.firstOrNull()
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(30),
    ) { uris ->
        val pending = pendingPhotosTile
        pendingPhotosTile = null
        if (pending == null || uris.isEmpty()) return@rememberLauncherForActivityResult
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        val config = PhotosLiveTile.encodeConfig(PhotosConfig(uris = uris.map { it.toString() }))
        if (pending.second == "new") {
            vm.addLiveTile(pending.first, "photos", liveConfig = config)
        } else {
            val page = layout.pages.firstOrNull { it.id == pending.first } ?: return@rememberLauncherForActivityResult
            val tile = page.tiles.firstOrNull { it.id == pending.second } ?: return@rememberLauncherForActivityResult
            vm.updateTile(pending.first, tile.copy(liveConfig = config))
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val pending = pendingPhotosTile
        pendingPhotosTile = null
        if (pending == null || uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val config = PhotosLiveTile.encodeConfig(PhotosConfig(treeUri = uri.toString()))
        if (pending.second == "new") {
            vm.addLiveTile(pending.first, "photos", liveConfig = config)
        } else {
            val page = layout.pages.firstOrNull { it.id == pending.first } ?: return@rememberLauncherForActivityResult
            val tile = page.tiles.firstOrNull { it.id == pending.second } ?: return@rememberLauncherForActivityResult
            vm.updateTile(pending.first, tile.copy(liveConfig = config))
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            vm.setCustomWallpaper(uri)
        }
    }

    val calendarPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val pageId = pendingCalendarPage
        pendingCalendarPage = null
        if (granted && pageId != null) {
            vm.addLiveTile(pageId, "calendar")
        } else if (!granted) {
            Toast.makeText(context, "Ohne Kalender-Zugriff kann die Kachel keine Termine anzeigen.", Toast.LENGTH_SHORT).show()
        }
    }

    fun haptic() {
        if (settings.hapticEnabled) context.vibrateTick()
    }

    fun goHome() {
        scope.launch { pagerState.animateScrollToPage(homePagerIndex) }
    }

    BackHandler(enabled = true) {
        when {
            overlay != Overlay.None -> {
                overlay = Overlay.None
                menuTile = null
                pinApp = null
            }
            editMode -> editMode = false
            pagerState.currentPage != homePagerIndex -> goHome()
            // Sonst schluckt der Launcher die Zurück-Taste und schließt sich nicht.
        }
    }

    Box(Modifier.fillMaxSize()) {
        WallpaperLayer(settings)

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = overlay == Overlay.None,
            beyondViewportPageCount = 1,
        ) { index ->
            if (index == appListIndex) {
                AppListScreen(
                    apps = apps,
                    settings = settings,
                    onLaunch = { vm.launch(it) },
                    onLongPress = { app ->
                        haptic()
                        if (settings.featurePinFromList) {
                            pinApp = app
                            overlay = Overlay.PinMenu
                        }
                    },
                    onOpenSettings = { overlay = Overlay.Settings },
                )
            } else {
                val page = displayPages.getOrNull(index)
                if (page != null) {
                    TileGridPage(
                        page = page,
                        settings = settings,
                        apps = apps,
                        editMode = editMode,
                        onLaunch = { tile -> vm.launchTile(tile) },
                        onLongPressTile = { tile ->
                            haptic()
                            menuTile = tile
                            menuPageId = page.id
                            overlay = Overlay.TileMenu
                        },
                        onLongPressEmpty = {
                            haptic()
                            menuPageId = page.id
                            overlay = Overlay.EmptyMenu
                        },
                        onMoveTile = { tile, col, row ->
                            vm.moveTile(page.id, tile.id, col, row)
                        },
                    )
                }
            }
        }

        if (overlay != Overlay.Settings) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                displayPages.forEachIndexed { i, _ ->
                    Box(
                        Modifier
                            .size(if (pagerState.currentPage == i) 8.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) Color.White else Color.White.copy(alpha = 0.4f))
                            .clickable { scope.launch { pagerState.animateScrollToPage(i) } },
                    )
                }
                // App-Liste rechts (nach links wischen)
                Box(
                    Modifier
                        .size(if (pagerState.currentPage == appListIndex) 10.dp else 8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (pagerState.currentPage == appListIndex) Color.White else Color.White.copy(alpha = 0.4f))
                        .clickable { scope.launch { pagerState.animateScrollToPage(appListIndex) } },
                )
            }

            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Einstellungen",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 8.dp)
                    .size(28.dp)
                    .clickable { overlay = Overlay.Settings },
            )
        }

        when (overlay) {
            Overlay.Settings -> SettingsScreen(
                vm = vm,
                settings = settings,
                layout = layout,
                isDefaultHome = vm.isDefaultHome(),
                onClose = { overlay = Overlay.None },
                onPickWallpaper = {
                    wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onClearWallpaper = { vm.setCustomWallpaper(null) },
            )
            Overlay.TileMenu -> {
                val tile = menuTile
                val pageId = menuPageId
                if (tile != null && pageId != null) {
                    TileMenu(
                        tile = tile,
                        pageId = pageId,
                        settings = settings,
                        onDismiss = { overlay = Overlay.None; menuTile = null },
                        onResize = { size -> vm.resizeTile(pageId, tile.id, size) },
                        onUpdate = { updated -> vm.updateTile(pageId, updated) },
                        onUnpin = { vm.unpin(pageId, tile.id); overlay = Overlay.None; menuTile = null },
                        onAppInfo = {
                            tile.packageName?.let { vm.openAppInfo(it) }
                        },
                        onPickPhotos = {
                            pendingPhotosTile = pageId to tile.id
                            // Untermenü: Fotos oder Ordner — erst Fotos-Picker als Standard,
                            // Ordner über zweiten Eintrag im Tile-Menü
                        },
                        onPickPhotosFiles = {
                            pendingPhotosTile = pageId to tile.id
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickPhotosFolder = {
                            pendingPhotosTile = pageId to tile.id
                            folderPicker.launch(null)
                        },
                        onRequestCalendar = {
                            if (CalendarLiveTile.hasPermission(context)) {
                                // already granted
                            } else {
                                calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                            }
                        },
                    )
                }
            }
            Overlay.EmptyMenu -> {
                val pageId = menuPageId ?: currentPage?.id
                if (pageId != null) {
                    EmptyAreaMenu(
                        canAddPage = settings.featureMultiPages,
                        canRemovePage = layout.pages.size > 1,
                        editMode = editMode,
                        onDismiss = { overlay = Overlay.None },
                        onSettings = { overlay = Overlay.Settings },
                        onAddLive = { overlay = Overlay.AddLive },
                        onAddPage = { vm.addPage(); overlay = Overlay.None },
                        onRemovePage = { vm.removePage(pageId); overlay = Overlay.None },
                        onCompact = { vm.compactPage(pageId); overlay = Overlay.None },
                        onToggleEdit = { editMode = !editMode; overlay = Overlay.None },
                    )
                }
            }
            Overlay.AddLive -> {
                val pageId = menuPageId ?: currentPage?.id
                if (pageId != null) {
                    AddLiveTileSheet(
                        settings = settings,
                        onDismiss = { overlay = Overlay.None },
                        onPick = { liveId ->
                            when (liveId) {
                                "photos" -> {
                                    overlay = Overlay.None
                                    pendingPhotosTile = pageId to "new"
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                }
                                "calendar" -> {
                                    overlay = Overlay.None
                                    if (CalendarLiveTile.hasPermission(context)) {
                                        vm.addLiveTile(pageId, "calendar")
                                    } else {
                                        pendingCalendarPage = pageId
                                        calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                                    }
                                }
                                else -> {
                                    vm.addLiveTile(pageId, liveId)
                                    overlay = Overlay.None
                                }
                            }
                        },
                        onPickPhotosFolder = {
                            overlay = Overlay.None
                            pendingPhotosTile = pageId to "new"
                            folderPicker.launch(null)
                        },
                    )
                }
            }
            Overlay.PinMenu -> {
                val app = pinApp
                val pageId = currentPage?.id ?: visiblePages.firstOrNull()?.id
                if (app != null && pageId != null) {
                    PinAppMenu(
                        app = app,
                        onDismiss = { overlay = Overlay.None; pinApp = null },
                        onPin = { size ->
                            vm.pinApp(app, pageId, size)
                            overlay = Overlay.None
                            pinApp = null
                            goHome()
                        },
                        onAppInfo = {
                            vm.openAppInfo(app.packageName)
                            overlay = Overlay.None
                            pinApp = null
                        },
                    )
                }
            }
            Overlay.None -> Unit
        }
    }
}
