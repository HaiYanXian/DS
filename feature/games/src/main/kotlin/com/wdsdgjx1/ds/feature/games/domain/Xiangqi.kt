package com.wdsdgjx1.ds.feature.games.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.random.Random

/**
 * 中国象棋（9×10）纯 Kotlin 规则：蹩马腿、塞象眼、炮翻山、将帅照面（飞将）、过河兵、困毙。
 * AI：入门=随机；中等/大师=Negamax+Alpha-Beta 迭代加深，在 Dispatchers.Default 运行并带时间上限（中等 180ms，大师 950ms）。
 * 说明：本实现为简化棋规（允许不考虑自将的自走子，但禁止走后将帅照面）；胜负以吃将或困毙判定。
 */
class Xiangqi(private val random: Random = Random.Default) {
    data class Move(val fromX: Int, val fromY: Int, val toX: Int, val toY: Int)

    private data class UndoEntry(val move: Move, val moved: Int, val captured: Int, val prevTurn: Int, val prevWinner: Int)

    var board: IntArray = initialBoard()
        private set
    var turn: Int = RED
        private set
    /** 0 进行中 / 1 红胜 / 2 黑胜 */
    var winner: Int = 0
        private set

    private val history = ArrayList<UndoEntry>()

    fun reset() {
        board = initialBoard()
        turn = RED
        winner = 0
        history.clear()
    }

    /** 载入自定义局面（用于存档恢复与测试）。 */
    fun loadState(cells: IntArray, side: Int, winnerValue: Int = 0) {
        require(cells.size == W * H)
        board = cells.copyOf()
        turn = side
        winner = winnerValue
        history.clear()
    }

    /** 序列化局面（存档）：v1|board csv|turn|winner */
    fun exportState(): String = "v1|${board.joinToString(",")}|$turn|$winner"

    fun pieceAt(x: Int, y: Int): Int = if (x in 0 until W && y in 0 until H) board[y * W + x] else 0

    fun isLegalMove(fromX: Int, fromY: Int, toX: Int, toY: Int): Boolean =
        isLegalOn(board, Move(fromX, fromY, toX, toY), turn)

    fun legalMoves(): List<Move> = legalMovesOn(board, turn)

    fun makeMove(fromX: Int, fromY: Int, toX: Int, toY: Int): Boolean {
        if (winner != 0) return false
        val m = Move(fromX, fromY, toX, toY)
        if (!isLegalOn(board, m, turn)) return false
        val captured = board[m.toY * W + m.toX]
        val moved = board[m.fromY * W + m.fromX]
        history.add(UndoEntry(m, moved, captured, turn, winner))
        applyMut(board, m)
        val movedType = typeOf(board[m.toY * W + m.toX])
        if (typeOf(captured) == KING) {
            winner = turn
        } else {
            turn = 3 - turn
            if (legalMovesOn(board, turn).isEmpty()) winner = 3 - turn
        }
        return true
    }

    fun canUndo(): Boolean = history.isNotEmpty()

    /** 撤销一步。 */
    fun undo(): Boolean {
        val e = history.removeLastOrNull() ?: return false
        val m = e.move
        board[m.fromY * W + m.fromX] = e.moved
        board[m.toY * W + m.toX] = e.captured
        turn = e.prevTurn
        winner = e.prevWinner
        return true
    }

    /** AI 落子（挂起函数，Dispatchers.Default，可取消，带时间上限）。 */
    suspend fun aiMove(level: Int): Move? = withContext(Dispatchers.Default) {
        if (winner != 0) return@withContext null
        val side = turn
        val moves = legalMovesOn(board, side)
        if (moves.isEmpty()) return@withContext null
        if (level <= 1) return@withContext moves[random.nextInt(moves.size)]
        val budgetNs = if (level >= 3) 950_000_000L else 180_000_000L
        val deadline = System.nanoTime() + budgetNs
        val maxDepth = if (level >= 3) 4 else 2
        var best = moves[0]
        for (depth in 1..maxDepth) {
            if (System.nanoTime() > deadline) break
            var depthBest = best
            // 标准根节点 alpha-beta：维护 alpha，子节点窗口为 (-beta, -alpha) = (-WIN_SCORE, -alpha)
            var alpha = -WIN_SCORE
            var aborted = false
            for (m in orderMoves(board, moves)) {
                coroutineContext.ensureActive()
                if (System.nanoTime() > deadline) { aborted = true; break }
                val cap = board[m.toY * W + m.toX]
                val nb = applyCopy(board, m)
                val score = if (typeOf(cap) == KING) {
                    WIN_SCORE
                } else {
                    -negamax(nb, 3 - side, depth - 1, -WIN_SCORE, -alpha, deadline)
                }
                if (score > alpha) {
                    alpha = score
                    depthBest = m
                }
            }
            if (!aborted) best = depthBest else break
            if (alpha >= WIN_SCORE - 1000) break
        }
        best
    }

    private fun negamax(b: IntArray, side: Int, depth: Int, alpha0: Int, beta: Int, deadline: Long): Int {
        var alpha = alpha0
        if (System.nanoTime() > deadline) return evaluate(b, side)
        val moves = legalMovesOn(b, side)
        if (moves.isEmpty()) return -WIN_SCORE
        if (depth <= 0) return evaluate(b, side)
        var best = Int.MIN_VALUE / 2
        for (m in orderMoves(b, moves)) {
            if (System.nanoTime() > deadline) break
            val cap = b[m.toY * W + m.toX]
            val nb = applyCopy(b, m)
            val score = if (typeOf(cap) == KING) {
                WIN_SCORE
            } else {
                -negamax(nb, 3 - side, depth - 1, -beta, -alpha, deadline)
            }
            if (score > best) best = score
            if (best > alpha) alpha = best
            if (alpha >= beta) break
        }
        return best
    }

    private fun orderMoves(b: IntArray, moves: List<Move>): List<Move> =
        moves.sortedByDescending { m ->
            val t = b[m.toY * W + m.toX]
            if (t == 0) 0 else VALUES[typeOf(t)] ?: 0
        }

    private fun evaluate(b: IntArray, side: Int): Int {
        var s = 0
        for (i in b.indices) {
            val p = b[i]
            if (p == 0) continue
            val t = typeOf(p)
            var v = VALUES[t] ?: 0
            if (t == PAWN) {
                val y = i / W
                val crossed = (sideOf(p) == RED && y <= 4) || (sideOf(p) == BLACK && y >= 5)
                if (crossed) v += 40
            }
            s += if (sideOf(p) == side) v else -v
        }
        return s
    }

    companion object {
        const val W = 9
        const val H = 10
        const val RED = 1
        const val BLACK = 2
        const val KING = 1
        const val ADVISOR = 2
        const val ELEPHANT = 3
        const val HORSE = 4
        const val ROOK = 5
        const val CANNON = 6
        const val PAWN = 7
        private const val WIN_SCORE = 1_000_000
        private val VALUES = intArrayOf(0, 30_000, 220, 220, 420, 900, 480, 120)

        fun piece(side: Int, type: Int): Int = side * 10 + type
        fun sideOf(p: Int): Int = if (p == 0) 0 else p / 10
        fun typeOf(p: Int): Int = p % 10

        fun initialBoard(): IntArray {
            val b = IntArray(W * H)
            fun put(x: Int, y: Int, side: Int, type: Int) { b[y * W + x] = piece(side, type) }
            val back = intArrayOf(ROOK, HORSE, ELEPHANT, ADVISOR, KING, ADVISOR, ELEPHANT, HORSE, ROOK)
            for (x in 0 until W) {
                put(x, 0, BLACK, back[x])
                put(x, 9, RED, back[x])
            }
            put(1, 2, BLACK, CANNON); put(7, 2, BLACK, CANNON)
            put(1, 7, RED, CANNON); put(7, 7, RED, CANNON)
            for (x in intArrayOf(0, 2, 4, 6, 8)) {
                put(x, 3, BLACK, PAWN)
                put(x, 6, RED, PAWN)
            }
            return b
        }

        private fun inBoard(x: Int, y: Int) = x in 0 until W && y in 0 until H

        private fun inPalace(side: Int, x: Int, y: Int): Boolean =
            x in 3..5 && if (side == RED) y in 7..9 else y in 0..2

        private fun kingsFacing(b: IntArray): Boolean {
            var rx = -1; var ry = -1; var bx = -1; var by = -1
            for (y in 0 until H) for (x in 0 until W) {
                val p = b[y * W + x]
                if (typeOf(p) == KING && sideOf(p) != 0) {
                    if (sideOf(p) == RED) { rx = x; ry = y } else { bx = x; by = y }
                }
            }
            if (rx < 0 || bx < 0 || rx != bx) return false
            for (y in minOf(ry, by) + 1 until maxOf(ry, by)) if (b[y * W + rx] != 0) return false
            return true
        }

        private fun applyMut(b: IntArray, m: Move) {
            val p = b[m.fromY * W + m.fromX]
            b[m.fromY * W + m.fromX] = 0
            b[m.toY * W + m.toX] = p
        }

        private fun applyCopy(b: IntArray, m: Move): IntArray {
            val nb = b.copyOf()
            applyMut(nb, m)
            return nb
        }

        private fun pseudoMoves(b: IntArray, x: Int, y: Int, side: Int): List<Move> {
            val p = b[y * W + x]
            if (p == 0 || sideOf(p) != side) return emptyList()
            val res = ArrayList<Move>()
            fun add(tx: Int, ty: Int) {
                if (!inBoard(tx, ty)) return
                val t = b[ty * W + tx]
                if (t == 0 || sideOf(t) != side) res.add(Move(x, y, tx, ty))
            }
            when (typeOf(p)) {
                KING -> {
                    for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                        val nx = x + dx; val ny = y + dy
                        if (inPalace(side, nx, ny)) add(nx, ny)
                    }
                    // 飞将：同列照面时帥/將可直接越过空列吃对方将帅
                    val enemyPalaceY = if (side == RED) 0..2 else 7..9
                    for (ny in enemyPalaceY) {
                        val t = b[ny * W + x]
                        if (typeOf(t) == KING && sideOf(t) != side) {
                            var clear = true
                            for (yy in minOf(y, ny) + 1 until maxOf(y, ny)) if (b[yy * W + x] != 0) { clear = false; break }
                            if (clear) res.add(Move(x, y, x, ny))
                        }
                    }
                }
                ADVISOR -> {
                    for ((dx, dy) in listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)) {
                        val nx = x + dx; val ny = y + dy
                        if (inPalace(side, nx, ny)) add(nx, ny)
                    }
                }
                ELEPHANT -> {
                    for ((dx, dy) in listOf(2 to 2, 2 to -2, -2 to 2, -2 to -2)) {
                        val nx = x + dx; val ny = y + dy
                        if (!inBoard(nx, ny)) continue
                        // 塞象眼
                        if (b[(y + dy / 2) * W + (x + dx / 2)] != 0) continue
                        // 不过河
                        if (side == RED && ny < 5) continue
                        if (side == BLACK && ny > 4) continue
                        add(nx, ny)
                    }
                }
                HORSE -> {
                    val cands = listOf(
                        Triple(2, 1, 1 to 0), Triple(2, -1, 1 to 0),
                        Triple(-2, 1, -1 to 0), Triple(-2, -1, -1 to 0),
                        Triple(1, 2, 0 to 1), Triple(-1, 2, 0 to 1),
                        Triple(1, -2, 0 to -1), Triple(-1, -2, 0 to -1),
                    )
                    for ((dx, dy, leg) in cands) {
                        val lx = x + leg.first
                        val ly = y + leg.second
                        // 蹼马腿：先确认蹼腿位在棋盘内，再判占位
                        if (!inBoard(lx, ly)) continue
                        if (b[ly * W + lx] != 0) continue
                        add(x + dx, y + dy)
                    }
                }
                ROOK -> {
                    for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                        var nx = x + dx; var ny = y + dy
                        while (inBoard(nx, ny)) {
                            val t = b[ny * W + nx]
                            if (t == 0) {
                                res.add(Move(x, y, nx, ny))
                            } else {
                                if (sideOf(t) != side) res.add(Move(x, y, nx, ny))
                                break
                            }
                            nx += dx; ny += dy
                        }
                    }
                }
                CANNON -> {
                    for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                        var nx = x + dx; var ny = y + dy
                        // 炮翻山：先直行空格；越过一个棋子后首个棋子可吃
                        while (inBoard(nx, ny) && b[ny * W + nx] == 0) {
                            res.add(Move(x, y, nx, ny))
                            nx += dx; ny += dy
                        }
                        if (!inBoard(nx, ny)) continue
                        // 跳过炮架
                        nx += dx; ny += dy
                        while (inBoard(nx, ny)) {
                            val t = b[ny * W + nx]
                            if (t != 0) {
                                if (sideOf(t) != side) res.add(Move(x, y, nx, ny))
                                break
                            }
                            nx += dx; ny += dy
                        }
                    }
                }
                PAWN -> {
                    val fy = if (side == RED) -1 else 1
                    add(x, y + fy)
                    val crossed = if (side == RED) y <= 4 else y >= 5
                    if (crossed) {
                        add(x - 1, y); add(x + 1, y)
                    }
                }
            }
            return res
        }

        fun isLegalOn(b: IntArray, m: Move, side: Int): Boolean {
            if (!inBoard(m.fromX, m.fromY) || !inBoard(m.toX, m.toY)) return false
            val p = b[m.fromY * W + m.fromX]
            if (p == 0 || sideOf(p) != side) return false
            val t = b[m.toY * W + m.toX]
            if (t != 0 && sideOf(t) == side) return false
            if (pseudoMoves(b, m.fromX, m.fromY, side).none { it == m }) return false
            val nb = applyCopy(b, m)
            if (typeOf(t) == KING && sideOf(t) != side) return true
            return !kingsFacing(nb)
        }

        fun legalMovesOn(b: IntArray, side: Int): List<Move> {
            val res = ArrayList<Move>()
            for (y in 0 until H) for (x in 0 until W) {
                val p = b[y * W + x]
                if (p == 0 || sideOf(p) != side) continue
                for (m in pseudoMoves(b, x, y, side)) {
                    val t = b[m.toY * W + m.toX]
                    if (typeOf(t) == KING && sideOf(t) != side) { res.add(m); continue }
                    val nb = applyCopy(b, m)
                    if (!kingsFacing(nb)) res.add(m)
                }
            }
            return res
        }

        fun restore(state: String, random: Random = Random.Default): Xiangqi? = runCatching {
            val parts = state.split("|")
            if (parts.size < 4 || parts[0] != "v1") return null
            val cells = parts[1].split(",").map { it.toInt() }.toIntArray()
            if (cells.size != W * H) return null
            val side = parts[2].toInt()
            val winnerValue = parts[3].toInt()
            if (side != BLACK && side != RED) return null
            if (winnerValue != 0 && winnerValue != BLACK && winnerValue != RED) return null
            Xiangqi(random).also { it.loadState(cells, side, winnerValue) }
        }.getOrNull()
    }
}
