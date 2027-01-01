package com.wdsdgjx1.ds.feature.games.domain

import kotlin.math.abs
import kotlin.random.Random

/**
 * 飞机大战（纵向卷轴射击）纯 Kotlin 规则，玩法思路借鉴 MCP `小游戏.zip` 里的 Aircraft，实现为原创代码：
 * - 三款战机：苍隼（均衡）、蝰蛇（高速双联）、守卫（高伤耐久）；
 * - 自动射击；击落 10 架提升一个波次，波次越高敌机越快、越密、精英越多；
 * - 敌机：无人机 / 侦察机（左右摆动）/ 重型机（会射击），可强化为精英（双倍耐久与双发弹幕、双倍分数）；
 * - 被击中或敌机突破防线会掉命，受伤后短暂无敌；
 * - 道具：快速射击 / 能量护盾 / 生命修复；
 * - exportState / restore 用于本地存档。
 */
class Aircraft(
    val ship: Int = SHIP_BALANCED,
    private val random: Random = Random.Default,
    initialPx: Float = WIDTH / 2f,
    initialPy: Float = HEIGHT * 0.86f,
    initialScore: Int = 0,
    initialLives: Int = -1,
    initialKills: Int = 0,
    initialShieldMs: Long = 0L,
    initialRapidMs: Long = 0L,
    initialInvulnMs: Long = 0L,
    initialEnemies: List<Enemy> = emptyList(),
    initialShots: List<Shot> = emptyList(),
    initialFoeShots: List<Shot> = emptyList(),
    initialPowers: List<Power> = emptyList(),
) {
    data class Enemy(var x: Float, var y: Float, var hp: Int, var kind: Int, var elite: Boolean, var vx: Float, var fireCd: Long)
    data class Shot(var x: Float, var y: Float, var vy: Float, var dmg: Int)
    data class Power(var x: Float, var y: Float, var kind: Int)

    enum class Status { RUNNING, GAME_OVER }

    var px: Float = initialPx
        private set
    var py: Float = initialPy
        private set
    var score: Int = initialScore
        private set
    var kills: Int = initialKills
        private set
    var shieldMs: Long = initialShieldMs
        private set
    var rapidMs: Long = initialRapidMs
        private set
    var invulnMs: Long = initialInvulnMs
        private set
    var status: Status = Status.RUNNING
        private set

    val enemies: MutableList<Enemy> = initialEnemies.toMutableList()
    val shots: MutableList<Shot> = initialShots.toMutableList()
    val foeShots: MutableList<Shot> = initialFoeShots.toMutableList()
    val powers: MutableList<Power> = initialPowers.toMutableList()

    val maxLives: Int get() = if (ship == SHIP_GUARD) 5 else 3
    var lives: Int = if (initialLives >= 0) initialLives else maxLives
        private set

    val wave: Int get() = kills / 10 + 1
    val speed: Float get() = when (ship) { SHIP_VIPER -> 95f; SHIP_GUARD -> 55f; else -> 72f }
    val fireIntervalMs: Long get() = if (rapidMs > 0) baseFireMs / 2 else baseFireMs
    private val baseFireMs: Long get() = when (ship) { SHIP_VIPER -> 180L; SHIP_GUARD -> 300L; else -> 220L }
    private val bulletDamage: Int get() = if (ship == SHIP_GUARD) 2 else 1

    private var fireTimer = 0L
    private var spawnTimer = 600L

    fun shipName(): String = when (ship) { SHIP_VIPER -> "蝰蛇"; SHIP_GUARD -> "守卫"; else -> "苍隼" }

    /** 拖动移动（dx/dy 为逻辑坐标增量），自动限制在场地内。 */
    fun movePlayer(dx: Float, dy: Float) {
        if (status != Status.RUNNING) return
        px = (px + dx).coerceIn(6f, WIDTH - 6f)
        py = (py + dy).coerceIn(HEIGHT * 0.34f, HEIGHT - 8f)
    }

    fun update(deltaMs: Long) {
        if (status != Status.RUNNING || deltaMs <= 0) return
        val dt = deltaMs
        if (shieldMs > 0) shieldMs = (shieldMs - dt).coerceAtLeast(0L)
        if (rapidMs > 0) rapidMs = (rapidMs - dt).coerceAtLeast(0L)
        if (invulnMs > 0) invulnMs = (invulnMs - dt).coerceAtLeast(0L)

        // 自动射击
        fireTimer -= dt
        if (fireTimer <= 0L) {
            fire()
            fireTimer = fireIntervalMs
        }

        // 敌机生成
        spawnTimer -= dt
        if (spawnTimer <= 0L) {
            spawnEnemy()
            spawnTimer = (900L - (wave - 1) * 60L).coerceAtLeast(260L)
        }

        // 移动玩家子弹并判定命中
        val it1 = shots.iterator()
        while (it1.hasNext()) {
            val s = it1.next()
            s.y += s.vy * dt / 1000f
            if (s.y < -4f) { it1.remove(); continue }
            val hit = enemies.firstOrNull { abs(it.x - s.x) < 7f && abs(it.y - s.y) < 8f }
            if (hit != null) {
                it1.remove()
                hit.hp -= s.dmg
                if (hit.hp <= 0) destroyEnemy(hit)
            }
        }
        enemies.removeAll { it.hp <= 0 }

        // 敌机移动 / 射击 / 突破防线
        val it2 = enemies.iterator()
        while (it2.hasNext()) {
            val e = it2.next()
            e.y += enemySpeed(e) * dt / 1000f
            if (e.kind == 1) {
                e.x += e.vx * dt / 1000f
                if (e.x < 8f || e.x > WIDTH - 8f) e.vx = -e.vx
            }
            if (e.kind == 2) {
                e.fireCd -= dt
                if (e.fireCd <= 0L) {
                    e.fireCd = if (e.elite) 1100L else 1600L
                    if (e.elite) {
                        foeFire(e.x - 5f, e.y)
                        foeFire(e.x + 5f, e.y)
                    } else {
                        foeFire(e.x, e.y)
                    }
                }
            }
            if (e.y > HEIGHT + 6f) {
                it2.remove()
                damagePlayer()
            }
        }

        // 敌方子弹
        val it3 = foeShots.iterator()
        while (it3.hasNext()) {
            val s = it3.next()
            s.y += s.vy * dt / 1000f
            if (s.y > HEIGHT + 4f) { it3.remove(); continue }
            if (abs(s.x - px) < 5f && abs(s.y - py) < 7f) {
                it3.remove()
                damagePlayer()
            }
        }

        // 道具
        val it4 = powers.iterator()
        while (it4.hasNext()) {
            val p = it4.next()
            p.y += 40f * dt / 1000f
            if (p.y > HEIGHT + 4f) { it4.remove(); continue }
            if (abs(p.x - px) < 8f && abs(p.y - py) < 10f) {
                it4.remove()
                applyPower(p.kind)
            }
        }
    }

    private fun fire() {
        val vy = -110f
        when (ship) {
            SHIP_VIPER -> {
                shots.add(Shot(px - 3.5f, py - 6f, vy, bulletDamage))
                shots.add(Shot(px + 3.5f, py - 6f, vy, bulletDamage))
            }
            else -> shots.add(Shot(px, py - 6f, vy, bulletDamage))
        }
    }

    private fun foeFire(x: Float, y: Float) {
        foeShots.add(Shot(x, y + 4f, 46f + wave * 2f, 1))
    }

    private fun enemySpeed(e: Enemy): Float = when (e.kind) {
        1 -> 34f + wave * 3f
        2 -> 13f + wave
        else -> 22f + wave * 2f
    }

    private fun spawnEnemy() {
        val roll = random.nextInt(100)
        val kind = when {
            roll < 55 -> 0
            roll < 80 -> 1
            else -> 2
        }
        val eliteChance = (5 + wave * 3).coerceAtMost(35)
        val elite = random.nextInt(100) < eliteChance && kind != 2
        val hp = (when (kind) { 1 -> 1; 2 -> 4; else -> 1 }) * if (elite) 2 else 1
        val x = 8f + random.nextFloat() * (WIDTH - 16f)
        val vx = if (random.nextBoolean()) 18f else -18f
        enemies.add(Enemy(x, -8f, hp, kind, elite, vx, 900L))
    }

    private fun destroyEnemy(e: Enemy) {
        val base = when (e.kind) { 1 -> 30; 2 -> 120; else -> 20 }
        score += if (e.elite) base * 2 else base
        kills++
        if (random.nextInt(100) < 14) {
            val kind = when (random.nextInt(100)) {
                in 0..44 -> 0
                in 45..79 -> 1
                else -> 2
            }
            powers.add(Power(e.x, e.y, kind))
        }
    }

    private fun applyPower(kind: Int) {
        when (kind) {
            0 -> rapidMs = 8000L
            1 -> shieldMs = 8000L
            else -> lives = (lives + 1).coerceAtMost(maxLives)
        }
    }

    private fun damagePlayer() {
        if (invulnMs > 0L) return
        if (shieldMs > 0L) {
            shieldMs = 0L
            invulnMs = 900L
            return
        }
        lives--
        invulnMs = 1500L
        if (lives <= 0) {
            lives = 0
            status = Status.GAME_OVER
        }
    }

    /** 存档：v1|ship|px|py|score|lives|kills|shieldMs|rapidMs|invulnMs|enemies|shots|foeShots|powers */
    fun exportState(): String = listOf(
        "v1",
        ship.toString(),
        px.toString(),
        py.toString(),
        score.toString(),
        lives.toString(),
        kills.toString(),
        shieldMs.toString(),
        rapidMs.toString(),
        invulnMs.toString(),
        enemies.joinToString(";") { listOf(it.x, it.y, it.hp, it.kind, if (it.elite) 1 else 0, it.vx, it.fireCd).joinToString(",") },
        shots.joinToString(";") { listOf(it.x, it.y, it.vy, it.dmg).joinToString(",") },
        foeShots.joinToString(";") { listOf(it.x, it.y, it.vy, it.dmg).joinToString(",") },
        powers.joinToString(";") { listOf(it.x, it.y, it.kind).joinToString(",") },
    ).joinToString("|")

    companion object {
        const val WIDTH = 100f
        const val HEIGHT = 160f
        const val SHIP_BALANCED = 0
        const val SHIP_VIPER = 1
        const val SHIP_GUARD = 2

        private fun f(s: String): Float = s.toFloat()

        fun restore(state: String, random: Random = Random.Default): Aircraft? = runCatching {
            val p = state.split("|")
            if (p.size < 14 || p[0] != "v1") return null
            val enemies = p[10].split(";").filter { it.isNotEmpty() }.map { row ->
                val c = row.split(",")
                Enemy(f(c[0]), f(c[1]), c[2].toInt(), c[3].toInt(), c[4] == "1", f(c[5]), c[6].toLong())
            }
            val shots = p[11].split(";").filter { it.isNotEmpty() }.map { row ->
                val c = row.split(",")
                Shot(f(c[0]), f(c[1]), f(c[2]), c[3].toInt())
            }
            val foeShots = p[12].split(";").filter { it.isNotEmpty() }.map { row ->
                val c = row.split(",")
                Shot(f(c[0]), f(c[1]), f(c[2]), c[3].toInt())
            }
            val powers = p[13].split(";").filter { it.isNotEmpty() }.map { row ->
                val c = row.split(",")
                Power(f(c[0]), f(c[1]), c[2].toInt())
            }
            Aircraft(
                ship = p[1].toInt(),
                random = random,
                initialPx = f(p[2]),
                initialPy = f(p[3]),
                initialScore = p[4].toInt(),
                initialLives = p[5].toInt(),
                initialKills = p[6].toInt(),
                initialShieldMs = p[7].toLong(),
                initialRapidMs = p[8].toLong(),
                initialInvulnMs = p[9].toLong(),
                initialEnemies = enemies,
                initialShots = shots,
                initialFoeShots = foeShots,
                initialPowers = powers,
            )
        }.getOrNull()
    }
}
