package com.wdsdgjx1.ds.feature.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetStateTest {

    @Test
    fun levelAndExpProgress() {
        assertEquals(1, PetState(exp = 0).level)
        assertEquals(0, PetState(exp = 0).expInLevel)
        assertEquals(2, PetState(exp = 100).level)
        assertEquals(50, PetState(exp = 150).expInLevel)
    }

    @Test
    fun decayAppliesPerWholeHourAndCapsAtOneDay() {
        val base = PetState(exp = 10, fullness = 70, mood = 70, updatedAtMs = 1_000_000L)
        // 不到 1 小时：不变
        assertEquals(base, base.decayedTo(1_000_000L + 30 * 60_000L))
        // 1 小时：饱食 -6、心情 -4
        val oneHour = base.decayedTo(1_000_000L + PetState.HOUR_MS)
        assertEquals(64, oneHour.fullness)
        assertEquals(66, oneHour.mood)
        assertEquals(1_000_000L + PetState.HOUR_MS, oneHour.updatedAtMs)
        // 5 小时
        val fiveHours = base.decayedTo(1_000_000L + 5 * PetState.HOUR_MS)
        assertEquals(70 - 6 * 5, fiveHours.fullness)
        assertEquals(70 - 4 * 5, fiveHours.mood)
        // 离线很久：最多按 24 小时衰减，且不会变负
        val longAway = base.decayedTo(1_000_000L + 100 * PetState.HOUR_MS)
        assertEquals(0, longAway.fullness)
        assertEquals(0, longAway.mood)
        // 首次初始化（updatedAtMs = 0）只补时间戳，不衰减
        val fresh = PetState.INITIAL.decayedTo(5_000L)
        assertEquals(5_000L, fresh.updatedAtMs)
        assertEquals(PetState.INITIAL.fullness, fresh.fullness)
    }

    @Test
    fun interactionsClampValuesAndAddExp() {
        val fed = PetState(fullness = 90, mood = 98, exp = 0).fed()
        assertEquals(100, fed.fullness)
        assertEquals(100, fed.mood)
        assertEquals(6, fed.exp)
        val played = PetState(fullness = 3, mood = 90, exp = 0).played()
        assertEquals(0, played.fullness)
        assertEquals(100, played.mood)
        assertEquals(12, played.exp)
        val patted = PetState(mood = 95, exp = 0).patted()
        assertEquals(100, patted.mood)
        assertEquals(4, patted.exp)
    }

    @Test
    fun encodeDecodeRoundTripsAndRejectsGarbage() {
        val s = PetState(exp = 320, fullness = 55, mood = 65, updatedAtMs = 123456789L)
        assertEquals(s, PetState.decode(s.encode()))
        assertEquals(PetState.INITIAL, PetState.decode(null))
        assertEquals(PetState.INITIAL, PetState.decode("garbage"))
        assertEquals(PetState.INITIAL, PetState.decode("v1|a|b|c|d"))
        // 越界值会被钐到合法范围
        val clamped = PetState.decode("v1|-5|999|-3|100")
        assertEquals(0, clamped.exp)
        assertEquals(100, clamped.fullness)
        assertEquals(0, clamped.mood)
    }

    @Test
    fun faceAndMoodLabelFollowState() {
        assertTrue(PetState(fullness = 10, mood = 90).face().contains("･_･"))
        assertEquals("饿了…", PetState(fullness = 10, mood = 90).moodLabel())
        assertEquals("超开心", PetState(mood = 90).moodLabel())
        assertTrue(PetState(mood = 90).face().contains("▽"))
    }
}
