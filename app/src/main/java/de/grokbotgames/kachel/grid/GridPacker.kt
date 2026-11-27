package de.grokbotgames.kachel.grid

import de.grokbotgames.kachel.data.Tile

/**
 * Packt Kacheln auf ein festes Spaltenraster. Reine Logik, damit sie ohne Android
 * getestet werden kann.
 */
object GridPacker {

    fun occupies(tile: Tile): Set<Pair<Int, Int>> {
        val cells = LinkedHashSet<Pair<Int, Int>>()
        val w = tile.width.coerceAtLeast(1)
        val h = tile.height.coerceAtLeast(1)
        for (x in tile.col until tile.col + w) {
            for (y in tile.row until tile.row + h) {
                cells += x to y
            }
        }
        return cells
    }

    fun occupiedCells(tiles: Iterable<Tile>, exceptId: String? = null): Set<Pair<Int, Int>> {
        val cells = LinkedHashSet<Pair<Int, Int>>()
        for (t in tiles) {
            if (t.id == exceptId) continue
            cells += occupies(t)
        }
        return cells
    }

    fun inBounds(col: Int, row: Int, w: Int, h: Int, columns: Int): Boolean {
        if (col < 0 || row < 0) return false
        if (w < 1 || h < 1) return false
        if (columns < 1) return false
        if (col + w > columns) return false
        return true
    }

    fun isFree(
        occupied: Set<Pair<Int, Int>>,
        col: Int,
        row: Int,
        w: Int,
        h: Int,
        columns: Int,
    ): Boolean {
        if (!inBounds(col, row, w, h, columns)) return false
        for (x in col until col + w) {
            for (y in row until row + h) {
                if ((x to y) in occupied) return false
            }
        }
        return true
    }

    fun findFirstFit(
        tiles: Iterable<Tile>,
        columns: Int,
        w: Int,
        h: Int,
        exceptId: String? = null,
        maxRows: Int = 200,
    ): Pair<Int, Int>? {
        if (w > columns || w < 1 || h < 1) return null
        val occupied = occupiedCells(tiles, exceptId)
        for (row in 0 until maxRows) {
            for (col in 0..(columns - w)) {
                if (isFree(occupied, col, row, w, h, columns)) return col to row
            }
        }
        return null
    }

    /**
     * Platziert [tile] an (col,row), falls frei, sonst am ersten freien Platz.
     * Gibt die neue Liste zurück; bei komplettem Misserfolg die unveränderte Liste.
     */
    fun place(
        tiles: List<Tile>,
        tile: Tile,
        columns: Int,
        col: Int? = null,
        row: Int? = null,
    ): List<Tile> {
        val others = tiles.filter { it.id != tile.id }
        val placed = if (col != null && row != null &&
            isFree(occupiedCells(others), col, row, tile.width, tile.height, columns)
        ) {
            tile.copy(col = col, row = row)
        } else {
            val fit = findFirstFit(others, columns, tile.width, tile.height) ?: return tiles
            tile.copy(col = fit.first, row = fit.second)
        }
        return others + placed
    }

    /**
     * Automatisches Nachrücken: Kacheln von oben nach unten, links nach rechts
     * fest neu packen, ohne Lücken soweit möglich (Reihenfolge bleibt).
     */
    fun compact(tiles: List<Tile>, columns: Int): List<Tile> {
        val sorted = tiles.sortedWith(compareBy<Tile> { it.row }.thenBy { it.col }.thenBy { it.id })
        val result = ArrayList<Tile>(sorted.size)
        for (t in sorted) {
            val fit = findFirstFit(result, columns, t.width, t.height) ?: continue
            result += t.copy(col = fit.first, row = fit.second)
        }
        return result
    }

    fun maxRowUsed(tiles: Iterable<Tile>): Int =
        tiles.maxOfOrNull { it.row + it.height.coerceAtLeast(1) } ?: 0

    fun overlaps(a: Tile, b: Tile): Boolean =
        occupies(a).any { it in occupies(b) }

    /**
     * Findet die Zelle unter einem Punkt im Raster (für Drag & Drop).
     */
    fun cellAt(xRatio: Float, yRatio: Float, columns: Int, rows: Int): Pair<Int, Int> {
        val col = (xRatio * columns).toInt().coerceIn(0, (columns - 1).coerceAtLeast(0))
        val row = (yRatio * rows).toInt().coerceIn(0, (rows - 1).coerceAtLeast(0))
        return col to row
    }
}
