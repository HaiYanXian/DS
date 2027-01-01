package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random

/** 扫雷核心规则：首次翻开位置必安全，支持翻开与标记。 */
class Minesweeper(
    val width: Int = 9,
    val height: Int = 9,
    val mineCount: Int = 10,
    private val random: Random = Random.Default,
) {
    enum class State { PLAYING, WON, LOST }

    private val mines = BooleanArray(width * height)
    private val revealed = BooleanArray(width * height)
    private val flagged = BooleanArray(width * height)
    private var minesPlaced = false

    var state: State = State.PLAYING
        private set
    var revealedCount: Int = 0
        private set

    fun isMine(x: Int, y: Int): Boolean = mines[idx(x, y)]
    fun isRevealed(x: Int, y: Int): Boolean = revealed[idx(x, y)]
    fun isFlagged(x: Int, y: Int): Boolean = flagged[idx(x, y)]

    private fun idx(x: Int, y: Int) = y * width + x

    private fun placeMines(safeX: Int, safeY: Int) {
        val safe = idx(safeX, safeY)
        val pool = (0 until width * height).filter { it != safe }.toMutableList()
        require(mineCount <= pool.size) { "too many mines" }
        repeat(mineCount) {
            val k = random.nextInt(pool.size)
            mines[pool.removeAt(k)] = true
        }
        minesPlaced = true
    }

    fun neighborMines(x: Int, y: Int): Int {
        var n = 0
        for (dy in -1..1) for (dx in -1..1) {
            if (dx == 0 && dy == 0) continue
            val nx = x + dx; val ny = y + dy
            if (nx in 0 until width && ny in 0 until height && mines[idx(nx, ny)]) n++
        }
        return n
    }

    fun reveal(x: Int, y: Int) {
        if (state != State.PLAYING) return
        if (x !in 0 until width || y !in 0 until height) return
        val i = idx(x, y)
        if (revealed[i] || flagged[i]) return
        if (!minesPlaced) placeMines(x, y)
        if (mines[i]) {
            revealed[i] = true
            state = State.LOST
            return
        }
        floodReveal(x, y)
        if (state == State.PLAYING && revealedCount == width * height - mineCount) state = State.WON
    }

    private fun floodReveal(x: Int, y: Int) {
        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.addLast(x to y)
        while (stack.isNotEmpty()) {
            val (cx, cy) = stack.removeLast()
            val i = idx(cx, cy)
            if (revealed[i] || flagged[i] || mines[i]) continue
            revealed[i] = true
            revealedCount++
            if (neighborMines(cx, cy) == 0) {
                for (dy in -1..1) for (dx in -1..1) {
                    val nx = cx + dx; val ny = cy + dy
                    if (nx in 0 until width && ny in 0 until height && !revealed[idx(nx, ny)]) stack.addLast(nx to ny)
                }
            }
        }
    }

    fun toggleFlag(x: Int, y: Int) {
        if (state != State.PLAYING) return
        if (x !in 0 until width || y !in 0 until height) return
        val i = idx(x, y)
        if (revealed[i]) return
        flagged[i] = !flagged[i]
    }

    /** 存档：v1|w|h|mines|placed|雷位|已翻开|已标记|状态|已翻开数 */
    fun exportState(): String = listOf(
        "v1", width.toString(), height.toString(), mineCount.toString(),
        if (minesPlaced) "1" else "0",
        mines.joinToString(",") { if (it) "1" else "0" },
        revealed.joinToString(",") { if (it) "1" else "0" },
        flagged.joinToString(",") { if (it) "1" else "0" },
        state.name, revealedCount.toString(),
    ).joinToString("|")

    private fun loadState(
        minesIn: List<Boolean>, revealedIn: List<Boolean>, flaggedIn: List<Boolean>,
        placed: Boolean, st: State, revealedTotal: Int,
    ) {
        for (i in mines.indices) {
            mines[i] = minesIn[i]
            revealed[i] = revealedIn[i]
            flagged[i] = flaggedIn[i]
        }
        minesPlaced = placed
        state = st
        revealedCount = revealedTotal
    }

    companion object {
        fun restore(state: String, random: Random = Random.Default): Minesweeper? = runCatching {
            val p = state.split("|")
            if (p.size < 10 || p[0] != "v1") return null
            val w = p[1].toInt(); val h = p[2].toInt(); val mc = p[3].toInt()
            val mines = p[5].split(",").map { it == "1" }
            val revealed = p[6].split(",").map { it == "1" }
            val flagged = p[7].split(",").map { it == "1" }
            if (w <= 0 || h <= 0 || mines.size != w * h || revealed.size != w * h || flagged.size != w * h) return null
            // 雷数必须合法，否则首次翻开时 placeMines 的 require 会抛异常
            if (mc !in 1..(w * h - 1)) return null
            if (p[4] == "1" && mines.count { it } != mc) return null
            val revealedTotal = p[9].toInt()
            if (revealedTotal !in 0..(w * h)) return null
            Minesweeper(w, h, mc, random).apply {
                loadState(mines, revealed, flagged, p[4] == "1", State.valueOf(p[8]), revealedTotal)
            }
        }.getOrNull()
    }
}
