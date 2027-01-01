package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GomokuSudokuTest {
    @Test fun gomokuDetectsFiveInRow() {
        val g = Gomoku(15, Random(1))
        for (x in 3..6) assertTrue(g.place(x, 7, 1))
        assertTrue(g.place(7, 7, 1))
        assertEquals(1, g.winner)
        assertFalse(g.place(0, 0, 2))
    }

    @Test fun gomokuAiMoveDoesNotTouchBoard() {
        // AI 试算必须在副本上进行，否则 UI 线程会读到临时棋子而闪烁
        val g = Gomoku(15, Random(3))
        g.place(7, 7, 1)
        g.place(8, 8, 2)
        val before = g.board.toList()
        repeat(3) { assertNotNull(g.aiMove(3)) }
        assertEquals(before, g.board.toList())
    }

    @Test fun gomokuRejectsOccupiedCell() {
        val g = Gomoku(15, Random(1))
        assertTrue(g.place(7, 7, 1))
        assertFalse(g.place(7, 7, 2))
    }

    @Test fun gomokuAiBlocksFour() {
        val g = Gomoku(15, Random(2))
        // 玩家四连（3,7)-(6,7)，AI 应封堵 7,7 或 2,7
        for (x in 3..6) g.place(x, 7, 1)
        val mv = g.aiMove(3)
        assertNotNull(mv)
        val (x, y) = mv!!
        assertTrue(y == 7 && (x == 7 || x == 2))
    }

    @Test fun sudokuSolutionIsValidAndUnique() = runBlocking {
        val p = SudokuGenerator.generate(difficulty = 1, random = Random(5))
        // 解有效
        for (r in 0 until 9) {
            assertEquals((1..9).toSet(), (0 until 9).map { p.solution[r * 9 + it] }.toSet())
            assertEquals((1..9).toSet(), (0 until 9).map { p.solution[it * 9 + r] }.toSet())
        }
        // 已知格与解一致
        for (i in 0 until 81) if (p.givens[i] != 0) assertEquals(p.solution[i], p.givens[i])
        // 唯一解
        assertEquals(1, SudokuGenerator.countSolutions(p.givens.toIntArray(), 2))
        // 留格数（简单档 40）
        assertTrue(p.givens.count { it != 0 } >= 36)
    }
}
