package com.wdsdgjx1.ds.feature.games.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.random.Random

/** 数独：生成唯一解题目（回溯在 Dispatchers.Default 执行且可取消）。 */
object SudokuGenerator {
    data class Puzzle(val givens: List<Int>, val solution: List<Int>)

    private fun valid(b: IntArray, index: Int, v: Int): Boolean {
        val r = index / 9; val c = index % 9
        for (i in 0 until 9) {
            if (b[r * 9 + i] == v || b[i * 9 + c] == v) return false
        }
        val br = (r / 3) * 3; val bc = (c / 3) * 3
        for (dr in 0 until 3) for (dc in 0 until 3) if (b[(br + dr) * 9 + bc + dc] == v) return false
        return true
    }

    private suspend fun fill(b: IntArray, pos: Int, random: Random): Boolean {
        coroutineContext.ensureActive()
        if (pos == 81) return true
        if (b[pos] != 0) return fill(b, pos + 1, random)
        val digits = (1..9).shuffled(random)
        for (d in digits) {
            if (valid(b, pos, d)) {
                b[pos] = d
                if (fill(b, pos + 1, random)) return true
                b[pos] = 0
            }
        }
        return false
    }

    /** 计数解的数量，最多数到 limit（用于唯一解判定）。 */
    suspend fun countSolutions(input: IntArray, limit: Int = 2): Int {
        val b = input.copyOf()
        return countRec(b, 0, limit)
    }

    private suspend fun countRec(b: IntArray, pos: Int, limit: Int): Int {
        coroutineContext.ensureActive()
        if (pos == 81) return 1
        if (b[pos] != 0) return countRec(b, pos + 1, limit)
        var total = 0
        for (d in 1..9) {
            if (valid(b, pos, d)) {
                b[pos] = d
                total += countRec(b, pos + 1, limit - total)
                b[pos] = 0
                if (total >= limit) return total
            }
        }
        return total
    }

    /** difficulty: 1 简单(留 40 格) / 2 中等(留 32 格) / 3 困难(留 26 格)。 */
    suspend fun generate(difficulty: Int = 2, random: Random = Random): Puzzle = withContext(Dispatchers.Default) {
        val solution = IntArray(81)
        fill(solution, 0, random)
        val puzzle = solution.copyOf()
        val targetGivens = when (difficulty) { 1 -> 40; 3 -> 26; else -> 32 }
        var givens = 81
        val order = (0 until 81).shuffled(random)
        for (pos in order) {
            if (givens <= targetGivens) break
            coroutineContext.ensureActive()
            val backup = puzzle[pos]
            puzzle[pos] = 0
            val sols = countSolutions(puzzle, 2)
            if (sols == 1) givens-- else puzzle[pos] = backup
        }
        Puzzle(puzzle.toList(), solution.toList())
    }
}


/** 数独对局辅助：冲突检测、提示格、完成判定。 */
object SudokuRules {
    /** 返回与同行/同列/同宫重复的格子下标集合。 */
    fun conflicts(cells: List<Int>): Set<Int> {
        val bad = HashSet<Int>()
        fun mark(indices: List<Int>) {
            val seen = HashMap<Int, MutableList<Int>>()
            for (i in indices) {
                val v = cells.getOrElse(i) { 0 }
                if (v != 0) seen.getOrPut(v) { ArrayList() }.add(i)
            }
            seen.values.filter { it.size > 1 }.forEach { bad.addAll(it) }
        }
        for (r in 0 until 9) mark((0 until 9).map { r * 9 + it })
        for (c in 0 until 9) mark((0 until 9).map { it * 9 + c })
        for (br in 0 until 3) for (bc in 0 until 3) {
            mark((0 until 3).flatMap { dr -> (0 until 3).map { dc -> (br * 3 + dr) * 9 + (bc * 3 + dc) } })
        }
        return bad
    }

    fun isComplete(cells: List<Int>): Boolean =
        cells.size == 81 && cells.none { it == 0 } && conflicts(cells).isEmpty()

    /** 提示：返回一个应填但当前为空或填错的格子下标。 */
    fun hintIndex(givens: List<Int>, user: List<Int>, solution: List<Int>): Int? =
        (0 until 81).firstOrNull { givens.getOrElse(it) { 0 } == 0 && user.getOrElse(it) { 0 } != solution.getOrElse(it) { 0 } }

    /** 将用户填数恢复为初始题目（重置）。 */
    fun resetUser(givens: List<Int>): List<Int> = List(81) { if (givens.getOrElse(it) { 0 } != 0) 0 else 0 }
}

/** 数独存档编解码：v1|难度|题目|玩家填数|答案（每行 81 位数字）。 */
object SudokuSave {
    data class Data(val difficulty: Int, val givens: List<Int>, val user: List<Int>, val solution: List<Int>)

    private fun pack(v: List<Int>): String = v.joinToString("") { (it.coerceIn(0, 9)).toString() }
    private fun unpack(s: String): List<Int>? = if (s.length == 81 && s.all { it in '0'..'9' }) s.map { it - '0' } else null

    fun encode(difficulty: Int, givens: List<Int>, user: List<Int>, solution: List<Int>): String =
        "v1|$difficulty|${pack(givens)}|${pack(user)}|${pack(solution)}"

    fun decode(state: String): Data? {
        val p = state.split("|")
        if (p.size < 5 || p[0] != "v1") return null
        val d = p[1].toIntOrNull() ?: return null
        val givens = unpack(p[2]) ?: return null
        val user = unpack(p[3]) ?: return null
        val solution = unpack(p[4]) ?: return null
        return Data(d.coerceIn(1, 3), givens, user, solution)
    }
}
