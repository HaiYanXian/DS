package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Game2048Test {
    private fun board(vararg rows: IntArray): List<Int> = rows.flatMap { it.toList() }

    @Test fun mergeLeftAddsScore() {
        val g = Game2048(Random(1), board(intArrayOf(2, 2, 0, 0), intArrayOf(0, 0, 0, 0), intArrayOf(0, 0, 0, 0), intArrayOf(0, 0, 0, 0)))
        assertTrue(g.move(Game2048.Direction.LEFT))
        assertEquals(4, g.score)
        assertTrue(g.tiles.contains(4))
    }

    @Test fun invalidMoveDoesNotConsumeUndo() {
        val full = board(
            intArrayOf(2, 4, 2, 4), intArrayOf(4, 2, 4, 2),
            intArrayOf(2, 4, 2, 4), intArrayOf(4, 2, 4, 2),
        )
        val g = Game2048(Random(1), full)
        assertFalse(g.move(Game2048.Direction.LEFT))
        assertFalse(g.canUndo())
    }

    @Test fun undoReturnsToPreviousStateAndCanUndoToStart() {
        val initial = board(
            intArrayOf(2, 2, 0, 0), intArrayOf(0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0), intArrayOf(0, 0, 0, 0),
        )
        val g = Game2048(Random(7), initial)
        assertTrue(g.move(Game2048.Direction.LEFT))
        assertTrue(g.move(Game2048.Direction.DOWN))
        assertTrue(g.undo())
        assertTrue(g.undo())
        assertEquals(initial, g.tiles)
        assertEquals(0, g.score)
        assertFalse(g.undo())
    }

    @Test fun spawnsTwoTilesOnNewGame() {
        val g = Game2048(Random(3))
        assertEquals(2, g.tiles.count { it != 0 })
    }
}
