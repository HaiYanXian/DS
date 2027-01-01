package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random

/**
 * 2048 纯 Kotlin 规则：
 * - 每行先合并再移动，同一块不连续合并；
 * - 无效移动不压撤销栈；撤销可回第一步；
 * - 2048 弹出胜利提示（可继续），4096+ 继续合并；
 * - exportState/restore 用于进度持久化。
 */
class Game2048(
    private val random: Random = Random.Default,
    initialBoard: List<Int>? = null,
    initialScore: Int = 0,
    val size: Int = 4,
    initialWonAcknowledged: Boolean = false,
) {
    enum class Direction { LEFT, RIGHT, UP, DOWN }

    private data class Snapshot(val tiles: List<Int>, val score: Int, val wonAck: Boolean, val pending: Boolean)

    /** 单次移动中一个方块从 fromIndex 滑向 toIndex（merged 表示该块参与了合并）。 */
    data class MoveRecord(val fromIndex: Int, val toIndex: Int, val value: Int, val merged: Boolean)

    /** 最近一次有效移动的滑行记录（供 UI 做滑动/合并动画，不参与存档）。 */
    var lastMoves: List<MoveRecord> = emptyList()
        private set
    /** 最近一次移动新增的分数 */
    var lastGain: Int = 0
        private set
    /** 最近一次移动后新方块生成的位置（-1 表示无） */
    var lastSpawnIndex: Int = -1
        private set

    var tiles: List<Int> = initialBoard?.toList() ?: List(size * size) { 0 }
        private set
    var score: Int = initialScore
        private set
    /** 刚合成 2048 且尚未确认时置 true（UI 弹胜利弹窗） */
    var winPending: Boolean = false
        private set
    private var wonAcknowledged: Boolean = initialWonAcknowledged

    private val undoStack = ArrayDeque<Snapshot>()

    val maxTile: Int get() = tiles.maxOrNull() ?: 0

    init {
        if (initialBoard == null) {
            spawn()
            spawn()
        }
    }

    private fun spawn(): Int {
        val empty = tiles.indices.filter { tiles[it] == 0 }
        if (empty.isEmpty()) return -1
        val pos = empty[random.nextInt(empty.size)]
        val value = if (random.nextInt(10) == 0) 4 else 2
        tiles = tiles.toMutableList().also { it[pos] = value }
        return pos
    }

    private fun line(dir: Direction, index: Int): List<Int> {
        return when (dir) {
            Direction.LEFT -> (0 until size).map { index * size + it }
            Direction.RIGHT -> (0 until size).map { index * size + (size - 1 - it) }
            Direction.UP -> (0 until size).map { it * size + index }
            Direction.DOWN -> (0 until size).map { (size - 1 - it) * size + index }
        }
    }

    /** 返回 true 表示移动有效（棋盘或分数发生变化）。 */
    fun move(dir: Direction): Boolean {
        val before = tiles
        val beforeScore = score
        val next = MutableList(size * size) { 0 }
        var gain = 0
        var reached2048 = false
        val records = ArrayList<MoveRecord>()
        for (i in 0 until size) {
            val idx = line(dir, i)
            val src = idx.filter { tiles[it] != 0 }
            val merged = ArrayList<Int>()
            var k = 0
            var dstPos = 0
            while (k < src.size) {
                val dst = idx[dstPos]
                if (k + 1 < src.size && tiles[src[k]] == tiles[src[k + 1]]) {
                    val v = tiles[src[k]] * 2
                    merged.add(v)
                    gain += v
                    if (v == 2048) reached2048 = true
                    records.add(MoveRecord(src[k], dst, tiles[src[k]], true))
                    records.add(MoveRecord(src[k + 1], dst, tiles[src[k + 1]], true))
                    k += 2
                } else {
                    merged.add(tiles[src[k]])
                    records.add(MoveRecord(src[k], dst, tiles[src[k]], false))
                    k++
                }
                dstPos++
            }
            while (merged.size < size) merged.add(0)
            for (j in 0 until size) next[idx[j]] = merged[j]
        }
        if (next == before && gain == 0) return false
        // 无效移动已在上方返回，不压撤销栈
        undoStack.addLast(Snapshot(before, beforeScore, wonAcknowledged, winPending))
        tiles = next
        score = beforeScore + gain
        lastMoves = records
        lastGain = gain
        if (reached2048 && !wonAcknowledged) {
            winPending = true
            wonAcknowledged = true
        }
        lastSpawnIndex = spawn()
        return true
    }

    /** 胜利弹窗点“继续游戏”：保留分数与棋盘，4096+ 继续合并。 */
    fun continueAfterWin() {
        winPending = false
        wonAcknowledged = true
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()

    /** 撤销一步，可连续撤销回到第一步。 */
    fun undo(): Boolean {
        val s = undoStack.removeLastOrNull() ?: return false
        tiles = s.tiles
        score = s.score
        wonAcknowledged = s.wonAck
        winPending = s.pending
        lastMoves = emptyList()
        lastGain = 0
        lastSpawnIndex = -1
        return true
    }

    fun undoCount(): Int = undoStack.size

    fun isGameOver(): Boolean {
        if (tiles.any { it == 0 }) return false
        for (r in 0 until size) for (c in 0 until size) {
            val v = tiles[r * size + c]
            if (c + 1 < size && tiles[r * size + c + 1] == v) return false
            if (r + 1 < size && tiles[(r + 1) * size + c] == v) return false
        }
        return true
    }

    /** 序列化：v1|size|tiles csv|score|wonAck */
    fun exportState(): String =
        "v1|$size|${tiles.joinToString(",")}|$score|${if (wonAcknowledged) 1 else 0}"

    companion object {
        fun restore(state: String, random: Random = Random.Default): Game2048? {
            return runCatching {
                val parts = state.split("|")
                if (parts.size < 5 || parts[0] != "v1") return null
                val size = parts[1].toInt()
                val tiles = parts[2].split(",").map { it.toInt() }
                if (tiles.size != size * size || size < 2) return null
                val score = parts[3].toInt()
                val ack = parts[4] == "1"
                Game2048(random, tiles, score, size, ack)
            }.getOrNull()
        }
    }
}
