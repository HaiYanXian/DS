package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 各小游戏存档（exportState / restore）往返测试。 */
class GameSaveRoundTripTest {

    @Test
    fun minesweeperSaveRoundTrip() {
        val g = Minesweeper(12, 12, 24, Random(7))
        g.reveal(0, 0)
        g.toggleFlag(5, 5)
        val state = g.exportState()
        val r = Minesweeper.restore(state)
        assertNotNull(r)
        r!!
        assertEquals(12, r.width)
        assertEquals(24, r.mineCount)
        assertEquals(g.revealedCount, r.revealedCount)
        assertEquals(g.isRevealed(0, 0), r.isRevealed(0, 0))
        assertTrue(r.isFlagged(5, 5))
        assertEquals(g.state, r.state)
        // 恢复后继续翻开不应重新布雷
        assertEquals(g.isMine(3, 3), r.isMine(3, 3))
    }

    @Test
    fun gomokuSaveRoundTrip() {
        val g = Gomoku(15, Random(1))
        g.place(7, 7, 1)
        g.place(8, 8, 2)
        val r = Gomoku.restore(g.exportState())
        assertNotNull(r)
        r!!
        assertEquals(15, r.size)
        for (i in g.board.indices) assertEquals(g.board[i], r.board[i])
        assertEquals(g.current, r.current)
        assertEquals(g.winner, r.winner)
    }

    @Test
    fun huarongSaveRoundTrip() {
        val p = HuarongPuzzle(4, Random(3))
        val blank = p.blankIndex()
        p.moveAt(p.neighborsOf(blank).first())
        val r = HuarongPuzzle.restore(p.exportState())
        assertNotNull(r)
        r!!
        assertEquals(4, r.size)
        assertEquals(p.moves, r.moves)
        for (i in p.tiles.indices) assertEquals(p.tiles[i], r.tiles[i])
        assertEquals(p.isSolvable(), r.isSolvable())
    }

    @Test
    fun sudokuSaveRoundTrip() {
        val givens = List(81) { i -> if (i == 0) 2 else 0 }
        val user = List(81) { i -> if (i == 1) 7 else 0 }
        val solution = List(81) { i -> (i % 9) + 1 }
        val state = SudokuSave.encode(3, givens, user, solution)
        val d = SudokuSave.decode(state)
        assertNotNull(d)
        d!!
        assertEquals(3, d.difficulty)
        assertEquals(givens, d.givens)
        assertEquals(user, d.user)
        assertEquals(solution, d.solution)
        assertNull(SudokuSave.decode("bad"))
        assertNull(SudokuSave.decode("v1|2|short|short|short"))
    }

    @Test
    fun game2048ChallengeSizeRoundTrip() {
        val g = Game2048(random = Random(5), size = 5)
        assertEquals(25, g.tiles.size)
        val r = Game2048.restore(g.exportState())
        assertNotNull(r)
        assertEquals(5, r!!.size)
        assertEquals(g.tiles, r.tiles)
    }
}
