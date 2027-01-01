package com.wdsdgjx1.ds.feature.tools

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

private val TOOL_ITEMS: List<Pair<String, String>> = listOf(
        Route.AI_CHAT to "AI 助手（MCP）",
        Route.TOOL_CACHE to "应用缓存数据清理",
        Route.TOOL_COUNTDOWN to "倒数日",
        Route.TOOL_MATH to "数学计算机（下一阶段）",
        Route.TOOL_TRANSLATE to "翻译（下一阶段）",
        Route.TOOL_DICTIONARY to "字典（下一阶段）",
)

@Composable
fun ToolsHubScreen(onOpen: (String) -> Unit) {
    val items = TOOL_ITEMS
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("工具", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        items.forEach { (route, label) ->
            OutlinedButton(onClick = { onOpen(route) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
        }
    }
}
