package com.wdsdgjx1.ds.feature.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcTest {

    @Test
    fun parsesTimestampsAndSorts() {
        val text = """
            [ti:测试]
            [00:02.50]第二句
            [00:00.10]第一句
            [01:00]一分钟
            [00:01.5]半秒句
            [00:03.00][00:05.00]重复句
        """.trimIndent()
        val lines = Lrc.parse(text)
        assertEquals(6, lines.size)
        assertEquals(100L, lines[0].timeMs)
        assertEquals("第一句", lines[0].text)
        assertEquals(1500L, lines[1].timeMs)
        assertEquals(2500L, lines[2].timeMs)
        assertEquals(3000L, lines[3].timeMs)
        assertEquals(5000L, lines[4].timeMs)
        assertEquals(60000L, lines[5].timeMs)
        assertTrue(lines.zipWithNext().all { (a, b) -> a.timeMs <= b.timeMs })
    }

    @Test
    fun currentIndexTracksPosition() {
        val lines = listOf(LrcLine(500, "a"), LrcLine(1500, "b"), LrcLine(3000, "c"))
        assertEquals(-1, Lrc.currentIndex(lines, 0))
        assertEquals(0, Lrc.currentIndex(lines, 500))
        assertEquals(0, Lrc.currentIndex(lines, 1499))
        assertEquals(1, Lrc.currentIndex(lines, 1500))
        assertEquals(2, Lrc.currentIndex(lines, 99999))
        assertEquals(-1, Lrc.currentIndex(emptyList(), 1000))
    }
}
