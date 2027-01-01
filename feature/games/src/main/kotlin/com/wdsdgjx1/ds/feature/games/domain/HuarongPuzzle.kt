package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random

/**
 * 华容道滑块（3×3 / 4×4）：从目标态（1..n²-1 顺序、最后一格空）逆推随机合法移动生成局面，保证可解。
 */
class HuarongPuzzle(
    val size: Int = 3,
    private val random: Random = Random.Default,
    scrambleSteps: Int = size * size * 25,
    initialTiles: IntArray? = null,
    initialMoves: Int = 0,
) {
    var tiles: IntArray = initialTiles?.copyOf() ?: goalState()
        private set
    var moves: Int = initialMoves
        private set

    init {
        require(size in 3..4) { "size must be 3..4" }
        if (initialTiles == null) scramble(scrambleSteps)
    }

    /** 存档：v1|size|格子|步数 */
    fun exportState(): String = "v1|$size|${tiles.joinToString(",")}|$moves"

    fun goalState(): IntArray {
        val n = size * size
        return IntArray(n) { i -> if (i == n - 1) 0 else i + 1 }
    }

    fun blankIndex(): Int = tiles.indexOf(0)

    fun neighborsOf(index: Int): List<Int> {
        val x = index % size
        val y = index / size
        val res = ArrayList<Int>(4)
        if (x > 0) res.add(index - 1)
        if (x < size - 1) res.add(index + 1)
        if (y > 0) res.add(index - size)
        if (y < size - 1) res.add(index + size)
        return res
    }

    /** 从目标态逆推打乱（避免立即回退，保证可解且不是已完成态）。 */
    fun scramble(steps: Int = size * size * 25) {
        tiles = goalState()
        moves = 0
        var prevBlank = -1
        var done = 0
        var guard = 0
        while (done < steps && guard < steps * 4) {
            guard++
            val blank = blankIndex()
            val cands = neighborsOf(blank).filter { it != prevBlank }
            if (cands.isEmpty()) continue
            val pick = cands[random.nextInt(cands.size)]
            tiles[blank] = tiles[pick]
            tiles[pick] = 0
            prevBlank = blank
            done++
        }
        if (isSolved()) {
            // 保证开局不是已完成态
            val blank = blankIndex()
            val pick = neighborsOf(blank).first()
            tiles[blank] = tiles[pick]
            tiles[pick] = 0
        }
    }

    /** 尝试移动指定格子（必须与空格相邻）。 */
    fun moveAt(index: Int): Boolean {
        if (index !in tiles.indices) return false
        val blank = blankIndex()
        if (index == blank) return false
        if (index !in neighborsOf(blank)) return false
        tiles[blank] = tiles[index]
        tiles[index] = 0
        moves++
        return true
    }

    fun isSolved(): Boolean = tiles.contentEquals(goalState())

    /** 通用可解性校验（逆序数奇偶）：n 为奇数时逆序数为偶；n 为偶数时按空格行号奇偶判断。 */
    fun isSolvable(): Boolean {
        val arr = tiles.filter { it != 0 }
        var inv = 0
        for (i in arr.indices) for (j in i + 1 until arr.size) if (arr[i] > arr[j]) inv++
        if (size % 2 == 1) return inv % 2 == 0
        val blankRowFromBottom = size - (blankIndex() / size)
        return (inv + blankRowFromBottom) % 2 == 1
    }

    companion object {
        fun restore(state: String, random: Random = Random.Default): HuarongPuzzle? = runCatching {
            val p = state.split("|")
            if (p.size < 4 || p[0] != "v1") return null
            val size = p[1].toInt()
            val tiles = p[2].split(",").map { it.toInt() }.toIntArray()
            if (size !in 3..4 || tiles.size != size * size) return null
            if (tiles.sorted() != (0 until size * size).toList()) return null
            HuarongPuzzle(size, random, initialTiles = tiles, initialMoves = p[3].toInt())
        }.getOrNull()
    }
}
