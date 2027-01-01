package com.wdsdgjx1.ds.core.common

/** 路由集中定义（模块_页面）。参数仅允许简单枚举/数值，不拼密钥。 */
object Route {
    const val SPLASH = "splash_edxui"
    const val HOME = "home_main"
    const val SETTINGS = "home_settings"
    const val CUSTOMIZATION = "home_customization"
    const val GAMES_HUB = "games_hub"
    const val TOOLS_HUB = "tools_hub"
    const val MUSIC_HOME = "music_home"
    const val OVERLAY_PANEL = "overlay_panel"

    fun gameChess(mode: String, difficulty: String) = "games_chess?mode=$mode&difficulty=$difficulty"
    fun gameGomoku(mode: String, difficulty: String) = "games_gomoku?mode=$mode&difficulty=$difficulty"
    fun gameSudoku(difficulty: String) = "games_sudoku?difficulty=$difficulty"
    fun gameMines(w: Int, h: Int, mines: Int) = "games_mines?w=$w&h=$h&mines=$mines"
    const val GAME_2048 = "games_2048"
    const val GAME_TETRIS = "games_tetris"
    const val GAME_HUARONG = "games_huarong"
    const val GAME_SNAKE = "games_snake"
    const val GAME_AIRCRAFT = "games_aircraft"
    const val TOOL_MATH = "tools_math"
    const val TOOL_TRANSLATE = "tools_translate"
    const val TOOL_DICTIONARY = "tools_dictionary"
    const val TOOL_COUNTDOWN = "tools_countdown"
    const val TOOL_CACHE = "tools_cache_cleaner"
    const val MUSIC_LOGIN = "music_login"
    const val AI_CHAT = "ai_chat"
}
