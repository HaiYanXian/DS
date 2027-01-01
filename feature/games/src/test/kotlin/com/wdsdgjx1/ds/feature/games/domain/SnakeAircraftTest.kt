package com.wdsdgjx1.ds.feature.games.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SnakeRulesTest {
    @Test
    fun stepsOnSpeedAndKeepsLength() {
        val s = Snake(size = 10, mode = Snake.MODE_CLASSIC, speedMs = 100, random = Random(1), initialFood = 99)
        val head = s.body.first()
        assertEquals(55, head)
        s.update(99)
        assertEquals(head, s.body.first())
        s.update(1)
        assertEquals(56, s.body.first())
        assertEquals(3, s.body.size)
    }

    @Test
    fun eatsFoodAndGrows() {
        val s = Snake(size = 10, mode = Snake.MODE_CLASSIC, speedMs = 100, random = Random(1), initialFood = 56)
        s.update(100)
        assertEquals(10, s.score)
        assertEquals(1, s.eaten)
        assertEquals(4, s.body.size)
        assertTrue(s.food != 56)
    }

    @Test
    fun turnRejectsReverseAndQueuesTwo() {
        val s = Snake(size = 10, mode = Snake.MODE_CLASSIC, speedMs = 100, random = Random(1), initialFood = 99)
        s.turn(Snake.LEFT)
        s.update(100)
        assertEquals(Snake.RIGHT, s.dir)
        s.turn(Snake.UP)
        s.turn(Snake.LEFT)
        s.update(100)
        assertEquals(Snake.UP, s.dir)
        s.update(100)
        assertEquals(Snake.LEFT, s.dir)
    }

    @Test
    fun wrapModeCrossesEdgeAndClassicEnds() {
        val wrap = Snake(
            size = 10, mode = Snake.MODE_WRAP, speedMs = 100, random = Random(1),
            initialBody = listOf(5, 6, 7), initialDir = Snake.UP, initialFood = 80,
        )
        wrap.update(100)
        assertEquals(95, wrap.body.first())
        assertEquals(Snake.Status.RUNNING, wrap.status)

        val classic = Snake(
            size = 10, mode = Snake.MODE_CLASSIC, speedMs = 100, random = Random(1),
            initialBody = listOf(5, 6, 7), initialDir = Snake.UP, initialFood = 80,
        )
        classic.update(100)
        assertEquals(Snake.Status.GAME_OVER, classic.status)
    }

    @Test
    fun selfCollisionEndsGame() {
        val s = Snake(
            size = 10, mode = Snake.MODE_CLASSIC, speedMs = 100, random = Random(1),
            initialBody = listOf(55, 65, 75), initialDir = Snake.DOWN, initialFood = 8,
        )
        s.update(100)
        assertEquals(Snake.Status.GAME_OVER, s.status)
    }

    @Test
    fun mazeModeHasWalls() {
        val maze = Snake(size = 18, mode = Snake.MODE_MAZE, speedMs = 100, random = Random(2))
        assertTrue(maze.walls.isNotEmpty())
        assertTrue(maze.body.none { it in maze.walls })
    }

    @Test
    fun exportRestoreRoundTrip() {
        val s = Snake(size = 12, mode = Snake.MODE_WRAP, speedMs = Snake.SPEED_FAST, random = Random(5))
        repeat(20) { s.update(120) }
        val state = s.exportState()
        val r = Snake.restore(state, Random(5))
        assertNotNull(r)
        assertEquals(s.body, r!!.body)
        assertEquals(s.score, r.score)
        assertEquals(s.food, r.food)
        assertEquals(s.dir, r.dir)
        assertEquals(s.size, r.size)
        assertEquals(s.mode, r.mode)
        assertEquals(s.speedMs, r.speedMs)
    }
}

class AircraftRulesTest {
    @Test
    fun firesAndSpawnsAutomatically() {
        val a = Aircraft(ship = Aircraft.SHIP_BALANCED, random = Random(7))
        repeat(60) { a.update(16) }
        assertTrue(a.shots.isNotEmpty())
        assertTrue(a.enemies.isNotEmpty())
        assertEquals(Aircraft.Status.RUNNING, a.status)
    }

    @Test
    fun viperFiresTwoBulletsPerVolley() {
        val a = Aircraft(ship = Aircraft.SHIP_VIPER, random = Random(3))
        a.update(20)
        assertEquals(2, a.shots.size)
    }

    @Test
    fun movePlayerIsClamped() {
        val a = Aircraft(ship = Aircraft.SHIP_GUARD, random = Random(4))
        a.movePlayer(9999f, 9999f)
        assertTrue(a.px <= Aircraft.WIDTH - 6f)
        assertTrue(a.py <= Aircraft.HEIGHT - 8f)
        a.movePlayer(-9999f, -9999f)
        assertTrue(a.px >= 6f)
    }

    @Test
    fun bulletKillsEnemyAndScores() {
        val target = Aircraft.Enemy(x = 50f, y = 100f, hp = 1, kind = 0, elite = false, vx = 0f, fireCd = 900L)
        val a = Aircraft(ship = Aircraft.SHIP_BALANCED, random = Random(11), initialEnemies = listOf(target))
        var guard = 0
        while (a.kills == 0 && guard < 200) {
            a.update(16)
            guard++
        }
        assertEquals(1, a.kills)
        assertEquals(20, a.score)
        assertEquals(1, a.wave)
    }

    @Test
    fun exportRestoreRoundTrip() {
        val a = Aircraft(ship = Aircraft.SHIP_BALANCED, random = Random(9))
        repeat(200) { a.update(16) }
        val state = a.exportState()
        val r = Aircraft.restore(state, Random(9))
        assertNotNull(r)
        assertEquals(a.score, r!!.score)
        assertEquals(a.lives, r.lives)
        assertEquals(a.kills, r.kills)
        assertEquals(a.ship, r.ship)
        assertEquals(a.px, r.px, 0.001f)
        assertEquals(a.enemies.size, r.enemies.size)
        assertEquals(a.shots.size, r.shots.size)
    }
}
