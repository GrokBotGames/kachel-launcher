package de.grokbotgames.kachel.grid

import de.grokbotgames.kachel.data.Tile
import de.grokbotgames.kachel.data.TileKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GridPackerTest {

    private fun tile(
        id: String,
        w: Int,
        h: Int,
        col: Int,
        row: Int,
    ) = Tile(id = id, kind = TileKind.APP, packageName = "x.$id", width = w, height = h, col = col, row = row)

    @Test
    fun occupiesCoversAllCells() {
        val t = tile("a", 2, 3, 1, 2)
        val cells = GridPacker.occupies(t)
        assertEquals(6, cells.size)
        assertTrue((1 to 2) in cells)
        assertTrue((2 to 4) in cells)
        assertFalse((0 to 2) in cells)
        assertFalse((3 to 2) in cells)
    }

    @Test
    fun inBoundsRejectsOverflow() {
        assertTrue(GridPacker.inBounds(4, 0, 2, 1, 6))
        assertFalse(GridPacker.inBounds(5, 0, 2, 1, 6))
        assertFalse(GridPacker.inBounds(-1, 0, 1, 1, 6))
        assertFalse(GridPacker.inBounds(0, -1, 1, 1, 6))
        assertFalse(GridPacker.inBounds(0, 0, 7, 1, 6))
    }

    @Test
    fun firstFitIsTopLeft() {
        val fit = GridPacker.findFirstFit(emptyList(), columns = 6, w = 2, h = 2)
        assertEquals(0 to 0, fit)
    }

    @Test
    fun firstFitSkipsOccupied() {
        val existing = listOf(tile("a", 2, 2, 0, 0))
        val fit = GridPacker.findFirstFit(existing, columns = 6, w = 2, h = 2)
        assertEquals(2 to 0, fit)
    }

    @Test
    fun firstFitWrapsToNextRowWhenRowFull() {
        val existing = listOf(
            tile("a", 4, 2, 0, 0),
            tile("b", 2, 2, 4, 0),
        )
        val fit = GridPacker.findFirstFit(existing, columns = 6, w = 2, h = 2)
        assertEquals(0 to 2, fit)
    }

    @Test
    fun wideTileFindsGap() {
        val existing = listOf(tile("a", 2, 1, 0, 0), tile("b", 2, 1, 4, 0))
        val fit = GridPacker.findFirstFit(existing, columns = 6, w = 2, h = 1)
        assertEquals(2 to 0, fit)
    }

    @Test
    fun tooWideReturnsNull() {
        assertNull(GridPacker.findFirstFit(emptyList(), columns = 6, w = 7, h = 1))
    }

    @Test
    fun placeAtPreferredIfFree() {
        val t = tile("n", 2, 2, 0, 0)
        val result = GridPacker.place(emptyList(), t, columns = 6, col = 2, row = 1)
        val placed = result.single()
        assertEquals(2, placed.col)
        assertEquals(1, placed.row)
    }

    @Test
    fun placeFallsBackWhenPreferredBlocked() {
        val existing = listOf(tile("a", 2, 2, 2, 1))
        val t = tile("n", 2, 2, 0, 0)
        val result = GridPacker.place(existing, t, columns = 6, col = 2, row = 1)
        val placed = result.first { it.id == "n" }
        assertEquals(0, placed.col)
        assertEquals(0, placed.row)
    }

    @Test
    fun placeReplacesSameId() {
        val existing = listOf(tile("a", 2, 2, 0, 0))
        val moved = tile("a", 2, 2, 0, 0)
        val result = GridPacker.place(existing, moved, columns = 6, col = 3, row = 0)
        assertEquals(1, result.size)
        assertEquals(3, result[0].col)
    }

    @Test
    fun compactFillsHoles() {
        val tiles = listOf(
            tile("a", 2, 2, 0, 0),
            tile("b", 2, 2, 0, 4), // Lücke in Zeile 2–3
        )
        val compact = GridPacker.compact(tiles, columns = 6)
        val b = compact.first { it.id == "b" }
        assertEquals(2, b.col) // neben a in Zeile 0, weil 2 Spalten frei
        assertEquals(0, b.row)
    }

    @Test
    fun compactKeepsOrderWhenPacked() {
        val tiles = listOf(
            tile("a", 6, 2, 0, 0),
            tile("b", 2, 2, 0, 2),
            tile("c", 2, 2, 2, 2),
        )
        val compact = GridPacker.compact(tiles, columns = 6)
        assertEquals(0 to 0, compact.first { it.id == "a" }.col to compact.first { it.id == "a" }.row)
        assertEquals(0 to 2, compact.first { it.id == "b" }.col to compact.first { it.id == "b" }.row)
        assertEquals(2 to 2, compact.first { it.id == "c" }.col to compact.first { it.id == "c" }.row)
    }

    @Test
    fun overlapsDetectsIntersection() {
        val a = tile("a", 2, 2, 1, 1)
        val b = tile("b", 2, 2, 2, 2)
        val c = tile("c", 2, 2, 4, 1)
        assertTrue(GridPacker.overlaps(a, b))
        assertFalse(GridPacker.overlaps(a, c))
    }

    @Test
    fun maxRowUsed() {
        val tiles = listOf(tile("a", 2, 2, 0, 0), tile("b", 2, 3, 0, 4))
        assertEquals(7, GridPacker.maxRowUsed(tiles))
        assertEquals(0, GridPacker.maxRowUsed(emptyList()))
    }

    @Test
    fun exceptIdIgnoredInOccupied() {
        val tiles = listOf(tile("a", 2, 2, 0, 0), tile("b", 2, 2, 2, 0))
        val occupied = GridPacker.occupiedCells(tiles, exceptId = "a")
        assertFalse((0 to 0) in occupied)
        assertTrue((2 to 0) in occupied)
    }

    @Test
    fun cellAtMapsRatios() {
        assertEquals(0 to 0, GridPacker.cellAt(0f, 0f, 6, 10))
        assertEquals(5 to 9, GridPacker.cellAt(0.99f, 0.99f, 6, 10))
        assertEquals(3 to 5, GridPacker.cellAt(0.5f, 0.5f, 6, 10))
    }

    @Test
    fun sixByTwoFitsOnSixColumns() {
        val fit = GridPacker.findFirstFit(emptyList(), 6, 6, 2)
        assertNotNull(fit)
        assertEquals(0 to 0, fit)
        val second = GridPacker.findFirstFit(listOf(tile("clock", 6, 2, 0, 0)), 6, 2, 2)
        assertEquals(0 to 2, second)
    }
}
