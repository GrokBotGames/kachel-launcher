package de.grokbotgames.kachel.live

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileSize
import de.grokbotgames.kachel.ui.theme.TileWhite

data class BatteryStatus(val percent: Int, val charging: Boolean)

fun readBattery(context: Context): BatteryStatus {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
    return BatteryStatus(percent, charging)
}

class BatteryLiveTile : LiveTileProvider {
    override val spec = LiveTileSpec(
        id = "battery",
        name = "Akku",
        description = "Ladestand und Ladezustand",
        defaultSize = TileSize.S2x2,
        supportedSizes = listOf(TileSize.S1x1, TileSize.S2x1, TileSize.S2x2, TileSize.S4x2),
        updateIntervalMs = 15_000L,
    )

    @Composable
    override fun Content(tile: Tile, settings: LauncherSettings, modifier: Modifier) {
        val context = LocalContext.current
        var status by remember { mutableStateOf(readBattery(context)) }
        DisposableEffect(context) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, i: Intent?) {
                    status = readBattery(context)
                }
            }
            context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            onDispose { runCatching { context.unregisterReceiver(receiver) } }
        }
        val pct = status.percent
        val label = if (status.charging) "Wird geladen" else "Akku"
        val compact = tile.width == 1 && tile.height == 1
        Box(modifier.fillMaxSize().padding(10.dp)) {
            Column(Modifier.align(if (compact) Alignment.Center else Alignment.CenterStart)) {
                Text(
                    text = if (pct >= 0) "$pct %" else "–",
                    color = TileWhite,
                    fontSize = if (compact) 16.sp else if (tile.width >= 2) 28.sp else 20.sp,
                    fontWeight = FontWeight.Light,
                )
                if (!compact) {
                    Text(
                        text = label,
                        color = TileWhite.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                    )
                    if (tile.height >= 2 && pct >= 0) {
                        Spacer(Modifier.height(8.dp))
                        BatteryBar(percent = pct, charging = status.charging, modifier = Modifier.fillMaxWidth().height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryBar(percent: Int, charging: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 1.5.dp.toPx()
        val bodyW = size.width * 0.92f
        val tipW = size.width * 0.06f
        val h = size.height
        val color = Color.White
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, 0f),
            size = Size(bodyW, h),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(width = stroke),
        )
        drawRect(
            color = color,
            topLeft = Offset(bodyW, h * 0.25f),
            size = Size(tipW, h * 0.5f),
        )
        val fill = ((bodyW - stroke * 4) * (percent / 100f)).coerceAtLeast(0f)
        if (fill > 0f) {
            drawRect(
                color = if (charging) Color(0xFFB6FF00) else color,
                topLeft = Offset(stroke * 2, stroke * 2),
                size = Size(fill, (h - stroke * 4).coerceAtLeast(0f)),
            )
        }
    }
}
