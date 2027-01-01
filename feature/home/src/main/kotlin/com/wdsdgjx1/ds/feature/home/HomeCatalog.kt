package com.wdsdgjx1.ds.feature.home

import com.wdsdgjx1.ds.core.common.Route

/** 首页「★ 推荐」卡片数据。 */
data class RecommendItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String,
    val glyph: String,
    val accentSlot: Int,
)

/** 首页推荐卡片目录与纯逻辑（过滤/排序），便于单测。 */
object HomeCatalog {
    const val COLUMNS = 2

    val items: List<RecommendItem> = listOf(
        RecommendItem("gomoku", "五子棋", "15×15 · 三档 AI / 双人", Route.gameGomoku("ai", "easy"), "五", 0),
        RecommendItem("sudoku", "数独", "唯一解 · 三档难度", Route.gameSudoku("easy"), "数", 1),
        RecommendItem("mines", "扫雷", "首翻安全 · 长按标记", Route.gameMines(9, 9, 10), "雷", 2),
        RecommendItem("game2048", "2048", "撤销 · 最高分", Route.GAME_2048, "2", 3),
        RecommendItem("chess", "中国象棋", "三档 AI / 双人", Route.gameChess("ai", "easy"), "象", 4),
        RecommendItem("tetris", "俄罗斯方块", "7-bag · 硬降 · 消行", Route.GAME_TETRIS, "方", 5),
        RecommendItem("huarong", "华容道", "3×3 / 4×4 滑块", Route.GAME_HUARONG, "华", 6),
        RecommendItem("snake", "贪吃蛇", "三模式 · 三档速度", Route.GAME_SNAKE, "蛇", 12),
        RecommendItem("aircraft", "飞机大战", "三款战机 · 波次挑战", Route.GAME_AIRCRAFT, "机", 13),
        RecommendItem("countdown", "倒数日", "事件倒数 · 日期计算", Route.TOOL_COUNTDOWN, "日", 7),
        RecommendItem("cache", "缓存清理", "应用缓存数据清理", Route.TOOL_CACHE, "清", 8),
        RecommendItem("math", "数学计算机", "表达式计算（下一阶段）", Route.TOOL_MATH, "算", 8),
        RecommendItem("translate", "翻译", "在线翻译（下一阶段）", Route.TOOL_TRANSLATE, "译", 9),
        RecommendItem("dictionary", "字典", "在线字典（下一阶段）", Route.TOOL_DICTIONARY, "典", 10),
        RecommendItem("music", "音乐", "本地音频 · 通知栏控制", Route.MUSIC_HOME, "♪", 11),
        RecommendItem("ai", "AI 助手（MCP）", "自定义接口 · MCP 工具调用", Route.AI_CHAT, "AI", 14),
    )

    /** 搜索框实时过滤：按标题/副标题包含匹配。 */
    fun filter(query: String, source: List<RecommendItem> = items): List<RecommendItem> {
        val q = query.trim()
        if (q.isEmpty()) return source
        return source.filter {
            it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
        }
    }

    fun encodeOrder(list: List<RecommendItem>): String = list.joinToString(",") { it.id }

    /** 应用已保存顺序：无效 id 丢弃，目录中新增的卡片追加到末尾。 */
    fun applyOrder(savedOrder: String, source: List<RecommendItem> = items): List<RecommendItem> {
        if (savedOrder.isBlank()) return source
        val byId = source.associateBy { it.id }
        val head = savedOrder.split(",")
            .mapNotNull { byId[it.trim()] }
            .distinctBy { it.id }
            .toMutableList()
        val seen = head.map { it.id }.toSet()
        head += source.filter { it.id !in seen }
        return head
    }

    fun moveTo(list: List<RecommendItem>, fromIndex: Int, toIndex: Int): List<RecommendItem> {
        if (fromIndex !in list.indices) return list
        val target = toIndex.coerceIn(list.indices)
        if (target == fromIndex) return list
        val m = list.toMutableList()
        val item = m.removeAt(fromIndex)
        m.add(target, item)
        return m
    }

    /** 长按拖动后按网格步数重排（2 列）。 */
    fun moveBySteps(list: List<RecommendItem>, fromIndex: Int, stepsCol: Int, stepsRow: Int): List<RecommendItem> {
        if (fromIndex !in list.indices) return list
        return moveTo(list, fromIndex, fromIndex + stepsCol + stepsRow * COLUMNS)
    }
}
