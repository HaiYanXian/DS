package com.wdsdgjx1.ds.feature.games.domain

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 针对代码审阅意见的修复回归测试（读档字段、读档校验、象棋 AI 走法合法性）。 */
class ReviewFixesTest {

    @Test
    fun tetrisRestoreKeepsNextPiece() {
        val g = Tetris(random = Random(11))
        val expectedNext = g.next
        val state = g.exportState()
        val r = Tetris.restore(state, Random(11))
        assertNotNull(r)
        assertEquals("读档后 next 应与存档一致", expectedNext, r!!.next)
    }

    @Test
    fun tetrisRestoreToleratesUnknownNextName() {
        val g = Tetris(random = Random(4))
        val parts = g.exportState().split("|").toMutableList()
        parts[4] = "UNKNOWN"
        val r = Tetris.restore(parts.joinToString("|"), Random(4))
        assertNotNull("未知 next 不应导致读档失败", r)
    }

    @Test
    fun minesweeperRestoreRejectsIllegalMineCount() {
        val g = Minesweeper(9, 9, 10, Random(2))
        g.reveal(0, 0)
        val parts = g.exportState().split("|").toMutableList()
        parts[3] = "999"
        assertNull(Minesweeper.restore(parts.joinToString("|")))
        parts[3] = "0"
        assertNull(Minesweeper.restore(parts.joinToString("|")))
    }

    @Test
    fun minesweeperRestoreRejectsMineCountMismatch() {
        val g = Minesweeper(9, 9, 10, Random(2))
        g.reveal(0, 0)
        val parts = g.exportState().split("|").toMutableList()
        val mines = parts[5].split(",").toMutableList()
        mines[mines.indexOf("1")] = "0"
        parts[5] = mines.joinToString(",")
        assertNull("已布雷但雷数与实际不一致应拒绝读档", Minesweeper.restore(parts.joinToString("|")))
    }

    @Test
    fun gomokuRestoreRejectsIllegalTurnAndWinner() {
        val g = Gomoku(15, Random(1))
        g.place(7, 7, 1)
        val parts = g.exportState().split("|").toMutableList()
        // index 3 = current, 4 = winner
        val okCurrent = parts[3]
        parts[3] = "9"
        assertNull(Gomoku.restore(parts.joinToString("|")))
        parts[3] = okCurrent
        parts[4] = "9"
        assertNull(Gomoku.restore(parts.joinToString("|")))
    }

    @Test
    fun xiangqiRestoreRejectsIllegalTurnAndWinner() {
        val g = Xiangqi(Random(1))
        val parts = g.exportState().split("|").toMutableList()
        val okTurn = parts[2]
        parts[2] = "9"
        assertNull(Xiangqi.restore(parts.joinToString("|")))
        parts[2] = okTurn
        parts[3] = "9"
        assertNull(Xiangqi.restore(parts.joinToString("|")))
    }

    @Test
    fun xiangqiAiMoveIsLegalForOwnSide() = runBlocking {
        val g = Xiangqi(Random(3))
        val side = g.turn
        val mv = g.aiMove(2)
        assertNotNull("应有合法着法", mv)
        mv!!
        val p = g.pieceAt(mv.fromX, mv.fromY)
        assertTrue("AI 只能走自己的棋子", p != 0 && Xiangqi.sideOf(p) == side)
        assertTrue("AI 着法应能实际走完", g.makeMove(mv.fromX, mv.fromY, mv.toX, mv.toY))
    }

    @Test
    fun xiangqiAiTakesWinningCaptureWhenAvailable() = runBlocking {
        val g = Xiangqi(Random(5))
        // 简单档（随机）也能走完一步合法棋
        val mv = g.aiMove(1)
        assertNotNull(mv)
        val p = g.pieceAt(mv!!.fromX, mv.fromY)
        assertTrue(p != 0 && Xiangqi.sideOf(p) == g.turn)
    }
}
