package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random

/** 五子棋（15×15）：双人 + 三档 AI（启发式评分；硬档额外做一步封挡判断）。 */
class Gomoku(val size: Int = 15, private val random: Random = Random.Default) {
    /** 0 空 / 1 黑（玩家）/ 2 白（AI） */
    var board: IntArray = IntArray(size * size)
        private set
    var current: Int = 1
        private set
    var winner: Int = 0
        private set

    fun idx(x: Int, y: Int) = y * size + x

    fun reset() {
        board = IntArray(size * size)
        current = 1
        winner = 0
    }

    fun place(x: Int, y: Int, player: Int): Boolean {
        if (winner != 0) return false
        if (x !in 0 until size || y !in 0 until size) return false
        val i = idx(x, y)
        if (board[i] != 0) return false
        board[i] = player
        if (hasFive(x, y, player)) winner = player
        current = if (player == 1) 2 else 1
        return true
    }

    fun hasFive(x: Int, y: Int, p: Int): Boolean = hasFiveOn(board, x, y, p)

    private fun hasFiveOn(b: IntArray, x: Int, y: Int, p: Int): Boolean {
        for ((dx, dy) in DIRS) {
            var count = 1
            for (sign in SIGNS) {
                var nx = x + dx * sign; var ny = y + dy * sign
                while (nx in 0 until size && ny in 0 until size && b[ny * size + nx] == p) {
                    count++
                    nx += dx * sign; ny += dy * sign
                }
            }
            if (count >= 5) return true
        }
        return false
    }

    private fun lineScoreOn(b: IntArray, x: Int, y: Int, p: Int): Int {
        var best = 0
        for ((dx, dy) in DIRS) {
            var count = 1
            var open = 0
            for (sign in SIGNS) {
                var nx = x + dx * sign; var ny = y + dy * sign
                while (nx in 0 until size && ny in 0 until size && b[ny * size + nx] == p) {
                    count++
                    nx += dx * sign; ny += dy * sign
                }
                if (nx in 0 until size && ny in 0 until size && b[ny * size + nx] == 0) open++
            }
            val score = when {
                count >= 5 -> 100000
                count == 4 && open >= 1 -> 10000
                count == 3 -> 1000
                count == 2 -> 100
                else -> 10
            }
            if (score > best) best = score
        }
        return best
    }

    /**
     * 返回 AI 落子位置（x to y），棋盘已满或已结束时返回 null。
     *
     * 试算全程在棋盘副本上进行，绝不临时改动 `board`：否则 UI 线程在 AI 思考期间读到
     * 试算用的临时棋子，会出现“棋子一闪一闪”的闪烁。
     */
    fun aiMove(level: Int): Pair<Int, Int>? {
        if (winner != 0) return null
        val ai = 2
        val human = 1
        val snapshot = board.copyOf()
        val empty = snapshot.indices.filter { snapshot[it] == 0 }
        if (empty.isEmpty()) return null
        if (level <= 1) {
            val i = empty[random.nextInt(empty.size)]
            return (i % size) to (i / size)
        }
        var bestScore = Int.MIN_VALUE
        var best: Pair<Int, Int>? = null
        for (i in empty) {
            val x = i % size; val y = i / size
            snapshot[i] = ai
            val win = hasFiveOn(snapshot, x, y, ai)
            val myScore = lineScoreOn(snapshot, x, y, ai)
            snapshot[i] = human
            val block = lineScoreOn(snapshot, x, y, human)
            snapshot[i] = 0
            var score = when {
                win -> 1_000_000
                else -> myScore * 2 + block
            }
            if (level >= 3 && block >= 10000) score += 50_000 // 硬档优先封堵
            if (score > bestScore) { bestScore = score; best = x to y }
        }
        return best
    }

    /** 存档：v1|size|棋盘|当前方|胜方 */
    fun exportState(): String = "v1|$size|${board.joinToString(",")}|$current|$winner"

    private fun loadState(boardIn: List<Int>, currentIn: Int, winnerIn: Int) {
        for (i in board.indices) board[i] = boardIn.getOrElse(i) { 0 }
        current = currentIn
        winner = winnerIn
    }

    companion object {
        private val DIRS = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
        private val SIGNS = listOf(1, -1)

        fun restore(state: String, random: Random = Random.Default): Gomoku? = runCatching {
            val p = state.split("|")
            if (p.size < 5 || p[0] != "v1") return null
            val size = p[1].toInt()
            val board = p[2].split(",").map { it.toInt() }
            if (size < 5 || board.size != size * size) return null
            if (board.any { it !in 0..2 }) return null
            val current = p[3].toInt()
            val winnerValue = p[4].toInt()
            if (current != 1 && current != 2) return null
            if (winnerValue !in 0..2) return null
            Gomoku(size, random).apply { loadState(board, current, winnerValue) }
        }.getOrNull()
    }
}
