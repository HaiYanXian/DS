package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random

/**
 * 贪吃蛇纯 Kotlin 规则（玩法思路借鉴 MCP `小游戏.zip` 里的 Snake，实现为原创代码）：
 * - 三种模式：经典（撞墙结束）、穿墙（从对面出现）、迷宫（内置十字墙，撞墙结束）；
 * - 三档速度：慢 220ms / 中 150ms / 快 100ms 走一格；
 * - 普通食物 +10 分并增长一格；每吃 5 个普通食物生成一个限时奖励食物（5 秒，+50 分并增长一格）；
 * - 撞到自己或撞墙即结束；蛇占满可走格则胜利；
 * - 方向最多缓存两次转向，禁止直接反向；
 * - exportState / restore 用于本地存档。
 */
class Snake(
    val size: Int = 18,
    val mode: Int = MODE_CLASSIC,
    val speedMs: Long = 150L,
    private val random: Random = Random.Default,
    initialBody: List<Int>? = null,
    initialDir: Int = RIGHT,
    initialScore: Int = 0,
    initialEaten: Int = 0,
    initialFood: Int = -1,
    initialBonus: Int = -1,
    initialBonusLeftMs: Long = 0L,
    initialStatus: Status = Status.RUNNING,
) {
    enum class Status { RUNNING, GAME_OVER, WIN }

    val walls: Set<Int> = if (mode == MODE_MAZE) mazeWalls(size) else emptySet()

    /** 蛇身格子下标，first 为蛇头。 */
    var body: List<Int> = initialBody?.toList() ?: starterBody()
        private set
    var dir: Int = initialDir
        private set
    var score: Int = initialScore
        private set
    var eaten: Int = initialEaten
        private set
    var food: Int = initialFood
        private set
    /** 奖励食物位置，-1 表示当前没有。 */
    var bonus: Int = initialBonus
        private set
    var bonusLeftMs: Long = initialBonusLeftMs
        private set
    var status: Status = initialStatus
        private set

    private var accMs = 0L
    private val queue = ArrayDeque<Int>()

    init {
        if (food < 0 && status == Status.RUNNING) food = pickEmpty()
    }

    private fun starterBody(): List<Int> {
        val n = size
        val y = if (mode == MODE_MAZE) 1 else n / 2
        val hx = (n / 2).coerceIn(2, n - 2)
        return listOf(y * n + hx, y * n + hx - 1, y * n + hx - 2)
    }

    private fun mazeWalls(n: Int): Set<Int> {
        val w = HashSet<Int>()
        val mid = n / 2
        val safe = 3
        for (i in 0 until n) {
            if (i < safe || i > n - 1 - safe) continue
            w.add(mid * n + i)
            w.add(i * n + mid)
        }
        return w
    }

    /** 缓存一次转向；直接反向与超过两次的排队被忽略。 */
    fun turn(d: Int) {
        if (status != Status.RUNNING) return
        if (d !in 0..3) return
        val last = queue.lastOrNull() ?: dir
        if (d == last || (d + 2) % 4 == last) return
        if (queue.size >= 2) return
        queue.addLast(d)
    }

    /** 时间推进：按速度累积步进，并消耗奖励食物倒计时。 */
    fun update(deltaMs: Long) {
        if (deltaMs <= 0) return
        if (bonus >= 0) {
            bonusLeftMs -= deltaMs
            if (bonusLeftMs <= 0L) {
                bonus = -1
                bonusLeftMs = 0L
            }
        }
        if (status != Status.RUNNING) return
        accMs += deltaMs
        while (accMs >= speedMs && status == Status.RUNNING) {
            accMs -= speedMs
            step()
        }
    }

    private fun step() {
        queue.removeFirstOrNull()?.let { dir = it }
        val head = body.first()
        var nx = head % size
        var ny = head / size
        when (dir) {
            UP -> ny--
            RIGHT -> nx++
            DOWN -> ny++
            LEFT -> nx--
        }
        if (nx !in 0 until size || ny !in 0 until size) {
            if (mode != MODE_WRAP) {
                status = Status.GAME_OVER
                return
            }
            nx = (nx + size) % size
            ny = (ny + size) % size
        }
        advance(ny * size + nx)
    }

    private fun advance(idx: Int) {
        if (idx in walls) {
            status = Status.GAME_OVER
            return
        }
        val eatFood = idx == food
        val eatBonus = idx == bonus && bonus >= 0
        val grow = eatFood || eatBonus
        // 不吃东西时尾巴这一格会腾出来
        val occupied = if (grow) body else body.dropLast(1)
        if (idx in occupied) {
            status = Status.GAME_OVER
            return
        }
        body = if (grow) listOf(idx) + body else listOf(idx) + body.dropLast(1)
        if (eatFood) {
            score += 10
            eaten++
            food = pickEmpty()
            if (eaten % 5 == 0) {
                bonus = pickEmpty()
                bonusLeftMs = if (bonus >= 0) BONUS_MS else 0L
            }
        }
        if (eatBonus) {
            score += 50
            bonus = -1
            bonusLeftMs = 0L
        }
        if (food < 0 || body.size >= size * size - walls.size) status = Status.WIN
    }

    private fun pickEmpty(): Int {
        val taken = HashSet<Int>(body.size + walls.size + 2)
        taken.addAll(body)
        taken.addAll(walls)
        if (bonus >= 0) taken.add(bonus)
        if (food >= 0) taken.add(food)
        val free = (0 until size * size).filter { it !in taken }
        return if (free.isEmpty()) -1 else free[random.nextInt(free.size)]
    }

    fun modeName(): String = when (mode) {
        MODE_WRAP -> "穿墙"
        MODE_MAZE -> "迷宫"
        else -> "经典"
    }

    /** 存档：v1|size|mode|speed|body csv|dir|score|eaten|food|bonus|bonusLeft|status */
    fun exportState(): String = listOf(
        "v1",
        size.toString(),
        mode.toString(),
        speedMs.toString(),
        body.joinToString(","),
        dir.toString(),
        score.toString(),
        eaten.toString(),
        food.toString(),
        bonus.toString(),
        bonusLeftMs.toString(),
        status.name,
    ).joinToString("|")

    companion object {
        const val UP = 0
        const val RIGHT = 1
        const val DOWN = 2
        const val LEFT = 3
        const val MODE_CLASSIC = 0
        const val MODE_WRAP = 1
        const val MODE_MAZE = 2
        const val BONUS_MS = 5000L
        const val SPEED_SLOW = 220L
        const val SPEED_NORMAL = 150L
        const val SPEED_FAST = 100L

        fun restore(state: String, random: Random = Random.Default): Snake? = runCatching {
            val p = state.split("|")
            if (p.size < 12 || p[0] != "v1") return null
            val size = p[1].toInt()
            val body = p[4].split(",").filter { it.isNotEmpty() }.map { it.toInt() }
            if (size < 6 || body.isEmpty() || body.any { it < 0 || it >= size * size }) return null
            Snake(
                size = size,
                mode = p[2].toInt(),
                speedMs = p[3].toLong(),
                random = random,
                initialBody = body,
                initialDir = p[5].toInt(),
                initialScore = p[6].toInt(),
                initialEaten = p[7].toInt(),
                initialFood = p[8].toInt(),
                initialBonus = p[9].toInt(),
                initialBonusLeftMs = p[10].toLong(),
                initialStatus = Status.valueOf(p[11]),
            )
        }.getOrNull()
    }
}
