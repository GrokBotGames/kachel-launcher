package de.grokbotgames.kachel.live

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileSize
import de.grokbotgames.kachel.ui.theme.TileWhite
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay

class ClockLiveTile : LiveTileProvider {
    override val spec = LiveTileSpec(
        id = "clock",
        name = "Uhr & Datum",
        description = "Aktuelle Uhrzeit und Datum",
        defaultSize = TileSize.S6x2,
        supportedSizes = listOf(TileSize.S2x2, TileSize.S4x2, TileSize.S6x2, TileSize.S6x3, TileSize.S4x4),
        updateIntervalMs = 1_000L,
    )

    @Composable
    override fun Content(tile: Tile, settings: LauncherSettings, modifier: Modifier) {
        var now by remember { mutableStateOf(LocalDateTime.now()) }
        LaunchedEffect(Unit) {
            while (true) {
                now = LocalDateTime.now()
                val ms = 1000L - (System.currentTimeMillis() % 1000L)
                delay(ms.coerceAtLeast(200L))
            }
        }
        val locale = Locale.GERMAN
        val time = now.format(timeFmt)
        val weekday = now.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            .replaceFirstChar { it.titlecase(locale) }
        val date = now.format(dateFmt)
        val compact = tile.width <= 2
        val timeSize = when {
            tile.width >= 6 && tile.height >= 2 -> 52.sp
            tile.width >= 4 -> 40.sp
            else -> 28.sp
        }
        Box(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Column(Modifier.align(if (compact) Alignment.Center else Alignment.CenterStart)) {
                Text(
                    text = time,
                    color = TileWhite,
                    fontSize = timeSize,
                    fontWeight = FontWeight.Light,
                    lineHeight = timeSize,
                )
                if (!compact || tile.height >= 2) {
                    Text(
                        text = weekday,
                        color = TileWhite.copy(alpha = 0.92f),
                        fontSize = if (tile.width >= 4) 16.sp else 12.sp,
                        fontWeight = FontWeight.Normal,
                    )
                    Text(
                        text = date,
                        color = TileWhite.copy(alpha = 0.85f),
                        fontSize = if (tile.width >= 4) 14.sp else 11.sp,
                        fontWeight = FontWeight.Normal,
                    )
                }
            }
        }
    }

    companion object {
        private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        private val dateFmt = DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN)
    }
}
