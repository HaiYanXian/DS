package com.wdsdgjx1.ds.feature.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val KEY_ROWS = listOf(
    listOf("7", "8", "9", "÷", "⌫", "C"),
    listOf("4", "5", "6", "×", "(", ")"),
    listOf("1", "2", "3", "−", "^", "%"),
    listOf("0", ".", "π", "+", "√", "!"),
    listOf("sin", "cos", "tan", "ln", "log", "e"),
)

/**
 * 数学计算机：纯本地求值（CalcEngine），边敲边算，支持角度/弧度、函数、阶乘、百分号与历史记录。
 */
@Composable
fun CalculatorScreen(onBack: () -> Unit) {
    var expr by remember { mutableStateOf("") }
    var degrees by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var history by remember { mutableStateOf(listOf<Pair<String, String>>()) }

    val preview: String = remember(expr, degrees) {
        if (expr.isBlank()) "" else runCatching { CalcEngine.evaluateToText(expr, degrees) }.getOrNull().orEmpty()
    }

    fun press(key: String) {
        when (key) {
            "C" -> {
                expr = ""
                error = null
            }
            "⌫" -> {
                expr = expr.dropLast(1)
                error = null
            }
            "=" -> {
                runCatching { CalcEngine.evaluateToText(expr, degrees) }
                    .onSuccess { r ->
                        history = (listOf(expr.trim() to r) + history).take(20)
                        error = null
                    }
                    .onFailure { error = it.message ?: "计算失败" }
            }
            "÷" -> expr += "/"
            "×" -> expr += "*"
            "−" -> expr += "-"
            "sin", "cos", "tan", "ln", "log" -> expr += "$key("
            else -> expr += key
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack) { Text("← 返回") }
            Text("数学计算机", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = expr,
                    onValueChange = { expr = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("表达式") },
                    placeholder = { Text("例如 2*(3+4)^2 、sin(30) 、sqrt(2) 、1/3") },
                )
                val line = when {
                    error != null -> "错误：$error"
                    preview.isNotEmpty() -> "= $preview"
                    else -> " "
                }
                Text(
                    text = line,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !degrees, onClick = { degrees = false }, label = { Text("弧度") })
                    FilterChip(selected = degrees, onClick = { degrees = true }, label = { Text("角度") })
                    Button(onClick = { press("=") }, enabled = expr.isNotBlank()) { Text("计算 =") }
                }
            }
        }

        KEY_ROWS.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    Button(
                        onClick = { press(key) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
                    ) { Text(key) }
                }
            }
        }

        Text(
            CalcEngine.HINTS,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (history.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("历史", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { history = emptyList() }) { Text("清空") }
                    }
                    history.forEach { (e, r) ->
                        Text(
                            "$e = $r",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
