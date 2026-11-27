package de.grokbotgames.kachel.live

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileSize
import de.grokbotgames.kachel.ui.theme.TileWhite
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class NextEvent(
    val title: String,
    val beginMs: Long,
    val allDay: Boolean,
)

class CalendarLiveTile : LiveTileProvider {
    override val spec = LiveTileSpec(
        id = "calendar",
        name = "Kalender",
        description = "Nächster Termin",
        defaultSize = TileSize.S4x2,
        supportedSizes = listOf(TileSize.S2x2, TileSize.S4x2, TileSize.S6x2, TileSize.S4x4),
        requiredPermissions = listOf(Manifest.permission.READ_CALENDAR),
        updateIntervalMs = 60_000L,
    )

    @Composable
    override fun Content(tile: Tile, settings: LauncherSettings, modifier: Modifier) {
        val context = LocalContext.current
        var event by remember { mutableStateOf<NextEvent?>(null) }
        var granted by remember { mutableStateOf(hasPermission(context)) }

        LaunchedEffect(Unit) {
            while (true) {
                granted = hasPermission(context)
                event = if (granted) withContext(Dispatchers.IO) { queryNext(context) } else null
                delay(60_000L)
            }
        }

        Box(modifier.fillMaxSize().padding(12.dp)) {
            if (!granted) {
                Text(
                    text = "Kalender-Zugriff\nerlauben\n(Langdruck)",
                    color = TileWhite,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                val ev = event
                Column(Modifier.align(Alignment.CenterStart)) {
                    Text(
                        text = "Nächster Termin",
                        color = TileWhite.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                    )
                    if (ev == null) {
                        Text(
                            text = "Keine Termine",
                            color = TileWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Light,
                        )
                    } else {
                        Text(
                            text = ev.title,
                            color = TileWhite,
                            fontSize = if (tile.width >= 4) 20.sp else 16.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatWhen(ev),
                            color = TileWhite.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun hasPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED

        private val timeFmt = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.GERMAN)
        private val dayFmt = DateTimeFormatter.ofPattern("EEE, d. MMM", Locale.GERMAN)

        fun formatWhen(ev: NextEvent): String {
            val zone = ZoneId.systemDefault()
            val ldt = Instant.ofEpochMilli(ev.beginMs).atZone(zone)
            val today = LocalDate.now(zone)
            return if (ev.allDay) {
                "Ganztägig · ${ldt.toLocalDate().format(dayFmt)}"
            } else if (ldt.toLocalDate() == today) {
                "Heute · ${ldt.format(DateTimeFormatter.ofPattern("HH:mm"))}"
            } else {
                ldt.format(timeFmt)
            }
        }

        fun queryNext(context: Context): NextEvent? {
            if (!hasPermission(context)) return null
            val now = System.currentTimeMillis()
            val end = now + 30L * 24 * 60 * 60 * 1000
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().let { builder ->
                android.content.ContentUris.appendId(builder, now)
                android.content.ContentUris.appendId(builder, end)
                builder.build()
            }
            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY,
            )
            context.contentResolver.query(
                uri,
                projection,
                "${CalendarContract.Instances.VISIBLE}=1 AND ${CalendarContract.Instances.BEGIN}>=?",
                arrayOf(now.toString()),
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                if (c.moveToFirst()) {
                    val title = c.getString(0)?.ifBlank { "Termin" } ?: "Termin"
                    val begin = c.getLong(1)
                    val allDay = c.getInt(2) == 1
                    return NextEvent(title, begin, allDay)
                }
            }
            return null
        }
    }
}
