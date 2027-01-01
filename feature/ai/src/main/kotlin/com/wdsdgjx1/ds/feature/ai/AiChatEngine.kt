package com.wdsdgjx1.ds.feature.ai

import com.wdsdgjx1.ds.core.common.AppLog
import com.wdsdgjx1.ds.core.common.Json
import com.wdsdgjx1.ds.core.common.asObj

/** 已连接 MCP 服务器提供的工具，并绑定到合法的 AI function 名。 */
data class BoundTool(
    val functionName: String,
    val serverName: String,
    val client: McpClient,
    val tool: McpTool,
)

/** 一次成功连接的 MCP 会话及其工具。 */
data class McpConn(val serverName: String, val tools: List<BoundTool>)

data class AiChatResult(
    val text: String,
    val messages: List<AiMessage>,
    val rounds: Int,
    val toolCalls: Int,
)

object McpToolNaming {
    /** AI function 名只允许字母/数字/下划线/短横线：m{服务器序号}_{工具名} */
    fun functionName(serverIndex: Int, toolName: String): String =
        "m${serverIndex}_" + toolName.map { ch ->
            if (ch.isLetterOrDigit() || ch == '_' || ch == '-') ch else '_'
        }.joinToString("")
}

/**
 * 对话循环：发给模型（附 MCP 工具定义）→ 模型要调工具 → 调 MCP tools/call → 结果回填，
 * 直到模型返回文本或达到轮次上限。用量通过 onUsage 回调交给调用方落库。
 */
class AiChatEngine(
    private val api: AiApi,
    private val cfg: AiConfig,
    private val maxRounds: Int = 4,
) {
    suspend fun run(
        history: List<AiMessage>,
        tools: List<BoundTool>,
        onStep: suspend (String) -> Unit = {},
        onUsage: suspend (AiUsage) -> Unit = {},
    ): AiChatResult {
        val messages = history.toMutableList()
        val defs = tools.map { t ->
            mapOf(
                "type" to "function",
                "function" to mapOf(
                    "name" to t.functionName,
                    "description" to "[${t.serverName}] ${t.tool.description}".take(600),
                    "parameters" to t.tool.inputSchema.ifEmpty {
                        mapOf("type" to "object", "properties" to emptyMap<String, Any?>())
                    },
                ),
            )
        }
        var rounds = 0
        var toolCalls = 0
        while (true) {
            val completion = api.complete(cfg, messages, defs)
            completion.usage?.let { onUsage(it) }
            val msg = completion.message
            messages += msg
            if (msg.toolCalls.isEmpty() || rounds >= maxRounds) {
                val text = msg.content.ifBlank {
                    if (rounds >= maxRounds) "已达到工具调用轮次上限（$maxRounds 轮），先停在这里。"
                    else "（模型没有返回文本）"
                }
                return AiChatResult(text, messages, rounds, toolCalls)
            }
            rounds++
            for (call in msg.toolCalls) {
                toolCalls++
                val bound = tools.firstOrNull { it.functionName == call.name }
                val args = call.arguments.takeIf { it.isNotBlank() }
                    ?.let { runCatching { Json.parse(it).asObj() }.getOrNull() }
                    ?: emptyMap()
                val output = if (bound == null) {
                    "没有找到名为 ${call.name} 的工具"
                } else {
                    onStep("调用工具 ${bound.serverName} · ${bound.tool.name}")
                    try {
                        val r = bound.client.callTool(bound.tool.name, args)
                        if (r.isError) "工具返回错误：${r.text}" else r.text
                    } catch (e: Exception) {
                        AppLog.e("Ai", "MCP 工具调用失败：${bound.tool.name}", e)
                        "工具调用失败：${e.message ?: e.javaClass.simpleName}"
                    }
                }
                messages += AiMessage(role = "tool", content = output.take(MAX_TOOL_OUTPUT), toolCallId = call.id)
            }
        }
    }

    companion object {
        const val MAX_TOOL_OUTPUT = 8000
        const val DEFAULT_SYSTEM_PROMPT =
            "你是 DS 工具箱内置的助手。回答要简洁、准确。需要外部信息或工具能力时，优先调用提供的 MCP 工具，不要编造工具返回的结果。"
    }
}
