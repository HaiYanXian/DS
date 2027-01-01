package com.wdsdgjx1.ds.feature.games.domain

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class XiangqiRulesTest {
    private fun emptyBoard(): IntArray = IntArray(Xiangqi.W * Xiangqi.H)

    private fun put(b: IntArray, x: Int, y: Int, side: Int, type: Int) {
        b[y * Xiangqi.W + x] = Xiangqi.piece(side, type)
    }

    @Test
    fun horseLegBlocked() {
        val g = Xiangqi(Random(1))
        val b = emptyBoard()
        put(b, 4, 9, Xiangqi.RED, Xiangqi.KING)
        put(b, 3, 0, Xiangqi.BLACK, Xiangqi.KING)
        put(b, 4, 5, Xiangqi.RED, Xiangqi.HORSE)
        g.loadState(b, Xiangqi.RED)
        assertTrue(g.isLegalMove(4, 5, 6, 4))
        // 骡马腿：在 (5,5) 放子，则 (6,4)/(6,6) 不可走
        put(b, 5, 5, Xiangqi.BLACK, Xiangqi.PAWN)
        g.loadState(b, Xiangqi.RED)
        assertFalse(g.isLegalMove(4, 5, 6, 4))
        assertFalse(g.isLegalMove(4, 5, 6, 6))
        assertTrue(g.isLegalMove(4, 5, 5, 3))
    }

    @Test
    fun elephantEyeBlockedAndCannotCrossRiver() {
        val g = Xiangqi(Random(1))
        val b = emptyBoard()
        put(b, 4, 9, Xiangqi.RED, Xiangqi.KING)
        put(b, 3, 0, Xiangqi.BLACK, Xiangqi.KING)
        put(b, 4, 7, Xiangqi.RED, Xiangqi.ELEPHANT)
        put(b, 5, 6, Xiangqi.BLACK, Xiangqi.PAWN) // 塞象眼
        g.loadState(b, Xiangqi.RED)
        assertFalse(g.isLegalMove(4, 7, 6, 5))
        // 移开绊脚石后可走
        b[6 * Xiangqi.W + 5] = 0
        g.loadState(b, Xiangqi.RED)
        assertTrue(g.isLegalMove(4, 7, 6, 5))
        // 不过河：底部放象，走到河对岸(y=3)不合法
        val b2 = emptyBoard()
        put(b2, 4, 9, Xiangqi.RED, Xiangqi.KING)
        put(b2, 3, 0, Xiangqi.BLACK, Xiangqi.KING)
        put(b2, 2, 5, Xiangqi.RED, Xiangqi.ELEPHANT)
        g.loadState(b2, Xiangqi.RED)
        assertFalse(g.isLegalMove(2, 5, 4, 3))
    }

    @Test
    fun cannonNeedsScreenToCapture() {
        val g = Xiangqi(Random(1))
        val b = emptyBoard()
        put(b, 4, 9, Xiangqi.RED, Xiangqi.KING)
        put(b, 3, 0, Xiangqi.BLACK, Xiangqi.KING)
        put(b, 0, 5, Xiangqi.RED, Xiangqi.CANNON)
        put(b, 3, 5, Xiangqi.BLACK, Xiangqi.ROOK)
        g.loadState(b, Xiangqi.RED)
        // 无炮架不能吃
        assertFalse(g.isLegalMove(0, 5, 3, 5))
        // 敌方棋子可吃（经炮架）
        assertTrue(g.isLegalMove(0, 5, 5, 5) == false)
        // 中间放炮架后可吃
        put(b, 1, 5, Xiangqi.RED, Xiangqi.PAWN)
        g.loadState(b, Xiangqi.RED)
        assertTrue(g.isLegalMove(0, 5, 3, 5))
        // 不能吃炮架自身
        assertFalse(g.isLegalMove(0, 5, 1, 5))
        // 可沿空列走到空格
        assertTrue(g.isLegalMove(0, 5, 0, 0))
    }

    @Test
    fun kingsFacingAndFlyingGeneral() {
        val g = Xiangqi(Random(1))
        val b = emptyBoard()
        put(b, 4, 9, Xiangqi.RED, Xiangqi.KING)
        put(b, 4, 0, Xiangqi.BLACK, Xiangqi.KING)
        g.loadState(b, Xiangqi.RED)
        // 飞将直接吃对方将
        assertTrue(g.isLegalMove(4, 9, 4, 0))
        assertTrue(g.makeMove(4, 9, 4, 0))
        assertEquals(Xiangqi.RED, g.winner)
        // 中间有子时不能飞将；移开中间子造成将帅照面则非法
        val b2 = emptyBoard()
        put(b2, 4, 9, Xiangqi.RED, Xiangqi.KING)
        put(b2, 4, 0, Xiangqi.BLACK, Xiangqi.KING)
        put(b2, 4, 5, Xiangqi.RED, Xiangqi.ROOK)
        g.loadState(b2, Xiangqi.RED)
        assertFalse(g.isLegalMove(4, 9, 4, 0))
        assertFalse(g.isLegalMove(4, 5, 5, 5)) // 走后将帅照面 → 非法
        assertTrue(g.isLegalMove(4, 5, 4, 4)) // 仍在我方将前，不照面
    }

    @Test
    fun pawnCrossesRiver() {
        val g = Xiangqi(Random(1))
        val b = emptyBoard()
        put(b, 4, 9, Xiangqi.RED, Xiangqi.KING)
        put(b, 3, 0, Xiangqi.BLACK, Xiangqi.KING)
        put(b, 4, 6, Xiangqi.RED, Xiangqi.PAWN)
        g.loadState(b, Xiangqi.RED)
        assertTrue(g.isLegalMove(4, 6, 4, 5))
        assertFalse(g.isLegalMove(4, 6, 5, 6)) // 未过河不能横走
        val b2 = emptyBoard()
        put(b2, 4, 9, Xiangqi.RED, Xiangqi.KING)
        put(b2, 3, 0, Xiangqi.BLACK, Xiangqi.KING)
        put(b2, 4, 4, Xiangqi.RED, Xiangqi.PAWN)
        g.loadState(b2, Xiangqi.RED)
        assertTrue(g.isLegalMove(4, 4, 5, 4))
        assertTrue(g.isLegalMove(4, 4, 4, 3))
        assertFalse(g.isLegalMove(4, 4, 4, 5))
    }

    @Test
    fun aiMoveIsLegalAndRespectsBudget() = runBlocking {
        val g = Xiangqi(Random(2))
        for (level in 1..3) {
            val start = System.nanoTime()
            val mv = g.aiMove(level)
            val ms = (System.nanoTime() - start) / 1_000_000
            assertNotNull(mv)
            assertTrue(g.isLegalMove(mv!!.fromX, mv.fromY, mv.toX, mv.toY))
            if (level == 1) assertTrue("easy took ${ms}ms", ms < 200)
            if (level == 3) assertTrue("master took ${ms}ms", ms < 1200)
        }
    }
}

class TetrisRulesTest {
    @Test
    fun sevenBagContainsEachPieceOnce() {
        val bag = SevenBag.newBag(Random(42))
        assertEquals(7, bag.size)
        assertEquals(Tetris.PieceType.entries.toSet(), bag.toSet())
    }

    @Test
    fun shapesRotationsUnique() {
        for (t in Tetris.PieceType.entries) {
            val rots = Shapes.rotations(t)
            assertTrue(rots.isNotEmpty())
            rots.forEach { assertEquals(4, it.size) }
        }
        assertEquals(1, Shapes.rotations(Tetris.PieceType.O).size)
        assertEquals(2, Shapes.rotations(Tetris.PieceType.I).size)
    }

    @Test
    fun hardDropAndLineClearScores() {
        // 第 19 行除第 0 列外全部填满，竖 I 落在第 0 列 → 消 1 行
        val grid = IntArray(Tetris.COLS * Tetris.ROWS)
        for (x in 1 until Tetris.COLS) grid[(Tetris.ROWS - 1) * Tetris.COLS + x] = 1
        val t = Tetris(Random(1), grid, 0, 0, initialPiece = Tetris.PieceType.I)
        t.rotate()
        while (t.moveLeft()) { /* 移到最左 */ }
        val before = t.score
        t.hardDrop()
        assertEquals(1, t.lines)
        assertTrue(t.score > before + 50)
        assertTrue(t.lastCleared == 1)
    }

    @Test
    fun gravityAndLockDelay() {
        val g = Tetris(Random(3))
        val startY = g.active!!.y
        g.update(1000)
        assertTrue(g.active!!.y > startY || g.status == Tetris.Status.GAME_OVER)
        var guard = 0
        while (g.status == Tetris.Status.RUNNING && guard < 200) { g.update(1000); guard++ }
        assertTrue(guard < 200)
    }

    @Test
    fun exportRestoreRoundTrip() {
        val g = Tetris(Random(4))
        g.softDrop()
        val state = g.exportState()
        val r = Tetris.restore(state, Random(4))
        assertNotNull(r)
        assertEquals(g.score, r!!.score)
        assertEquals(g.grid.toList(), r.grid.toList())
    }
}

class HuarongPuzzleTest {
    @Test
    fun scrambleFromGoalIsSolvableAndNotSolved() {
        for (size in 3..4) {
            val p = HuarongPuzzle(size, Random(size.toLong()))
            assertFalse(p.isSolved())
            assertTrue("size=$size should be solvable", p.isSolvable())
            assertTrue(p.tiles.any { it == 0 })
        }
    }

    @Test
    fun singleScrambleMoveCanBeUndoneToGoal() {
        val p = HuarongPuzzle(3, Random(7), scrambleSteps = 1)
        val blank = p.blankIndex()
        assertTrue(p.moveAt(8) || p.moveAt(blank))
        assertTrue(p.isSolved())
    }

    @Test
    fun nonAdjacentMoveRejected() {
        val p = HuarongPuzzle(4, Random(1))
        val blank = p.blankIndex()
        val nonAdjacent = (0 until 16).first { it != blank && it !in p.neighborsOf(blank) }
        assertFalse(p.moveAt(nonAdjacent))
        assertTrue(p.moveAt(p.neighborsOf(blank).first()))
        assertEquals(1, p.moves)
    }
}

class Game2048SpecTest {
    @Test
    fun invalidMoveDoesNotPushUndo_andUndoToFirstStep() {
        // 第一行已无法向左合并
        val board = listOf(2, 4, 8, 16, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
        val g = Game2048(Random(1), board, 0)
        assertFalse(g.move(Game2048.Direction.LEFT))
        assertEquals(0, g.undoCount())
        val g2 = Game2048(Random(1))
        var steps = 0
        while (steps < 5) {
            val d = Game2048.Direction.entries[steps % 4]
            if (g2.move(d)) steps++
        }
        assertTrue(g2.undoCount() >= 5)
        while (g2.canUndo()) g2.undo()
        assertEquals(0, g2.score)
        assertFalse(g2.canUndo())
    }

    @Test
    fun winAt2048_canContinueTo4096() {
        val board = listOf(1024, 1024, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
        val g = Game2048(Random(1), board, 0)
        assertTrue(g.move(Game2048.Direction.LEFT))
        assertEquals(2048, g.maxTile)
        assertTrue(g.winPending)
        g.continueAfterWin()
        assertFalse(g.winPending)
        // 4096+ 继续合并
        val b2 = ArrayList<Int>(List(16) { 0 })
        b2[0] = 2048; b2[1] = 2048
        g.tiles // no-op
        val g2 = Game2048(Random(1), b2.toList(), 0, 4, initialWonAcknowledged = true)
        assertTrue(g2.move(Game2048.Direction.LEFT))
        assertEquals(4096, g2.maxTile)
    }

    @Test
    fun exportRestoreKeepsBoardAndScore() {
        val g = Game2048(Random(9))
        g.move(Game2048.Direction.LEFT)
        g.move(Game2048.Direction.DOWN)
        val r = Game2048.restore(g.exportState(), Random(9))
        assertNotNull(r)
        assertEquals(g.tiles, r!!.tiles)
        assertEquals(g.score, r.score)
    }
}

class SudokuRulesTest {
    @Test
    fun conflictsDetectRowColumnBoxDuplicates() {
        val cells = MutableList(81) { 0 }
        cells[0] = 5; cells[1] = 5
        assertEquals(setOf(0, 1), SudokuRules.conflicts(cells))
        cells[1] = 0; cells[9] = 5
        assertEquals(setOf(0, 9), SudokuRules.conflicts(cells))
        cells[9] = 0; cells[10] = 5
        assertEquals(setOf(0, 10), SudokuRules.conflicts(cells))
    }

    @Test
    fun hintAndCompletion() {
        val givens = List(81) { 0 }
        val solution = List(81) { 1 }
        val user = MutableList(81) { 0 }
        assertEquals(0, SudokuRules.hintIndex(givens, user, solution))
        user[0] = 1
        assertEquals(1, SudokuRules.hintIndex(givens, user, solution))
        assertFalse(SudokuRules.isComplete(givens))
    }
}