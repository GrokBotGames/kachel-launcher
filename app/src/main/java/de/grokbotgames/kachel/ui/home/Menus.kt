package de.grokbotgames.kachel.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.kachel.apps.AppInfo
import de.grokbotgames.kachel.data.AccentPalette
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileKind
import de.grokbotgames.kachel.data.TileSize
import de.grokbotgames.kachel.live.LiveTileRegistry
import de.grokbotgames.kachel.ui.theme.PanelBg
import de.grokbotgames.kachel.ui.theme.TileWhite
import de.grokbotgames.kachel.util.toComposeColor

@Composable
fun MenuScrim(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onDismiss),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(PanelBg)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            content()
        }
    }
}

@Composable
fun MenuTitle(text: String) {
    Text(text, color = TileWhite, fontSize = 22.sp, modifier = Modifier.padding(bottom = 12.dp))
}

@Composable
fun MenuRow(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        color = TileWhite,
        fontSize = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}

@Composable
fun TileMenu(
    tile: Tile,
    pageId: String,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onResize: (TileSize) -> Unit,
    onUpdate: (Tile) -> Unit,
    onUnpin: () -> Unit,
    onAppInfo: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickPhotosFiles: () -> Unit,
    onPickPhotosFolder: () -> Unit,
    onRequestCalendar: () -> Unit,
) {
    var showSizes by remember { mutableStateOf(false) }
    var showColors by remember { mutableStateOf(false) }
    val provider = tile.liveId?.let { LiveTileRegistry.get(it) }
    val sizes = if (tile.kind == TileKind.LIVE) {
        provider?.spec?.supportedSizes ?: TileSize.ALL
    } else {
        TileSize.ALL
    }

    MenuScrim(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            MenuTitle(provider?.spec?.name ?: "Kachel")
            if (showSizes) {
                Text("Größe", color = TileWhite.copy(alpha = 0.7f), fontSize = 13.sp)
                sizes.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { sz ->
                            val selected = tile.width == sz.w && tile.height == sz.h
                            Text(
                                text = sz.label,
                                color = if (selected) Color.Black else TileWhite,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .background(if (selected) TileWhite else Color.White.copy(alpha = 0.15f))
                                    .clickable {
                                        onResize(sz)
                                        showSizes = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                MenuRow("Zurück") { showSizes = false }
            } else if (showColors) {
                Text("Farbe", color = TileWhite.copy(alpha = 0.7f), fontSize = 13.sp)
                if (tile.kind == TileKind.APP) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable {
                        onUpdate(tile.copy(useAppColor = !tile.useAppColor))
                    }) {
                        Text("App-Farbe verwenden", color = TileWhite, modifier = Modifier.weight(1f))
                        Switch(
                            checked = tile.useAppColor,
                            onCheckedChange = { onUpdate(tile.copy(useAppColor = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = settings.accentArgb.toComposeColor()),
                        )
                    }
                }
                AccentPalette.colors.chunked(6).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        row.forEach { (name, color) ->
                            Box(
                                Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(color.toComposeColor())
                                    .clickable {
                                        onUpdate(tile.copy(colorArgb = color, useAppColor = false))
                                    },
                            )
                        }
                    }
                }
                Text("Transparenz", color = TileWhite.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                Slider(
                    value = tile.alpha,
                    onValueChange = { onUpdate(tile.copy(alpha = it)) },
                    valueRange = 0.3f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = TileWhite,
                        activeTrackColor = settings.accentArgb.toComposeColor(),
                    ),
                )
                MenuRow("Zurück") { showColors = false }
            } else {
                MenuRow("Größe (${tile.size.label})") { showSizes = true }
                MenuRow("Farbe und Transparenz") { showColors = true }
                MenuRow(if (tile.showLabel) "Beschriftung aus" else "Beschriftung an") {
                    onUpdate(tile.copy(showLabel = !tile.showLabel))
                }
                if (tile.kind == TileKind.LIVE && tile.liveId == "photos") {
                    MenuRow("Fotos wählen") { onPickPhotosFiles() }
                    MenuRow("Ordner wählen") { onPickPhotosFolder() }
                }
                if (tile.kind == TileKind.LIVE && tile.liveId == "calendar") {
                    MenuRow("Kalender-Zugriff prüfen") { onRequestCalendar() }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
                if (tile.kind == TileKind.APP && tile.packageName != null) {
                    MenuRow("App-Info") { onAppInfo() }
                }
                MenuRow("Von der Startseite lösen") { onUnpin() }
                MenuRow("Abbrechen") { onDismiss() }
            }
        }
    }
}

@Composable
fun EmptyAreaMenu(
    canAddPage: Boolean,
    canRemovePage: Boolean,
    editMode: Boolean,
    onDismiss: () -> Unit,
    onSettings: () -> Unit,
    onAddLive: () -> Unit,
    onAddPage: () -> Unit,
    onRemovePage: () -> Unit,
    onCompact: () -> Unit,
    onToggleEdit: () -> Unit,
) {
    MenuScrim(onDismiss) {
        Column {
            MenuTitle("Startseite")
            MenuRow("Live-Kachel hinzufügen") { onAddLive() }
            MenuRow(if (editMode) "Anordnen beenden" else "Kacheln anordnen") { onToggleEdit() }
            MenuRow("Kacheln aufrücken") { onCompact() }
            if (canAddPage) MenuRow("Neue Kachelseite") { onAddPage() }
            if (canRemovePage) MenuRow("Diese Seite entfernen") { onRemovePage() }
            MenuRow("Einstellungen") { onSettings() }
            MenuRow("Abbrechen") { onDismiss() }
        }
    }
}

@Composable
fun AddLiveTileSheet(
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    onPickPhotosFolder: () -> Unit,
) {
    MenuScrim(onDismiss) {
        Column {
            MenuTitle("Live-Kachel hinzufügen")
            val list = LiveTileRegistry.available(settings)
            if (list.isEmpty()) {
                Text("Alle Live-Kacheln sind in den Einstellungen ausgeschaltet.", color = TileWhite)
            }
            list.forEach { p ->
                MenuRow("${p.spec.name} — ${p.spec.description}") { onPick(p.spec.id) }
                if (p.spec.id == "photos") {
                    MenuRow("Fotos aus einem Ordner") { onPickPhotosFolder() }
                }
            }
            MenuRow("Abbrechen") { onDismiss() }
        }
    }
}

@Composable
fun PinAppMenu(
    app: AppInfo,
    onDismiss: () -> Unit,
    onPin: (TileSize) -> Unit,
    onAppInfo: () -> Unit,
) {
    MenuScrim(onDismiss) {
        Column {
            MenuTitle(app.label)
            MenuRow("An Startseite heften (mittel 2×2)") { onPin(TileSize.S2x2) }
            MenuRow("Klein 1×1") { onPin(TileSize.S1x1) }
            MenuRow("Breit 2×1") { onPin(TileSize.S2x1) }
            MenuRow("Groß 4×2") { onPin(TileSize.S4x2) }
            MenuRow("App-Info") { onAppInfo() }
            MenuRow("Abbrechen") { onDismiss() }
        }
    }
}
