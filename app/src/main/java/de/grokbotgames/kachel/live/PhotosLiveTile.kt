package de.grokbotgames.kachel.live

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileSize
import de.grokbotgames.kachel.ui.theme.TileWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PhotosConfig(
    val uris: List<String> = emptyList(),
    val treeUri: String? = null,
    val intervalMs: Long = 5_000L,
)

class PhotosLiveTile : LiveTileProvider {
    override val spec = LiveTileSpec(
        id = "photos",
        name = "Fotos",
        description = "Diashow aus gewählten Fotos oder einem Ordner",
        defaultSize = TileSize.S6x2,
        supportedSizes = listOf(TileSize.S2x2, TileSize.S2x3, TileSize.S4x2, TileSize.S4x4, TileSize.S6x2, TileSize.S6x3),
        updateIntervalMs = 5_000L,
    )

    @Composable
    override fun Content(tile: Tile, settings: LauncherSettings, modifier: Modifier) {
        val context = LocalContext.current
        val config = remember(tile.liveConfig) { parseConfig(tile.liveConfig) }
        var uris by remember(tile.liveConfig) { mutableStateOf(listOf<Uri>()) }
        var index by remember(tile.liveConfig) { mutableIntStateOf(0) }
        var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }

        LaunchedEffect(tile.liveConfig) {
            uris = withContext(Dispatchers.IO) { resolveUris(context, config) }
            index = 0
        }

        LaunchedEffect(uris, index) {
            val uri = uris.getOrNull(index)
            bitmap = if (uri != null) {
                withContext(Dispatchers.IO) { loadBitmap(context, uri, 1024) }
            } else {
                null
            }
        }

        LaunchedEffect(uris, config.intervalMs) {
            if (uris.size <= 1) return@LaunchedEffect
            while (true) {
                delay(config.intervalMs.coerceIn(2_000L, 60_000L))
                index = (index + 1) % uris.size
            }
        }

        Box(modifier.fillMaxSize()) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "Foto",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.18f)),
                )
            } else {
                Text(
                    text = if (uris.isEmpty()) "Fotos wählen\n(Langdruck)" else "Lade Foto…",
                    color = TileWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.align(Alignment.Center).padding(12.dp),
                )
            }
            if (tile.showLabel) {
                Text(
                    text = tile.customLabel ?: "Fotos",
                    color = TileWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                )
            }
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parseConfig(raw: String?): PhotosConfig {
            if (raw.isNullOrBlank()) return PhotosConfig()
            return runCatching { json.decodeFromString<PhotosConfig>(raw) }.getOrDefault(PhotosConfig())
        }

        fun encodeConfig(config: PhotosConfig): String = json.encodeToString(config)

        private fun resolveUris(context: Context, config: PhotosConfig): List<Uri> {
            val fromList = config.uris.mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }
            val fromTree = config.treeUri?.let { raw ->
                val tree = runCatching { Uri.parse(raw) }.getOrNull() ?: return@let emptyList()
                val dir = DocumentFile.fromTreeUri(context, tree) ?: return@let emptyList()
                dir.listFiles()
                    .filter { it.isFile && (it.type?.startsWith("image/") == true) }
                    .mapNotNull { it.uri }
            } ?: emptyList()
            return (fromList + fromTree).distinct()
        }

        private fun loadBitmap(context: Context, uri: Uri, maxSize: Int): ImageBitmap? {
            return runCatching {
                val bmp: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        val w = info.size.width.coerceAtLeast(1)
                        val h = info.size.height.coerceAtLeast(1)
                        val scale = maxOf(w, h).toFloat() / maxSize
                        if (scale > 1f) {
                            decoder.setTargetSize((w / scale).toInt(), (h / scale).toInt())
                        }
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } else {
                    @Suppress("DEPRECATION")
                    android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                bmp.asImageBitmap()
            }.getOrNull()
        }

        fun isTreeUri(uri: Uri): Boolean = DocumentsContract.isTreeUri(uri)
    }
}
