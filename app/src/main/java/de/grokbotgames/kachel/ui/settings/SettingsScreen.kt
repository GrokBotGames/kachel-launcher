package de.grokbotgames.kachel.ui.settings

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.grokbotgames.kachel.LauncherViewModel
import de.grokbotgames.kachel.data.AccentPalette
import de.grokbotgames.kachel.data.LauncherLayout
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.WallpaperMode
import de.grokbotgames.kachel.ui.theme.TileWhite
import de.grokbotgames.kachel.util.toComposeColor
import java.nio.charset.StandardCharsets

@Composable
fun SettingsScreen(
    vm: LauncherViewModel,
    settings: LauncherSettings,
    layout: LauncherLayout,
    isDefaultHome: Boolean,
    onClose: () -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
) {
    val context = LocalContext.current
    val accent = settings.accentArgb.toComposeColor()
    BackHandler { onClose() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(vm.exportBackup().toByteArray(StandardCharsets.UTF_8))
            }
            Toast.makeText(context, "Layout gespeichert.", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Speichern fehlgeschlagen.", Toast.LENGTH_SHORT).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(StandardCharsets.UTF_8) }
                ?: error("leer")
            vm.importBackup(text).getOrThrow()
            Toast.makeText(context, "Layout importiert.", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Import fehlgeschlagen: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF111111))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Einstellungen", color = TileWhite, fontSize = 32.sp, fontWeight = FontWeight.Light, modifier = Modifier.weight(1f))
            Text("Fertig", color = accent, fontSize = 16.sp, modifier = Modifier.clickable { onClose() }.padding(8.dp))
        }

        Section("Startbildschirm")
        if (!isDefaultHome) {
            Hint("Kachel Launcher ist noch nicht die Standard-Startseite.")
            Action("Als Startbildschirm festlegen") { vm.openHomeSettings() }
        } else {
            Hint("Kachel Launcher ist die Standard-Startseite.")
        }

        Section("Darstellung")
        Label("Spalten: ${settings.columnCount}")
        Slider(
            value = settings.columnCount.toFloat(),
            onValueChange = { vm.updateSettings { s -> s.copy(columnCount = it.toInt().coerceIn(4, 8)) } },
            valueRange = 4f..8f,
            steps = 3,
            colors = sliderColors(accent),
        )
        Label("Kachel-Transparenz")
        Slider(
            value = settings.defaultTileAlpha,
            onValueChange = { v -> vm.updateSettings { s -> s.copy(defaultTileAlpha = v) } },
            valueRange = 0.3f..1f,
            colors = sliderColors(accent),
        )
        Toggle("Beschriftungen standardmäßig an", settings.showLabelsDefault) {
            vm.updateSettings { s -> s.copy(showLabelsDefault = it) }
        }
        Toggle("App-Farbe für neue Kacheln", settings.useAppColor) {
            vm.updateSettings { s -> s.copy(useAppColor = it) }
        }
        Toggle("Hintergrund leicht abdunkeln", settings.scrimEnabled) {
            vm.updateSettings { s -> s.copy(scrimEnabled = it) }
        }
        if (settings.scrimEnabled) {
            Label("Abdunkeln: ${(settings.scrimAlpha * 100).toInt()} %")
            Slider(
                value = settings.scrimAlpha,
                onValueChange = { v -> vm.updateSettings { s -> s.copy(scrimAlpha = v) } },
                valueRange = 0f..0.7f,
                colors = sliderColors(accent),
            )
        }
        Label("Akzentfarbe")
        AccentPalette.colors.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                row.forEach { (_, color) ->
                    val selected = color == settings.accentArgb
                    Box(
                        Modifier
                            .size(if (selected) 32.dp else 28.dp)
                            .clip(CircleShape)
                            .background(color.toComposeColor())
                            .clickable { vm.updateSettings { s -> s.copy(accentArgb = color) } },
                    )
                }
            }
        }

        Section("Hintergrund")
        Hint(
            if (settings.wallpaperMode == WallpaperMode.SYSTEM)
                "Aktuelles System-Hintergrundbild (wie bei anderen Launchern)."
            else
                "Eigenes Bild.",
        )
        Action("Eigenes Bild wählen") { onPickWallpaper() }
        if (settings.wallpaperMode == WallpaperMode.CUSTOM) {
            Action("Wieder das System-Hintergrundbild") { onClearWallpaper() }
        }

        Section("Funktionen")
        Toggle("Live-Kachel Uhr & Datum", settings.featureClock) {
            vm.updateSettings { s -> s.copy(featureClock = it) }
        }
        Toggle("Live-Kachel Fotos", settings.featurePhotos) {
            vm.updateSettings { s -> s.copy(featurePhotos = it) }
        }
        Toggle("Live-Kachel Akku", settings.featureBattery) {
            vm.updateSettings { s -> s.copy(featureBattery = it) }
        }
        Toggle("Live-Kachel Kalender", settings.featureCalendar) {
            vm.updateSettings { s -> s.copy(featureCalendar = it) }
        }
        Toggle("Live-Kachel Grok (Sprachmodus)", settings.featureGrok) {
            vm.updateSettings { s -> s.copy(featureGrok = it) }
        }
        if (settings.featureGrok) {
            Toggle("Grok-Kachel startet den Standard-Assistenten", settings.grokUseSystemAssistant) {
                vm.updateSettings { s -> s.copy(grokUseSystemAssistant = it) }
            }
            Hint("Standard aus: versucht zuerst den Sprachmodus der Grok-App. Ist Grok nicht installiert, öffnet sich der Play Store. Wenn du den Schalter einschaltest, wird stattdessen der System-Assistent gestartet (ACTION_VOICE_COMMAND), z. B. falls Grok als Assistent gesetzt ist.")
        }
        Toggle("Suche in der App-Liste", settings.featureSearch) {
            vm.updateSettings { s -> s.copy(featureSearch = it) }
        }
        Toggle("Buchstaben-Sprung in der App-Liste", settings.featureLetterJump) {
            vm.updateSettings { s -> s.copy(featureLetterJump = it) }
        }
        Toggle("Mehrere Kachelseiten", settings.featureMultiPages) {
            vm.updateSettings { s -> s.copy(featureMultiPages = it) }
        }
        Toggle("Apps aus der Liste anheften", settings.featurePinFromList) {
            vm.updateSettings { s -> s.copy(featurePinFromList = it) }
        }
        Toggle("Automatisches Nachrücken", settings.autoCompact) {
            vm.updateSettings { s -> s.copy(autoCompact = it) }
        }
        Toggle("Vibration bei Langdruck", settings.hapticEnabled) {
            vm.updateSettings { s -> s.copy(hapticEnabled = it) }
        }

        Section("Seiten")
        layout.pages.forEachIndexed { i, page ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}. ${page.name}  (${page.tiles.size} Kacheln)", color = TileWhite, modifier = Modifier.weight(1f))
                if (layout.pages.size > 1) {
                    Text(
                        "Entfernen",
                        color = Color(0xFFFF8A80),
                        modifier = Modifier.clickable { vm.removePage(page.id) }.padding(8.dp),
                    )
                }
            }
        }
        if (settings.featureMultiPages) {
            Action("Neue Kachelseite") { vm.addPage() }
        }

        Section("Sicherung")
        Hint("Layout und Einstellungen als JSON-Datei speichern oder wiederherstellen. Die Originale auf dem Gerät bleiben unangetastet, bis du importierst.")
        Action("Layout exportieren") { exportLauncher.launch("kachel-launcher-backup.json") }
        Action("Layout importieren") { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }

        Section("Über / Sicherheit")
        Text("Kachel Launcher  0.2.0", color = TileWhite, fontSize = 16.sp)
        Text("GrokBotGames  ·  Open Source", color = TileWhite.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Sicherheit: keine Internet-Berechtigung · kein Tracking, keine Werbung · Daten bleiben auf dem Gerät · Berechtigungen nur nach deiner Freigabe.",
            color = TileWhite.copy(alpha = 0.9f),
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(8.dp))
        Hint("Kalender-Zugriff wird nur angefragt, wenn du die Live-Kachel Kalender hinzufügst. Fotos laufen über die Systemauswahl, ohne allgemeine Speicherberechtigung.")
        Action("Open-Source-Lizenzen der AndroidX-Bibliotheken") {
            Toast.makeText(
                context,
                "AndroidX, Kotlin, kotlinx.serialization — jeweils Apache 2.0.",
                Toast.LENGTH_LONG,
            ).show()
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun Section(text: String) {
    Text(
        text = text.uppercase(),
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 22.dp, bottom = 8.dp),
    )
}

@Composable
private fun Label(text: String) {
    Text(text, color = TileWhite, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun Hint(text: String) {
    Text(text, color = TileWhite.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun Action(text: String, onClick: () -> Unit) {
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
private fun Toggle(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = TileWhite, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF00ABA9)),
        )
    }
}

@Composable
private fun sliderColors(accent: Color) = SliderDefaults.colors(
    thumbColor = TileWhite,
    activeTrackColor = accent,
    inactiveTrackColor = Color.White.copy(alpha = 0.2f),
)
