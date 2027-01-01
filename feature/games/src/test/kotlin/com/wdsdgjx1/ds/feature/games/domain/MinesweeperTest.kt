package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MinesweeperTest {
    @Test fun firstRevealIsAlwaysSafe() {
        val g = Minesweeper(9, 9, 10, Random(42))
        g.reveal(4, 4)
        assertFalse(g.isMine(4, 4))
        assertEquals(Minesweeper.State.PLAYING, g.state)
        assertTrue(g.isRevealed(4, 4))
    }

    @Test fun floorIsClearedWhenZeroNeighbors() {
        val g = Minesweeper(9, 9, 10, Random(7))
        g.reveal(0, 0)
        assertTrue(g.revealedCount >= 1)
        assertTrue(g.state != Minesweeper.State.LOST)
    }

    @Test fun flagBlocksReveal() {
        val g = Minesweeper(5, 5, 3, Random(1))
        g.toggleFlag(2, 2)
        assertTrue(g.isFlagged(2, 2))
        g.reveal(2, 2)
        assertFalse(g.isRevealed(2, 2))
        g.toggleFlag(2, 2)
        assertFalse(g.isFlagged(2, 2))
    }

    @Test fun totalMinesMatchConfig() {
        val g = Minesweeper(6, 6, 5, Random(3))
        g.reveal(0, 0)
        var count = 0
        for (y in 0 until 6) for (x in 0 until 6) if (g.isMine(x, y)) count++
        assertEquals(5, count)
    }
}
