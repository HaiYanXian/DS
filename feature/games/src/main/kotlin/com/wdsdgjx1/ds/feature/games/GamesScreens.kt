package com.wdsdgjx1.ds.feature.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wdsdgjx1.ds.core.common.Route

private val GAME_ITEMS: List<Pair<String, String>> = listOf(
        Route.gameGomoku("ai", "easy") to "五子棋（三档 AI + 双人 · 自动存档）",
        Route.gameChess("ai", "easy") to "中国象棋（三档 AI + 双人 · 自动存档）",
        Route.gameSudoku("easy") to "数独（简单/中等/困难 · 提示 · 自动存档）",
        Route.gameMines(9, 9, 10) to "扫雷（三档难度 · 首翻安全 · 自动存档）",
        Route.GAME_2048 to "2048（4×4 / 5×5 · 撤销 · 自动存档）",
        Route.GAME_TETRIS to "俄罗斯方块（三档起始速度 · 自动存档）",
        Route.GAME_HUARONG to "华容道（3×3 / 4×4 · 逆推可解 · 自动存档）",
        Route.GAME_SNAKE to "贪吃蛇（经典 / 穿墙 / 迷宫 · 三档速度 · 自动存档）",
        Route.GAME_AIRCRAFT to "飞机大战（三款战机 · 三档波次 · 自动存档）",
)

@Composable
fun GamesHubScreen(onOpen: (String) -> Unit) {
    val items = GAME_ITEMS
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("游戏", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        items.forEach { (route, label) ->
            OutlinedButton(onClick = { onOpen(route) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
        }
    }
}
