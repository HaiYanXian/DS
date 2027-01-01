package com.wdsdgjx1.ds.feature.games.domain

import kotlin.random.Random

/**
 * 俄罗斯方块（10×20）纯 Kotlin 规则：7-bag、旋转带踢墙、硬降、锁定延迟（500ms，最多重置 15 次）、
 * 消行计分（单/双/三/四行 = 100/300/500/800 × 等级，软降 1 分/格，硬降 2 分/格，等级 = 消行数/10 + 1）。
 * 7-bag 与旋转踢墙思路参考 Apache-2.0 项目 leavesCZY/compose-multiplatform-tetris（已署名），实现为原创代码。
 */
class Tetris(
    private val random: Random = Random.Default,
    initialGrid: IntArray? = null,
    initialScore: Int = 0,
    initialLines: Int = 0,
    initialPiece: PieceType? = null,
    initialNext: PieceType? = null,
) {
    enum class PieceType(val index: Int) { I(1), O(2), T(3), S(4), Z(5), J(6), L(7) }
    enum class Status { RUNNING, GAME_OVER }
    data class Active(val type: PieceType, val rotation: Int, val x: Int, val y: Int)

    var grid: IntArray = initialGrid?.copyOf() ?: IntArray(COLS * ROWS)
        private set
    var active: Active? = null
        private set
    var next: PieceType = PieceType.I
        private set
    var score: Int = initialScore
        private set
    var lines: Int = initialLines
        private set
    var status: Status = Status.RUNNING
        private set

    private val bag = ArrayDeque<PieceType>()
    private var gravityAcc = 0L
    private var lockTimer = 0L
    private var lockResets = 0
    private var lastLineClear = 0
    private var forcedInitial: PieceType? = initialPiece

    val level: Int get() = lines / 10 + 1
    val gravityIntervalMs: Long get() = maxOf(80L, 1000L - (level - 1) * 80L)
    val lastCleared: Int get() = lastLineClear

    init {
        spawnNext()
        // 读档时保留存档里的 next，否则「下一个」显示与实际抽取不一致
        initialNext?.let { next = it }
    }

    private fun drawFromBag(): PieceType {
        if (bag.isEmpty()) SevenBag.newBag(random).forEach { bag.addLast(it) }
        return bag.removeFirst()
    }

    private fun spawnNext() {
        val forced = forcedInitial
        forcedInitial = null
        val type = forced ?: drawFromBag()
        next = drawFromBag()
        val piece = Active(type, 0, (COLS - 4) / 2, 0)
        active = piece
        gravityAcc = 0L
        lockTimer = 0L
        lockResets = 0
        if (!canPlace(piece)) {
            active = null
            status = Status.GAME_OVER
        }
    }

    fun cellAt(x: Int, y: Int): Int = grid[y * COLS + x]

    fun shapeCells(piece: Active): List<Pair<Int, Int>> =
        Shapes.rotations(piece.type)[piece.rotation].map { (cx, cy) -> (piece.x + cx) to (piece.y + cy) }

    fun canPlace(piece: Active): Boolean {
        for ((gx, gy) in shapeCells(piece)) {
            if (gx < 0 || gx >= COLS || gy >= ROWS) return false
            if (gy >= 0 && grid[gy * COLS + gx] != 0) return false
        }
        return true
    }

    private fun touchLock(piece: Active): Active {
        if (canPlace(piece.copy(y = piece.y + 1))) return piece
        if (lockResets < MAX_LOCK_RESETS) {
            lockTimer = 0L
            lockResets++
        }
        return piece
    }

    fun moveLeft(): Boolean {
        if (status != Status.RUNNING) return false
        val p = active ?: return false
        val np = p.copy(x = p.x - 1)
        if (!canPlace(np)) return false
        active = touchLock(np)
        return true
    }

    fun moveRight(): Boolean {
        if (status != Status.RUNNING) return false
        val p = active ?: return false
        val np = p.copy(x = p.x + 1)
        if (!canPlace(np)) return false
        active = touchLock(np)
        return true
    }

    fun rotate(): Boolean {
        if (status != Status.RUNNING) return false
        val p = active ?: return false
        val rotations = Shapes.rotations(p.type)
        if (rotations.size <= 1) return false
        val nextRot = (p.rotation + 1) % rotations.size
        for (kick in KICK_OFFSETS) {
            val np = p.copy(rotation = nextRot, x = p.x + kick)
            if (canPlace(np)) {
                active = touchLock(np)
                return true
            }
        }
        return false
    }

    /** 下落一格（软降）；返回是否移动成功。 */
    fun softDrop(): Boolean {
        if (status != Status.RUNNING) return false
        val p = active ?: return false
        val np = p.copy(y = p.y + 1)
        if (!canPlace(np)) return false
        active = np
        score += 1
        gravityAcc = 0L
        lockTimer = 0L
        return true
    }

    fun hardDrop(): Boolean {
        if (status != Status.RUNNING) return false
        var p = active ?: return false
        var dist = 0
        while (canPlace(p.copy(y = p.y + 1))) {
            p = p.copy(y = p.y + 1)
            dist++
        }
        active = p
        score += dist * 2
        lockNow()
        return true
    }

    /** 时间推进：重力 + 锁定延迟。 */
    fun update(deltaMs: Long) {
        if (status != Status.RUNNING) return
        if (deltaMs <= 0) return
        var remaining = deltaMs
        while (remaining > 0 && status == Status.RUNNING) {
            val step = minOf(remaining, 20L)
            remaining -= step
            val p = active ?: return
            if (canPlace(p.copy(y = p.y + 1))) {
                gravityAcc += step
                lockTimer = 0L
                while (gravityAcc >= gravityIntervalMs) {
                    gravityAcc -= gravityIntervalMs
                    val cur = active ?: return
                    val down = cur.copy(y = cur.y + 1)
                    if (canPlace(down)) active = down else break
                }
            } else {
                lockTimer += step
                if (lockTimer >= LOCK_DELAY_MS) lockNow()
            }
        }
    }

    private fun lockNow() {
        val p = active ?: return
        for ((gx, gy) in shapeCells(p)) {
            if (gy in 0 until ROWS && gx in 0 until COLS) grid[gy * COLS + gx] = p.type.index
        }
        active = null
        val cleared = clearFullLines()
        lastLineClear = cleared
        if (cleared > 0) {
            score += LINE_SCORES[cleared.coerceIn(0, 4)] * level
            lines += cleared
        }
        spawnNext()
    }

    private fun clearFullLines(): Int {
        var cleared = 0
        var row = ROWS - 1
        while (row >= 0) {
            var full = true
            for (x in 0 until COLS) if (grid[row * COLS + x] == 0) { full = false; break }
            if (full) {
                cleared++
                for (y in row downTo 1) {
                    for (x in 0 until COLS) grid[y * COLS + x] = grid[(y - 1) * COLS + x]
                }
                for (x in 0 until COLS) grid[x] = 0
            } else {
                row--
            }
        }
        return cleared
    }

    fun exportState(): String =
        "v1|${grid.joinToString(",")}|$score|$lines|${next.name}"

    companion object {
        const val COLS = 10
        const val ROWS = 20
        const val LOCK_DELAY_MS = 500L
        const val MAX_LOCK_RESETS = 15
        private val KICK_OFFSETS = intArrayOf(0, -1, 1, -2, 2)
        private val LINE_SCORES = intArrayOf(0, 100, 300, 500, 800)

        fun restore(state: String, random: Random = Random.Default): Tetris? = runCatching {
            val parts = state.split("|")
            if (parts.size < 5 || parts[0] != "v1") return null
            val grid = parts[1].split(",").map { it.toInt() }.toIntArray()
            if (grid.size != COLS * ROWS) return null
            Tetris(
                random = random,
                initialGrid = grid,
                initialScore = parts[2].toInt(),
                initialLines = parts[3].toInt(),
                initialNext = PieceType.entries.firstOrNull { it.name == parts[4] },
            )
        }.getOrNull()
    }
}

/** 7-bag 随机袋：每轮 7 种方块各一次后重洗。 */
object SevenBag {
    fun newBag(random: Random = Random.Default): List<Tetris.PieceType> =
        Tetris.PieceType.entries.toList().shuffled(random)
}

/** 方块形状（4×4 盒内坐标），rotations 按顺时针预计算并去重。 */
object Shapes {
    private val base: Map<Tetris.PieceType, List<Pair<Int, Int>>> = mapOf(
        Tetris.PieceType.I to listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1),
        Tetris.PieceType.O to listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1),
        Tetris.PieceType.T to listOf(0 to 1, 1 to 1, 2 to 1, 1 to 2),
        Tetris.PieceType.S to listOf(1 to 1, 2 to 1, 0 to 2, 1 to 2),
        Tetris.PieceType.Z to listOf(0 to 1, 1 to 1, 1 to 2, 2 to 2),
        Tetris.PieceType.J to listOf(0 to 1, 1 to 1, 2 to 1, 2 to 2),
        Tetris.PieceType.L to listOf(0 to 2, 1 to 2, 2 to 2, 0 to 1),
    )

    private val cache: Map<Tetris.PieceType, List<List<Pair<Int, Int>>>> = base.mapValues { (_, cells) ->
        val rots = ArrayList<List<Pair<Int, Int>>>()
        var cur = cells
        repeat(4) {
            val minX = cur.minOf { it.first }
            val minY = cur.minOf { it.second }
            val normalized = cur
                .map { (x, y) -> (x - minX) to (y - minY) }
                .sortedWith(compareBy({ it.second }, { it.first }))
            if (rots.none { it == normalized }) rots.add(normalized)
            cur = cur.map { (x, y) -> (3 - y) to x }
        }
        rots
    }

    fun rotations(type: Tetris.PieceType): List<List<Pair<Int, Int>>> = cache.getValue(type)
}
