package de.grokbotgames.kachel.live

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileSize
import de.grokbotgames.kachel.ui.theme.TileWhite
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class GrokLiveTile : LiveTileProvider {
    override val spec = LiveTileSpec(
        id = "grok",
        name = "Grok",
        description = "Öffnet den Sprachmodus der Grok-App",
        defaultSize = TileSize.S2x2,
        supportedSizes = listOf(TileSize.S1x1, TileSize.S2x1, TileSize.S2x2, TileSize.S4x2),
        updateIntervalMs = 0L,
    )

    @Composable
    override fun Content(tile: Tile, settings: LauncherSettings, modifier: Modifier) {
        val compact = tile.width == 1 && tile.height == 1
        val wideShort = tile.height == 1 && tile.width >= 2
        Box(modifier.fillMaxSize().padding(if (compact) 6.dp else 10.dp)) {
            if (wideShort) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SparkIcon(Modifier.size(22.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Grok", color = TileWhite, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                Column(Modifier.align(if (compact) Alignment.Center else Alignment.CenterStart)) {
                    SparkIcon(Modifier.size(if (compact) 22.dp else 36.dp))
                    if (!compact) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Grok",
                            color = TileWhite,
                            fontSize = if (tile.width >= 4) 22.sp else 18.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Sprache",
                            color = TileWhite.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SparkIcon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = min(size.width, size.height) / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        val path = Path()
        val points = 4
        for (i in 0 until points * 2) {
            val angle = Math.toRadians(-90.0 + i * (180.0 / points))
            val rad = if (i % 2 == 0) r else r * 0.38f
            val x = c.x + (cos(angle) * rad).toFloat()
            val y = c.y + (sin(angle) * rad).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, Color.White)
        // dünner Ring, damit die Form auch auf dunklem Grund klar bleibt
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = r * 0.92f,
            center = c,
            style = Stroke(width = (r * 0.06f).coerceAtLeast(1f), cap = StrokeCap.Round),
        )
    }
}
