package com.wdsdgjx1.ds.feature.tools

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 字典：先查内置常用词表（离线），再补有道英汉简释与 Free Dictionary API 的英英释义/音标/例句。
 * 每个结果都带来源标签；完全没有结果时提示未找到，不编造。
 */
@Composable
fun DictionaryScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(listOf<DictEntry>()) }
    var recent by remember { mutableStateOf(listOf<String>()) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var searchId by remember { mutableStateOf(0) }

    fun search(word: String) {
        val q = word.trim()
        if (q.isEmpty()) {
            status = "先输入要查的词"
            return
        }
        if (busy) return
        busy = true
        status = "查询中…"
        entries = emptyList()
        val id = searchId + 1
        searchId = id
        scope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { DictApi.lookup(q) } }
            if (id != searchId) return@launch   // 已清空/已发起新查询，丢弃这次结果
            r.onSuccess { list ->
                entries = list
                if (list.isEmpty()) {
                    status = "没有查到「$q」：内置词表 ${OfflineTexts.wordCount} 词里没有，在线接口也没返回释义"
                } else {
                    status = ""
                    recent = (listOf(q) + recent.filter { it != q }).take(8)
                }
            }.onFailure {
                status = "查询失败：${it.message ?: it.javaClass.simpleName}"
            }
            busy = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack) { Text("← 返回") }
            Text("字典", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("要查的词") },
                    placeholder = { Text("英汉词或英文单词，例如 apple / book / hello") },
                    singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { search(query) }, enabled = !busy && query.isNotBlank()) { Text(if (busy) "查询中…" else "查询") }
                    OutlinedButton(
                        onClick = {
                            query = ""
                            entries = emptyList()
                            status = ""
                            searchId += 1
                            busy = false
                        },
                    ) { Text("清空") }
                }
                if (recent.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        recent.forEach { w ->
                            FilterChip(selected = false, onClick = { query = w; search(w) }, label = { Text(w) })
                        }
                    }
                }
            }
        }

        if (status.isNotBlank()) {
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        entries.forEach { e ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(e.word, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (e.phonetic.isNotBlank()) {
                            Text(e.phonetic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    e.explains.forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodyMedium)
                    }
                    e.examples.forEach { ex ->
                        Text("例：$ex", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "来源：${e.source}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Text(
            "内置常用词 ${OfflineTexts.wordCount} 条（离线可查）；在线补充：有道 suggest（英汉简释）与 Free Dictionary API（英英释义、音标、例句，仅英文单词）。" +
                "两个接口都是公开免费端点，非官方、无 SLA。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
