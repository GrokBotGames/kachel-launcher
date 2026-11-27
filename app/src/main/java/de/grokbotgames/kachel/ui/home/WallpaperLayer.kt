package de.grokbotgames.kachel.ui.home

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.WallpaperMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun WallpaperLayer(settings: LauncherSettings) {
    val context = LocalContext.current
    var custom by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(settings.wallpaperMode, settings.customWallpaperUri) {
        custom = if (settings.wallpaperMode == WallpaperMode.CUSTOM && settings.customWallpaperUri != null) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(settings.customWallpaperUri)
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
                }.getOrNull()
            }
        } else {
            null
        }
    }
    Box(Modifier.fillMaxSize()) {
        val bmp = custom
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (settings.scrimEnabled) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = settings.scrimAlpha)),
            )
        }
    }
}
