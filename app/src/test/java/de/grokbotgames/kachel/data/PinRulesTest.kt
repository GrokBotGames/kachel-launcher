package de.grokbotgames.kachel.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinRulesTest {

    private fun app(pkg: String, activity: String, id: String = pkg) = Tile(
        id = id,
        kind = TileKind.APP,
        packageName = pkg,
        activityName = activity,
        width = 2,
        height = 2,
    )

    private fun live(liveId: String, id: String = liveId) = Tile(
        id = id,
        kind = TileKind.LIVE,
        liveId = liveId,
        width = 2,
        height = 2,
    )

    @Test
    fun detectsDuplicateAppOnSamePage() {
        val page = TilePage("p1", "Start", listOf(app("com.android.chrome", "c.Main")))
        assertTrue(PinRules.hasApp(page, "com.android.chrome", "c.Main"))
        assertFalse(PinRules.hasApp(page, "com.android.chrome", "other.Main"))
        assertFalse(PinRules.hasApp(page, "com.android.camera2", "c.Main"))
    }

    @Test
    fun detectsDuplicateLiveTile() {
        val page = TilePage("p1", "Start", listOf(live("grok"), live("clock")))
        assertTrue(PinRules.hasLive(page, "grok"))
        assertFalse(PinRules.hasLive(page, "battery"))
    }

    @Test
    fun looksUpPageInLayout() {
        val layout = LauncherLayout(
            pages = listOf(
                TilePage("home", "Start", listOf(app("a.b", "a.b.C"), live("clock"))),
                TilePage("two", "Zwei", emptyList()),
            ),
        )
        assertTrue(PinRules.hasApp(layout, "home", "a.b", "a.b.C"))
        assertFalse(PinRules.hasApp(layout, "two", "a.b", "a.b.C"))
        assertTrue(PinRules.hasLive(layout, "home", "clock"))
        assertFalse(PinRules.hasLive(layout, "two", "clock"))
        assertFalse(PinRules.hasApp(layout, "missing", "a.b", "a.b.C"))
    }
}
