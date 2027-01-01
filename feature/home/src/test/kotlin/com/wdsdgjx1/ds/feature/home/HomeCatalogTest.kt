package com.wdsdgjx1.ds.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCatalogTest {

    @Test
    fun filter_matchesTitleAndSubtitle_andBlankReturnsAll() {
        assertEquals(HomeCatalog.items, HomeCatalog.filter("   "))
        val gomoku = HomeCatalog.filter("五子")
        assertEquals(listOf("gomoku"), gomoku.map { it.id })
        val games = HomeCatalog.filter("AI")
        assertTrue(games.any { it.id == "gomoku" })
        assertTrue(HomeCatalog.filter("不存在的关键词").isEmpty())
    }

    @Test
    fun applyOrder_keepsKnownOrder_appendsNew_andDropsUnknown() {
        val ordered = HomeCatalog.applyOrder("music,ghost,gomoku")
        assertEquals("music", ordered.first().id)
        assertEquals("gomoku", ordered[1].id)
        assertEquals(HomeCatalog.items.size, ordered.size)
        assertEquals(HomeCatalog.items.map { it.id }.toSet(), ordered.map { it.id }.toSet())
        assertEquals(HomeCatalog.items, HomeCatalog.applyOrder(""))
    }

    @Test
    fun moveBySteps_swapsColumnsAndRows() {
        val list = HomeCatalog.applyOrder("")
        val right = HomeCatalog.moveBySteps(list, 0, 1, 0)
        assertEquals(list[1].id, right[0].id)
        assertEquals(list[0].id, right[1].id)
        val down = HomeCatalog.moveBySteps(list, 0, 0, 1)
        assertEquals(list[1].id, down[0].id)
        assertEquals(list[2].id, down[1].id)
        assertEquals(list[0].id, down[2].id)
        // 越界钳制到末尾，不丢元素
        val far = HomeCatalog.moveBySteps(list, 0, 0, 99)
        assertEquals(list[0].id, far.last().id)
        assertEquals(list.size, far.size)
    }

    @Test
    fun encodeOrder_roundTrips() {
        val list = HomeCatalog.applyOrder("")
        val moved = HomeCatalog.moveTo(list, 0, 5)
        val encoded = HomeCatalog.encodeOrder(moved)
        val decoded = HomeCatalog.applyOrder(encoded)
        assertEquals(moved.map { it.id }, decoded.map { it.id })
    }
}
