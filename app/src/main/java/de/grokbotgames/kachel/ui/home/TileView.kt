package de.grokbotgames.kachel.ui.home

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.core.graphics.drawable.toBitmap
import de.grokbotgames.kachel.apps.AppInfo
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileKind
import de.grokbotgames.kachel.live.LiveTileRegistry
import de.grokbotgames.kachel.ui.theme.TileWhite
import de.grokbotgames.kachel.util.ColorFromIcon
import de.grokbotgames.kachel.util.toComposeColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TileView(
    tile: Tile,
    settings: LauncherSettings,
    app: AppInfo?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = settings.accentArgb
    val fallback = tile.colorArgb ?: accent
    val appColor = if (tile.kind == TileKind.APP && tile.useAppColor && app != null) {
        ColorFromIcon.of(app.key, app.icon, fallback)
    } else {
        fallback
    }
    val bg = appColor.toComposeColor(alpha = tile.alpha.coerceIn(0.25f, 1f))
    val label = tile.customLabel ?: app?.label
    val showLabel = tile.showLabel && !label.isNullOrBlank() && tile.liveId != "photos"
    val provider = tile.liveId?.let { LiveTileRegistry.get(it) }
    val liveEnabled = tile.kind != TileKind.LIVE || tile.liveId == null ||
        LiveTileRegistry.isEnabled(tile.liveId, settings)

    Box(
        modifier
            .fillMaxSize()
            .background(bg, RectangleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        when {
            tile.kind == TileKind.LIVE && provider != null && liveEnabled -> {
                provider.Content(tile = tile, settings = settings, modifier = Modifier.fillMaxSize())
            }
            tile.kind == TileKind.LIVE && !liveEnabled -> {
                Text(
                    text = "${provider?.spec?.name ?: "Live-Kachel"}\n(in den Einstellungen aus)",
                    color = TileWhite.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(10.dp).align(Alignment.Center),
                )
            }
            else -> {
                val iconSize = when {
                    tile.width >= 2 && tile.height >= 2 -> 40.dp
                    tile.height == 1 || tile.width == 1 -> 28.dp
                    else -> 36.dp
                }
                val painter = rememberAppPainter(app?.icon)
                if (painter != null) {
                    Image(
                        painter = painter,
                        contentDescription = label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(if (showLabel && tile.height >= 2) Alignment.Center else Alignment.Center)
                            .padding(bottom = if (showLabel && tile.height >= 2) 10.dp else 0.dp)
                            .size(iconSize),
                    )
                }
                if (showLabel) {
                    Text(
                        text = label ?: "",
                        color = TileWhite,
                        fontSize = if (tile.width == 1) 9.sp else 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberAppPainter(drawable: Drawable?): Painter? {
    return remember(drawable) {
        if (drawable == null) return@remember null
        runCatching {
            val bmp = drawable.toBitmap()
            BitmapPainter(bmp.asImageBitmap())
        }.getOrNull()
    }
}
