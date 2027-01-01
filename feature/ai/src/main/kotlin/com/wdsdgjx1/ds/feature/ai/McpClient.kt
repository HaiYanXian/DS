package com.wdsdgjx1.ds.feature.ai

import com.wdsdgjx1.ds.core.common.AppInfo
import com.wdsdgjx1.ds.core.common.Json
import com.wdsdgjx1.ds.core.common.asArr
import com.wdsdgjx1.ds.core.common.asBool
import com.wdsdgjx1.ds.core.common.asInt
import com.wdsdgjx1.ds.core.common.asObj
import com.wdsdgjx1.ds.core.common.asText
import com.wdsdgjx1.ds.core.common.HttpTransport

/** 一个 MCP 服务器配置（只保存在本机 DataStore，由用户自己填写）。 */
data class McpServerConfig(
    val id: String,
    val name: String,
    val url: String,
    val token: String = "",
    val enabled: Boolean = true,
)

/** MCP 工具定义（名字 / 说明 / 入参 JSON Schema）。 */
data class McpTool(
    val name: String,
    val description: String,
    val inputSchema: Map<String, Any?>,
)

/** tools/call 的文本结果。 */
data class McpToolResult(val text: String, val isError: Boolean)

/** MCP 交互失败（网络、HTTP 状态、JSON-RPC error）。 */
open class McpException(message: String) : Exception(message)

/** MCP 服务器列表的 JSON 编解码（存 DataStore）。 */
object McpConfigCodec {
    fun encode(list: List<McpServerConfig>): String = Json.stringify(list.map { encodeOne(it) })

    fun decode(text: String): List<McpServerConfig> =
        runCatching { Json.parse(text).asArr() }.getOrNull()
            ?.mapNotNull { it.asObj()?.let(::decodeOne) }
            ?: emptyList()

    fun encodeOne(c: McpServerConfig): Map<String, Any?> = mapOf(
        "id" to c.id,
        "name" to c.name,
        "url" to c.url,
        "token" to c.token,
        "enabled" to c.enabled,
    )

    fun decodeOne(o: Map<String, Any?>): McpServerConfig? {
        val id = o["id"].asText()?.takeIf { it.isNotBlank() } ?: return null
        val url = o["url"].asText()?.takeIf { it.isNotBlank() } ?: return null
        return McpServerConfig(
            id = id,
            name = o["name"].asText()?.takeIf { it.isNotBlank() } ?: url,
            url = url,
            token = o["token"].asText() ?: "",
            enabled = o["enabled"].asBool() ?: true,
        )
    }
}

/**
 * MCP 客户端（Streamable HTTP + JSON-RPC 2.0）。
 * 只实现本应用需要的三件事：initialize、tools/list、tools/call。
 * 一次实例就是一条会话（记住 Mcp-Session-Id）。
 */
class McpClient(
    private val transport: HttpTransport,
    private val cfg: McpServerConfig,
    private val protocolVersion: String = "2025-06-18",
) {
    var sessionId: String? = null
        private set
    private var nextId = 1

    /** 握手；返回服务器名（serverInfo.name）。 */
    suspend fun initialize(): String {
        val result = rpc(
            "initialize",
            mapOf(
                "protocolVersion" to protocolVersion,
                "capabilities" to emptyMap<String, Any?>(),
                "clientInfo" to mapOf("name" to "ds-toolbox", "version" to AppInfo.VERSION_NAME),
            ),
        )
        // 通知失败不影响后续调用（部分服务器无此方法也能直接 tools/list）
        runCatching { notify("notifications/initialized") }
        val info = result.asObj()?.get("serverInfo").asObj()
        return info?.get("name").asText() ?: "MCP"
    }

    suspend fun listTools(): List<McpTool> {
        val result = rpc("tools/list", emptyMap<String, Any?>())
        val arr = result.asObj()?.get("tools").asArr() ?: emptyList()
        return arr.mapNotNull { item ->
            val o = item.asObj() ?: return@mapNotNull null
            val name = o["name"].asText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            McpTool(name = name, description = o["description"].asText() ?: "", inputSchema = o["inputSchema"].asObj() ?: emptyMap())
        }
    }

    suspend fun callTool(name: String, arguments: Map<String, Any?>): McpToolResult {
        val result = rpc("tools/call", mapOf("name" to name, "arguments" to arguments))
        val o = result.asObj()
        val isError = o?.get("isError").asBool() ?: false
        val texts = o?.get("content").asArr()?.mapNotNull { item ->
            val io = item.asObj() ?: return@mapNotNull null
            io["text"].asText()
        }?.filter { it.isNotBlank() } ?: emptyList()
        val text = texts.joinToString("\n").ifBlank {
            if (isError) "工具返回错误（无文本内容）" else "（工具未返回文本内容）"
        }
        return McpToolResult(text, isError)
    }

    private fun headers(): Map<String, String> = buildMap {
        put("Accept", "application/json, text/event-stream")
        put("MCP-Protocol-Version", protocolVersion)
        sessionId?.takeIf { it.isNotBlank() }?.let { put("Mcp-Session-Id", it) }
        if (cfg.token.isNotBlank()) put("Authorization", "Bearer ${cfg.token}")
    }

    private suspend fun notify(method: String) {
        val payload = Json.stringify(mapOf("jsonrpc" to "2.0", "method" to method))
        transport.post(cfg.url, headers(), payload)
    }

    private suspend fun rpc(method: String, params: Any?): Any? {
        val id = nextId++
        val payload = Json.stringify(
            buildMap<String, Any?> {
                put("jsonrpc", "2.0")
                put("id", id)
                put("method", method)
                if (params != null) put("params", params)
            },
        )
        val res = try {
            transport.post(cfg.url, headers(), payload)
        } catch (e: Exception) {
            throw McpException("请求失败：${e.message ?: e.javaClass.simpleName}")
        }
        res.headers["mcp-session-id"]?.takeIf { it.isNotBlank() }?.let { sessionId = it }
        if (res.code !in 200..299) throw McpException("HTTP ${res.code}：${res.body.take(200)}")
        val message = pickResponse(res.body, id) ?: throw McpException("服务器没有返回 JSON-RPC 结果")
        val err = message["error"].asObj()
        if (err != null) {
            val msg = err["message"].asText() ?: "MCP 错误 ${err["code"].asInt() ?: 0}"
            throw McpException(msg)
        }
        return message["result"]
    }

    /** 兼容三种响应体：application/json、SSE（data: 行）、空体。 */
    private fun pickResponse(body: String, id: Int): Map<String, Any?>? {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return null
        val candidates = ArrayList<Map<String, Any?>>()
        if (trimmed.startsWith("{")) {
            Json.parseObject(trimmed)?.let { candidates += it }
        } else {
            val buf = StringBuilder()
            fun flush() {
                if (buf.isNotEmpty()) {
                    Json.parseObject(buf.toString())?.let { candidates += it }
                    buf.setLength(0)
                }
            }
            trimmed.lineSequence().forEach { line ->
                val t = line.trim()
                when {
                    t.startsWith("data:") -> buf.append(t.removePrefix("data:").trim())
                    t.isEmpty() || t.startsWith("event:") || t.startsWith("id:") || t.startsWith(":") -> flush()
                    else -> Unit
                }
            }
            flush()
        }
        return candidates.firstOrNull { it["id"].asInt() == id }
            ?: candidates.firstOrNull { it.containsKey("result") || it.containsKey("error") }
    }
}
