package de.grokbotgames.kachel.live

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileSize

data class LiveTileSpec(
    val id: String,
    val name: String,
    val description: String,
    val defaultSize: TileSize,
    val supportedSizes: List<TileSize>,
    val requiredPermissions: List<String> = emptyList(),
    val updateIntervalMs: Long = 60_000L,
)

/**
 * Eine Live-Kachel ist ein eigenes Modul mit derselben Schnittstelle.
 * Neue Kacheln später einfach hier als Klasse anlegen und in [LiveTileRegistry]
 * registrieren — der Rest der App bleibt unverändert.
 */
interface LiveTileProvider {
    val spec: LiveTileSpec

    @Composable
    fun Content(tile: Tile, settings: LauncherSettings, modifier: Modifier)
}

object LiveTileRegistry {
    private val providers = LinkedHashMap<String, LiveTileProvider>()

    fun register(provider: LiveTileProvider) {
        providers[provider.spec.id] = provider
    }

    fun get(id: String): LiveTileProvider? = providers[id]

    fun all(): List<LiveTileProvider> = providers.values.toList()

    fun available(settings: LauncherSettings): List<LiveTileProvider> = all().filter { p ->
        when (p.spec.id) {
            "clock" -> settings.featureClock
            "photos" -> settings.featurePhotos
            "battery" -> settings.featureBattery
            "calendar" -> settings.featureCalendar
            "grok" -> settings.featureGrok
            else -> true
        }
    }

    fun isEnabled(id: String, settings: LauncherSettings): Boolean =
        available(settings).any { it.spec.id == id }

    /** Für Tests: Registry leeren. Nur im selben Prozess sinnvoll. */
    fun clearForTests() {
        providers.clear()
    }
}
