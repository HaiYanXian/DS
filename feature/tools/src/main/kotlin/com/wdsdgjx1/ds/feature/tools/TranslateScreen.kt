package com.wdsdgjx1.ds.feature.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SOURCE_CODES = listOf("auto", "zh-CN", "en", "ja", "ko")
private val TARGET_CODES = listOf("zh-CN", "en", "ja", "ko", "fr", "de", "es", "ru")

/**
 * 翻译：在线先试 Google 公开端点再试 MyMemory，都不可用时回退到内置常用短语；
 * 结果会标注来源，不假装离线能翻任意句子。
 */
@Composable
fun TranslateScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var from by remember { mutableStateOf("auto") }
    var to by remember { mutableStateOf("zh-CN") }
    var result by remember { mutableStateOf<TranslateResult?>(null) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var runId by remember { mutableStateOf(0) }

    fun copyOut() {
        val t = result?.text ?: return
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("translate", t))
        }
        status = "已复制译文"
    }

    fun run() {
        val text = input.trim()
        if (text.isEmpty()) {
            status = "先输入要翻译的内容"
            return
        }
        if (busy) return
        busy = true
        status = "翻译中…"
        result = null
        val id = runId + 1
        runId = id
        scope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { TranslateApi.translate(text, from, to) } }
            if (id != runId) return@launch   // 已清空/已发起新请求，丢弃这次结果
            r.onSuccess {
                result = it
                status = ""
            }.onFailure {
                status = "翻译失败：${it.message ?: it.javaClass.simpleName}"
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
            Text("翻译", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("源语言", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SOURCE_CODES.forEach { code ->
                        FilterChip(
                            selected = from == code,
                            onClick = { from = code },
                            label = { Text(TranslateApi.label(code)) },
                        )
                    }
                }
                Text("目标语言", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TARGET_CODES.forEach { code ->
                        FilterChip(
                            selected = to == code,
                            onClick = { to = code },
                            label = { Text(TranslateApi.label(code)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("要翻译的内容") },
                    placeholder = { Text("输入文字，或试试离线短语表里的句子，例如 hello / 你好") },
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { run() }, enabled = !busy && input.isNotBlank()) { Text(if (busy) "翻译中…" else "翻译") }
                    OutlinedButton(
                        onClick = {
                            val oldTo = to
                            val oldFrom = if (from == "auto") TranslateApi.detect(input) else from
                            from = oldTo
                            to = if (oldFrom == oldTo) "en" else oldFrom
                        },
                    ) { Text("互换") }
                    OutlinedButton(
                        onClick = {
                            input = ""
                            result = null
                            status = ""
                            runId += 1
                            busy = false
                        },
                    ) { Text("清空") }
                }
            }
        }

        result?.let { r ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("译文", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(r.text, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "来源：${r.provider}" + if (r.detected.isNotBlank()) " · 检测语言：${TranslateApi.label(r.detected)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = { copyOut() }) { Text("复制译文") }
                }
            }
        }

        if (status.isNotBlank()) {
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Text(
            "在线翻译依次尝试 Google 公开端点与 MyMemory（均为公开免费接口，非官方、无 SLA，可能限流或不可用）；" +
                "都不可用时只能用内置常用短语（共 ${OfflineTexts.phraseCount} 句）做整句对照，其余句子会提示失败而不编造译文。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
