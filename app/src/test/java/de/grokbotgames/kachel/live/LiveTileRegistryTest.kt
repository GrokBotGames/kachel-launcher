package de.grokbotgames.kachel.live

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileSize
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LiveTileRegistryTest {

    private class Dummy(id: String, name: String) : LiveTileProvider {
        override val spec = LiveTileSpec(
            id = id,
            name = name,
            description = name,
            defaultSize = TileSize.S2x2,
            supportedSizes = listOf(TileSize.S2x2),
        )

        @Composable
        override fun Content(tile: Tile, settings: LauncherSettings, modifier: Modifier) = Unit
    }

    @Before
    fun setUp() {
        LiveTileRegistry.clearForTests()
    }

    @After
    fun tearDown() {
        LiveTileRegistry.clearForTests()
    }

    @Test
    fun registerAndGet() {
        val clock = Dummy("clock", "Uhr")
        LiveTileRegistry.register(clock)
        LiveTileRegistry.register(Dummy("battery", "Akku"))
        assertEquals(2, LiveTileRegistry.all().size)
        assertSame(clock, LiveTileRegistry.get("clock"))
        assertEquals(null, LiveTileRegistry.get("photos"))
    }

    @Test
    fun availableHonoursFeatureFlags() {
        LiveTileRegistry.register(Dummy("clock", "Uhr"))
        LiveTileRegistry.register(Dummy("photos", "Fotos"))
        LiveTileRegistry.register(Dummy("battery", "Akku"))
        LiveTileRegistry.register(Dummy("calendar", "Kalender"))
        LiveTileRegistry.register(Dummy("grok", "Grok"))
        val allOn = LauncherSettings()
        assertEquals(5, LiveTileRegistry.available(allOn).size)
        assertFalse(LiveTileRegistry.isEnabled("grok", LauncherSettings(featureGrok = false)))
        val noClock = LauncherSettings(featureClock = false, featurePhotos = false)
        val ids = LiveTileRegistry.available(noClock).map { it.spec.id }
        assertFalse("clock" in ids)
        assertFalse("photos" in ids)
        assertTrue("battery" in ids)
        assertTrue("calendar" in ids)
        assertFalse(LiveTileRegistry.isEnabled("clock", noClock))
        assertTrue(LiveTileRegistry.isEnabled("battery", noClock))
    }

    @Test
    fun unknownLiveIdStaysAvailableIfRegistered() {
        LiveTileRegistry.register(Dummy("weather", "Wetter"))
        assertTrue(LiveTileRegistry.isEnabled("weather", LauncherSettings(featureClock = false)))
    }
}
