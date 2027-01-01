package com.wdsdgjx1.ds.feature.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wdsdgjx1.ds.core.common.AppLog
import com.wdsdgjx1.ds.core.data.db.TokenUsageDao
import com.wdsdgjx1.ds.core.data.db.TokenUsageEntity
import com.wdsdgjx1.ds.core.data.pref.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import com.wdsdgjx1.ds.core.common.HttpTransport
import com.wdsdgjx1.ds.core.common.UrlConnectionTransport

/**
 * AI 助手（MCP）页：
 * 1）用户自己填写 OpenAI 兼容接口（Base URL / API Key / 模型）；
 * 2）添加并连接 MCP 服务器（Streamable HTTP，可选 Bearer 令牌）；
 * 3）对话时把已连接服务器的工具作为 function 提供给模型，模型要调工具就由本应用去调 MCP tools/call，
 *    用量写入本机 token_usage 表。API Key 与令牌只存本机 DataStore，不写到日志。
 */
@Composable
fun AiChatScreen(
    settings: SettingsRepository,
    tokenUsageDao: TokenUsageDao,
    onBack: () -> Unit,
) {
    val transport = remember { UrlConnectionTransport() }
    val api = remember { AiApi(transport) }
    val scope = rememberCoroutineScope()

    val savedBase by settings.aiApiBase.collectAsStateWithLifecycle(initialValue = "")
    val savedKey by settings.aiApiKey.collectAsStateWithLifecycle(initialValue = "")
    val savedModel by settings.aiModel.collectAsStateWithLifecycle(initialValue = "")
    val savedServers by settings.mcpServers.collectAsStateWithLifecycle(initialValue = "")
    val savedChat by settings.aiChatHistory.collectAsStateWithLifecycle(initialValue = "")

    var baseInput by remember(savedBase) { mutableStateOf(savedBase) }
    var keyInput by remember(savedKey) { mutableStateOf(savedKey) }
    var modelInput by remember(savedModel) { mutableStateOf(savedModel) }

    var servers by remember(savedServers) { mutableStateOf(McpConfigCodec.decode(savedServers)) }
    val conns = remember { mutableStateMapOf<String, McpConn>() }
    val serverErrors = remember { mutableStateMapOf<String, String>() }

    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var newToken by remember { mutableStateOf("") }

    val lines = remember { mutableStateListOf<ChatLine>() }
    val apiMessages = remember { mutableStateListOf<AiMessage>() }
    var historyLoaded by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var tokenTotal by remember { mutableStateOf<Int?>(null) }

    val cfg = remember(savedBase, savedKey, savedModel) { AiConfig(savedBase, savedKey, savedModel) }

    LaunchedEffect(savedChat) {
        if (!historyLoaded) {
            val restored = ChatHistoryCodec.decode(savedChat)
            if (lines.isEmpty() && restored.isNotEmpty()) {
                lines.addAll(restored)
                restored.forEach { apiMessages += AiMessage(role = it.role, content = it.text) }
            }
            historyLoaded = true
        }
    }
    LaunchedEffect(Unit) {
        tokenTotal = withContext(Dispatchers.IO) { runCatching { tokenUsageDao.totalTokens() }.getOrNull() }
    }

    fun saveServers(next: List<McpServerConfig>) {
        servers = next
        scope.launch { settings.setMcpServers(McpConfigCodec.encode(next)) }
    }

    fun refreshConnections(announce: Boolean) {
        if (servers.none { it.enabled }) {
            if (announce) status = "先添加并启用一个 MCP 服务器"
            return
        }
        scope.launch {
            if (announce) status = "正在连接 MCP 服务器…"
            connectAll(transport, servers) { _, server, result ->
                result.onSuccess {
                    conns[server.id] = it
                    serverErrors.remove(server.id)
                }.onFailure {
                    conns.remove(server.id)
                    serverErrors[server.id] = it.message ?: it.javaClass.simpleName
                    AppLog.e("Ai", "MCP 连接失败：${server.name}", it)
                }
            }
            if (announce) {
                status = "已连接 ${conns.size} 个服务器，共 ${conns.values.sumOf { c -> c.tools.size }} 个工具"
            }
        }
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || busy) return
        if (!cfg.configured) {
            status = "请先在下方填写并保存接口配置（Base URL / API Key / 模型）"
            return
        }
        input = ""
        lines += ChatLine("user", text)
        apiMessages += AiMessage(role = "user", content = text)
        busy = true
        status = "正在请求模型…"
        scope.launch {
            try {
                if (conns.isEmpty() && servers.any { it.enabled }) {
                    connectAll(transport, servers) { _, server, result ->
                        result.onSuccess {
                            conns[server.id] = it
                            serverErrors.remove(server.id)
                        }.onFailure {
                            serverErrors[server.id] = it.message ?: it.javaClass.simpleName
                        }
                    }
                }
                val engine = AiChatEngine(api, cfg)
                val history = listOf(AiMessage("system", AiChatEngine.DEFAULT_SYSTEM_PROMPT)) + apiMessages.toList()
                val result = engine.run(
                    history = history,
                    tools = conns.values.flatMap { it.tools },
                    onStep = { status = it },
                    onUsage = { u ->
                        withContext(Dispatchers.IO) {
                            runCatching {
                                tokenUsageDao.insert(
                                    TokenUsageEntity(
                                        inputTokens = u.input,
                                        outputTokens = u.output,
                                        cacheTokens = u.cached,
                                        model = savedModel,
                                        timestamp = System.currentTimeMillis(),
                                    ),
                                )
                            }
                        }
                    },
                )
                val rest = if (result.messages.firstOrNull()?.role == "system") result.messages.drop(1) else result.messages
                apiMessages.clear()
                apiMessages.addAll(rest)
                lines += ChatLine("assistant", result.text)
                settings.setAiChatHistory(ChatHistoryCodec.encode(lines))
                withContext(Dispatchers.IO) { runCatching { tokenUsageDao.totalTokens() }.getOrNull() }
                    ?.let { tokenTotal = it }
                status = if (result.toolCalls > 0) "完成（调用了 ${result.toolCalls} 次 MCP 工具）" else ""
            } catch (e: Exception) {
                AppLog.e("Ai", "对话失败", e)
                lines += ChatLine("info", "失败：${e.message ?: e.javaClass.simpleName}")
                status = ""
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack) { Text("← 返回") }
            Text("AI 助手（MCP）", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Text(
            "本页把 DS 工具箱接到你自己配置的 AI 接口与 MCP 服务器。API Key 与令牌只存在本机 DataStore，不会写到日志或其他地方。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // 对话
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("对话", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "工具：${conns.size} 个服务器 / ${conns.values.sumOf { c -> c.tools.size }} 个；本应用累计 Token：${tokenTotal ?: "…"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (lines.isEmpty()) {
                    Text(
                        "还没有对话。填好下面的接口配置后在这里提问；模型可以调用你已经连接的 MCP 工具。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                lines.forEach { line ->
                    val bg = when (line.role) {
                        "user" -> MaterialTheme.colorScheme.primaryContainer
                        "assistant" -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.errorContainer
                    }
                    val label = when (line.role) {
                        "user" -> "我"
                        "assistant" -> "助手"
                        else -> "提示"
                    }
                    Surface(color = bg, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(label, style = MaterialTheme.typography.labelSmall)
                            Text(line.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("说点什么…") },
                        enabled = !busy,
                    )
                    Button(onClick = { send() }, enabled = !busy && input.isNotBlank()) { Text("发送") }
                }
                if (status.isNotBlank()) {
                    Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                OutlinedButton(
                    onClick = {
                        lines.clear()
                        apiMessages.clear()
                        status = ""
                        scope.launch { settings.setAiChatHistory("") }
                    },
                    enabled = !busy && lines.isNotEmpty(),
                ) { Text("清空对话") }
            }
        }

        // 接口配置
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AI 接口（OpenAI 兼容）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = baseInput,
                    onValueChange = { baseInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("接口地址 Base URL") },
                    placeholder = { Text("https://api.openai.com/v1") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                OutlinedTextField(
                    value = modelInput,
                    onValueChange = { modelInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("模型") },
                    placeholder = { Text("gpt-4o-mini") },
                    singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            settings.setAiApiBase(baseInput.trim())
                            settings.setAiApiKey(keyInput.trim())
                            settings.setAiModel(modelInput.trim())
                            status = "接口配置已保存"
                        }
                    }) { Text("保存接口配置") }
                    Text(
                        if (cfg.configured) "已配置：${cfg.model}" else "未配置",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // MCP 服务器
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MCP 服务器", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "支持 Streamable HTTP（JSON-RPC 2.0，JSON 或 SSE 响应）。需要 Bearer 认证的服务器把令牌填在“令牌”里。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (servers.isEmpty()) {
                    Text("还没有服务器。在下面填名称与地址后添加。", style = MaterialTheme.typography.bodySmall)
                }
                servers.forEach { s ->
                    val c = conns[s.id]
                    val err = serverErrors[s.id]
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.name.ifBlank { s.url }, style = MaterialTheme.typography.titleSmall)
                            Text(s.url, style = MaterialTheme.typography.bodySmall)
                            Text(
                                when {
                                    c != null -> "已连接 · ${c.tools.size} 个工具"
                                    err != null -> "连接失败：$err"
                                    s.enabled -> "未连接"
                                    else -> "已停用"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (err != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = s.enabled,
                            onCheckedChange = { v ->
                                if (!v) conns.remove(s.id)
                                saveServers(servers.map { if (it.id == s.id) it.copy(enabled = v) else it })
                            },
                        )
                        TextButton(onClick = {
                            conns.remove(s.id)
                            serverErrors.remove(s.id)
                            saveServers(servers.filter { it.id != s.id })
                        }) { Text("删除") }
                    }
                }
                OutlinedButton(onClick = { refreshConnections(announce = true) }, enabled = servers.isNotEmpty()) {
                    Text("连接 / 重新连接全部")
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("服务器名称") },
                    placeholder = { Text("例如 DeepWiki") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = newUrl,
                    onValueChange = { newUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("服务器地址") },
                    placeholder = { Text("https://mcp.deepwiki.com/mcp") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = newToken,
                    onValueChange = { newToken = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("令牌（可选，Bearer）") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Button(
                    onClick = {
                        val url = newUrl.trim()
                        if (url.isBlank()) {
                            status = "请填服务器地址"
                            return@Button
                        }
                        val next = servers + McpServerConfig(
                            id = UUID.randomUUID().toString().take(8),
                            name = newName.trim().ifBlank { url },
                            url = url,
                            token = newToken.trim(),
                            enabled = true,
                        )
                        saveServers(next)
                        newName = ""
                        newUrl = ""
                        newToken = ""
                        status = "已添加服务器，点“连接 / 重新连接全部”测试"
                    },
                ) { Text("添加服务器") }
            }
        }
    }
}

/** 逐个连接启用中的 MCP 服务器（initialize → tools/list），结果回给调用方更新 UI。 */
private suspend fun connectAll(
    transport: HttpTransport,
    servers: List<McpServerConfig>,
    onResult: (Int, McpServerConfig, Result<McpConn>) -> Unit,
) {
    for ((idx, s) in servers.withIndex()) {
        if (!s.enabled) continue
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val client = McpClient(transport, s)
                val serverName = client.initialize()
                val tools = client.listTools()
                McpConn(
                    serverName = serverName,
                    tools = tools.map { t ->
                        BoundTool(
                            functionName = McpToolNaming.functionName(idx, t.name),
                            serverName = s.name.ifBlank { serverName },
                            client = client,
                            tool = t,
                        )
                    },
                )
            }
        }
        onResult(idx, s, result)
    }
}
