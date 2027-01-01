package com.wdsdgjx1.ds.feature.ai

import com.wdsdgjx1.ds.core.common.Json
import com.wdsdgjx1.ds.core.common.asArr
import com.wdsdgjx1.ds.core.common.asInt
import com.wdsdgjx1.ds.core.common.asObj
import com.wdsdgjx1.ds.core.common.asText
import com.wdsdgjx1.ds.core.common.HttpTransport

/** OpenAI 兼容接口配置（由用户在设置里填写，只存本机）。 */
data class AiConfig(val baseUrl: String, val apiKey: String, val model: String) {
    val endpoint: String
        get() {
            val b = baseUrl.trim().trimEnd('/')
            return if (b.endsWith("/chat/completions")) b else "$b/chat/completions"
        }
    val configured: Boolean
        get() = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()
}

data class AiUsage(val input: Int, val output: Int, val cached: Int)

data class AiToolCall(val id: String, val name: String, val arguments: String)

data class AiMessage(
    val role: String,
    val content: String,
    val toolCallId: String? = null,
    val toolCalls: List<AiToolCall> = emptyList(),
)

data class AiCompletion(val message: AiMessage, val usage: AiUsage?)

/** AI 接口调用失败。 */
open class AiException(message: String) : Exception(message)

/** OpenAI 兼容 /chat/completions 客户端（非流式，支持 function calling）。 */
class AiApi(private val transport: HttpTransport) {

    suspend fun complete(
        cfg: AiConfig,
        messages: List<AiMessage>,
        tools: List<Map<String, Any?>>,
    ): AiCompletion {
        val body = buildMap<String, Any?> {
            put("model", cfg.model)
            put("messages", messages.map { encodeMessage(it) })
            put("stream", false)
            if (tools.isNotEmpty()) {
                put("tools", tools)
                put("tool_choice", "auto")
            }
        }
        val headers = mapOf(
            "Authorization" to "Bearer ${cfg.apiKey}",
            "Accept" to "application/json",
        )
        val res = try {
            transport.post(cfg.endpoint, headers, Json.stringify(body))
        } catch (e: Exception) {
            throw AiException("网络请求失败：${e.message ?: e.javaClass.simpleName}")
        }
        val root = Json.parseObject(res.body)
        if (res.code !in 200..299) {
            val detail = root?.get("error").asObj()?.get("message").asText()
                ?: root?.get("message").asText()
                ?: res.body.take(200)
            throw AiException("接口返回 HTTP ${res.code}：$detail")
        }
        val choice = root?.get("choices").asArr()?.firstOrNull().asObj()
        val msg = choice?.get("message").asObj() ?: throw AiException("响应里没有 choices[0].message")
        val content = msg["content"].asText() ?: ""
        val calls = msg["tool_calls"].asArr()?.mapIndexedNotNull { idx, item ->
            val o = item.asObj() ?: return@mapIndexedNotNull null
            val fn = o["function"].asObj() ?: return@mapIndexedNotNull null
            val name = fn["name"].asText()?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val args = fn["arguments"].asText() ?: Json.stringify(fn["arguments"])
            AiToolCall(
                id = o["id"].asText()?.takeIf { it.isNotBlank() } ?: "call_$idx",
                name = name,
                arguments = args,
            )
        } ?: emptyList()
        val usage = root?.get("usage").asObj()?.let { u ->
            AiUsage(
                input = u["prompt_tokens"].asInt() ?: 0,
                output = u["completion_tokens"].asInt() ?: 0,
                cached = u["prompt_tokens_details"].asObj()?.get("cached_tokens").asInt() ?: 0,
            )
        }
        return AiCompletion(AiMessage(role = "assistant", content = content, toolCalls = calls), usage)
    }

    private fun encodeMessage(m: AiMessage): Map<String, Any?> = when {
        m.role == "tool" -> mapOf(
            "role" to "tool",
            "content" to m.content,
            "tool_call_id" to (m.toolCallId ?: ""),
        )
        m.role == "assistant" && m.toolCalls.isNotEmpty() -> mapOf(
            "role" to "assistant",
            "content" to m.content.takeIf { it.isNotEmpty() },
            "tool_calls" to m.toolCalls.map { tc ->
                mapOf(
                    "id" to tc.id,
                    "type" to "function",
                    "function" to mapOf("name" to tc.name, "arguments" to tc.arguments),
                )
            },
        )
        else -> mapOf("role" to m.role, "content" to m.content)
    }
}
