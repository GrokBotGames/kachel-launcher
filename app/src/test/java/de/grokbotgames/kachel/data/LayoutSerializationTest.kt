package de.grokbotgames.kachel.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LayoutSerializationTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun defaultLayoutRoundtrip() {
        val original = defaultLayout()
        val text = json.encodeToString(original)
        val back = json.decodeFromString<LauncherLayout>(text)
        assertEquals(original.version, back.version)
        assertEquals(1, back.pages.size)
        assertEquals("Start", back.pages[0].name)
        assertEquals(2, back.pages[0].tiles.size)
        val ids = back.pages[0].tiles.map { it.liveId }
        assertTrue("clock" in ids)
        assertTrue("battery" in ids)
        val clock = back.pages[0].tiles.first { it.liveId == "clock" }
        assertEquals(6, clock.width)
        assertEquals(2, clock.height)
    }

    @Test
    fun backupRoundtripIncludesSettings() {
        val backup = BackupFile(
            version = 1,
            exportedAtEpochMs = 1_000L,
            settings = LauncherSettings(columnCount = 5, featureClock = false).toSnapshot(),
            layout = defaultLayout(),
        )
        val text = json.encodeToString(backup)
        val back = json.decodeFromString<BackupFile>(text)
        assertEquals(5, back.settings?.columnCount)
        assertEquals(false, back.settings?.featureClock)
        assertEquals(1_000L, back.exportedAtEpochMs)
        val restored = LauncherSettings.fromSnapshot(back.settings!!)
        assertEquals(5, restored.columnCount)
        assertEquals(false, restored.featureClock)
    }

    @Test
    fun unknownKeysAreIgnored() {
        val raw = """
            {"version":1,"pages":[{"id":"p","name":"Home","tiles":[],"extra":true}],"future":1}
        """.trimIndent()
        val layout = json.decodeFromString<LauncherLayout>(raw)
        assertEquals("Home", layout.pages.single().name)
        assertTrue(layout.pages.single().tiles.isEmpty())
    }

    @Test
    fun settingsSnapshotClampsColumns() {
        val s = LauncherSettings.fromSnapshot(LauncherSettingsSnapshot(columnCount = 99))
        assertEquals(8, s.columnCount)
        val s2 = LauncherSettings.fromSnapshot(LauncherSettingsSnapshot(columnCount = 1))
        assertEquals(4, s2.columnCount)
    }

    @Test
    fun tileSizeLabelsUseTimesSign() {
        assertEquals("2×2", TileSize.S2x2.label)
        assertEquals("6×2", TileSize.of(6, 2).label)
    }
}
