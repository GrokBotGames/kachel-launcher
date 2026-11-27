package de.grokbotgames.kachel.ui.home

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.kachel.apps.AppInfo
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TilePage
import de.grokbotgames.kachel.grid.GridPacker
import de.grokbotgames.kachel.ui.theme.TileWhite
import kotlin.math.roundToInt

@Composable
fun TileGridPage(
    page: TilePage,
    settings: LauncherSettings,
    apps: List<AppInfo>,
    editMode: Boolean,
    onLaunch: (Tile) -> Unit,
    onLongPressTile: (Tile) -> Unit,
    onLongPressEmpty: () -> Unit,
    onMoveTile: (Tile, Int, Int) -> Unit,
) {
    val gap = 6.dp
    val hPad = 8.dp
    val columns = settings.columnCount
    val maxRow = GridPacker.maxRowUsed(page.tiles).coerceAtLeast(8)
    val scroll = rememberScrollState()
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scroll),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = hPad)) {
            val density = LocalDensity.current
            val cell = (maxWidth - gap * (columns - 1)) / columns
            val contentH = cell * maxRow + gap * (maxRow - 1).coerceAtLeast(0) + 96.dp
            val cellPx = with(density) { cell.toPx() }
            val gapPx = with(density) { gap.toPx() }
            val stride = cellPx + gapPx

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(contentH)
                    .pointerInput(page.id) {
                        detectTapGestures(onLongPress = { onLongPressEmpty() })
                    },
            ) {
                if (page.tiles.isEmpty()) {
                    Text(
                        text = "Nach links wischen für alle Apps.\nLangdruck in der Liste heftet eine App an.\nLangdruck auf eine freie Fläche öffnet das Menü.",
                        color = TileWhite.copy(alpha = 0.85f),
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 24.dp, start = 8.dp, end = 8.dp),
                    )
                }
                page.tiles.forEach { tile ->
                    val x = stride * tile.col
                    val y = stride * tile.row
                    val w = cell * tile.width + gap * (tile.width - 1)
                    val h = cell * tile.height + gap * (tile.height - 1)
                    val isDrag = draggingId == tile.id
                    val extra = if (isDrag) dragOffset else Offset.Zero
                    Box(
                        Modifier
                            .offset { IntOffset(x.roundToInt() + extra.x.roundToInt(), y.roundToInt() + extra.y.roundToInt()) }
                            .size(w, h)
                            .then(
                                if (editMode) {
                                    Modifier.pointerInput(tile.id, editMode, columns, maxRow) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingId = tile.id
                                                dragOffset = Offset.Zero
                                            },
                                            onDragEnd = {
                                                val destCol = tile.col + (dragOffset.x / stride).roundToInt()
                                                val destRow = tile.row + (dragOffset.y / stride).roundToInt()
                                                onMoveTile(
                                                    tile,
                                                    destCol.coerceIn(0, (columns - tile.width).coerceAtLeast(0)),
                                                    destRow.coerceAtLeast(0),
                                                )
                                                draggingId = null
                                                dragOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                draggingId = null
                                                dragOffset = Offset.Zero
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount
                                            },
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        TileView(
                            tile = tile,
                            settings = settings,
                            app = apps.firstOrNull {
                                it.packageName == tile.packageName &&
                                    (tile.activityName == null || it.activityName == tile.activityName)
                            } ?: apps.firstOrNull { it.packageName == tile.packageName },
                            onClick = { if (!editMode) onLaunch(tile) },
                            onLongClick = { onLongPressTile(tile) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(48.dp))
    }
}
