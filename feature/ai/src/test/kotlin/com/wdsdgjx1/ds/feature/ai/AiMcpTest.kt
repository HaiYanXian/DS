package com.wdsdgjx1.ds.feature.ai

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.wdsdgjx1.ds.core.common.Json
import com.wdsdgjx1.ds.core.common.asArr
import com.wdsdgjx1.ds.core.common.asBool
import com.wdsdgjx1.ds.core.common.asInt
import com.wdsdgjx1.ds.core.common.asObj
import com.wdsdgjx1.ds.core.common.asText
import com.wdsdgjx1.ds.core.common.HttpTransport
import com.wdsdgjx1.ds.core.common.HttpResult

class AiMcpTest {

    private class FakeTransport(private val handler: (String, Map<String, String>, String) -> HttpResult) : HttpTransport {
        val requests = ArrayList<Triple<String, Map<String, String>, String>>()
        override suspend fun post(url: String, headers: Map<String, String>, body: String): HttpResult {
            requests += Triple(url, headers, body)
            return handler(url, headers, body)
        }
    }

    // ---------- JSON ----------

    @Test
    fun json_roundTrips_objects_arrays_and_escapes() {
        val text = """{"a":1,"b":[true,null,-2.5,"x\n\"y\""],"c":{"d":"中文"},"e":12345678901}"""
        val v = Json.parseObject(text)!!
        assertEquals(1L, v["a"])
        assertEquals(listOf(true, null, -2.5, "x\n\"y\""), v["b"].asArr())
        assertEquals("中文", v["c"].asObj()!!["d"])
        assertEquals(12345678901L, v["e"])
        assertEquals(v, Json.parseObject(Json.stringify(v)))
        assertEquals("中", Json.parse("\"\\u4e2d\""))
        assertEquals("null", Json.stringify(null))
        assertNull(Json.parseObject("{不是 JSON"))
    }

    // ---------- MCP 配置编解码 ----------

    @Test
    fun mcpConfigCodec_roundTrips_andDropsInvalid() {
        val list = listOf(
            McpServerConfig("a1", "DeepWiki", "https://mcp.deepwiki.com/mcp"),
            McpServerConfig("b2", "内部", "http://10.0.0.5:3001/mcp", token = "tok", enabled = false),
        )
        assertEquals(list, McpConfigCodec.decode(McpConfigCodec.encode(list)))
        assertTrue(McpConfigCodec.decode("").isEmpty())
        assertTrue(McpConfigCodec.decode("not-json").isEmpty())
        // 缺 url 的记录被丢弃，缺 name 时用 url 代替
        val decoded = McpConfigCodec.decode("[{\"id\":\"x\"},{\"id\":\"y\",\"url\":\"https://h/mcp\"}]")
        assertEquals(listOf(McpServerConfig("y", "https://h/mcp", "https://h/mcp")), decoded)
    }

    @Test
    fun mcpToolNaming_sanitizesIllegalCharacters() {
        assertEquals("m0_read_wiki-structure", McpToolNaming.functionName(0, "read_wiki-structure"))
        assertEquals("m2_a_b_c", McpToolNaming.functionName(2, "a.b/c"))
    }

    // ---------- MCP 客户端 ----------

    @Test
    fun mcpClient_initializes_listsTools_andCallsOne() = runBlocking {
        val transport = FakeTransport { _, _, body ->
            val req = Json.parseObject(body)!!
            val id = req["id"].asInt() ?: 0
            when (req["method"].asText()) {
                "initialize" -> HttpResult(
                    200,
                    mapOf("mcp-session-id" to "sess-1"),
                    "event: message\ndata: {\"jsonrpc\":\"2.0\",\"id\":$id,\"result\":{\"serverInfo\":{\"name\":\"FakeMCP\"},\"capabilities\":{}}}\n\n",
                )
                "notifications/initialized" -> HttpResult(202, emptyMap(), "")
                "tools/list" -> HttpResult(
                    200,
                    emptyMap(),
                    "{\"jsonrpc\":\"2.0\",\"id\":$id,\"result\":{\"tools\":[{\"name\":\"echo\",\"description\":\"回声\",\"inputSchema\":{\"type\":\"object\"}}]}}",
                )
                "tools/call" -> HttpResult(
                    200,
                    emptyMap(),
                    "event: message\ndata: {\"jsonrpc\":\"2.0\",\"id\":$id,\"result\":{\"content\":[{\"type\":\"text\",\"text\":\"hello world\"}],\"isError\":false}}\n\n",
                )
                else -> HttpResult(404, emptyMap(), "")
            }
        }
        val client = McpClient(transport, McpServerConfig("s1", "Fake", "https://fake/mcp", token = "t0k"))
        assertEquals("FakeMCP", client.initialize())
        assertEquals("sess-1", client.sessionId)
        assertEquals(listOf("echo"), client.listTools().map { it.name })
        val result = client.callTool("echo", mapOf("q" to "hi"))
        assertEquals("hello world", result.text)
        assertFalse(result.isError)
        assertEquals(4, transport.requests.size)
        // 通知后的请求都带上会话 id 与 Bearer 令牌
        val last = transport.requests.last()
        assertEquals("sess-1", last.second["Mcp-Session-Id"])
        assertEquals("Bearer t0k", last.second["Authorization"])
        assertTrue(last.second["Accept"]!!.contains("text/event-stream"))
        assertTrue(transport.requests.any { it.third.contains("\"method\":\"tools/list\"") })
    }

    @Test
    fun mcpClient_surfacesJsonRpcErrorAndHttpError() = runBlocking {
        val errorBody = "{\"jsonrpc\":\"2.0\",\"id\":1,\"error\":{\"code\":-32601,\"message\":\"Method not found\"}}"
        val client = McpClient(FakeTransport { _, _, _ -> HttpResult(200, emptyMap(), errorBody) }, McpServerConfig("s1", "F", "https://f/mcp"))
        val e = runCatching { client.initialize() }.exceptionOrNull()
        assertTrue(e is McpException)
        assertTrue(e!!.message!!.contains("Method not found"))

        val httpClient = McpClient(FakeTransport { _, _, _ -> HttpResult(401, emptyMap(), "unauthorized") }, McpServerConfig("s1", "F", "https://f/mcp"))
        val e2 = runCatching { httpClient.listTools() }.exceptionOrNull()
        assertTrue(e2 is McpException)
        assertTrue(e2!!.message!!.contains("HTTP 401"))
    }

    // ---------- AI 接口 ----------

    @Test
    fun aiConfig_buildsEndpointAndValidity() {
        assertEquals("https://api.x/v1/chat/completions", AiConfig("https://api.x/v1/", "k", "m").endpoint)
        assertEquals("https://api.x/v1/chat/completions", AiConfig("https://api.x/v1/chat/completions", "k", "m").endpoint)
        assertTrue(AiConfig("https://api.x/v1", "k", "m").configured)
        assertFalse(AiConfig("https://api.x/v1", "", "m").configured)
    }

    @Test
    fun aiApi_surfacesServerErrorMessage() = runBlocking {
        val t = FakeTransport { _, _, _ -> HttpResult(401, emptyMap(), "{\"error\":{\"message\":\"无效的 API Key\"}}") }
        val err = runCatching {
            AiApi(t).complete(AiConfig("https://api.x/v1", "k", "m"), listOf(AiMessage("user", "hi")), emptyList())
        }.exceptionOrNull()
        assertTrue(err is AiException)
        assertTrue(err!!.message!!.contains("401"))
        assertTrue(err.message!!.contains("无效的 API Key"))
    }

    // ---------- 对话循环 ----------

    private val toolCallBody =
        "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":null,\"tool_calls\":[{\"id\":\"call_1\",\"type\":\"function\",\"function\":{\"name\":\"m0_echo\",\"arguments\":\"{\\\"q\\\":\\\"hi\\\"}\"}}]}}],\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":5}}"

    private val finalAnswerBody =
        "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"答案是 hello\"}}],\"usage\":{\"prompt_tokens\":20,\"completion_tokens\":7,\"prompt_tokens_details\":{\"cached_tokens\":3}}}"

    private fun boundEcho(mcpTransport: HttpTransport): BoundTool {
        val client = McpClient(mcpTransport, McpServerConfig("s1", "Fake", "https://fake/mcp"))
        return BoundTool(
            functionName = McpToolNaming.functionName(0, "echo"),
            serverName = "Fake",
            client = client,
            tool = McpTool("echo", "回声", mapOf("type" to "object")),
        )
    }

    @Test
    fun engine_callsMcpTool_thenAnswers_andReportsUsage() = runBlocking {
        val apiBodies = ArrayDeque(listOf(toolCallBody, finalAnswerBody))
        val apiTransport = FakeTransport { _, _, _ -> HttpResult(200, emptyMap(), apiBodies.removeFirst()) }
        val mcpTransport = FakeTransport { _, _, body ->
            val id = Json.parseObject(body)!!["id"].asInt() ?: 0
            HttpResult(
                200,
                emptyMap(),
                "{\"jsonrpc\":\"2.0\",\"id\":$id,\"result\":{\"content\":[{\"type\":\"text\",\"text\":\"hello\"}],\"isError\":false}}",
            )
        }
        val usages = ArrayList<AiUsage>()
        val steps = ArrayList<String>()
        val engine = AiChatEngine(AiApi(apiTransport), AiConfig("https://api.x/v1", "k", "m"))
        val result = engine.run(
            history = listOf(AiMessage("user", "问题")),
            tools = listOf(boundEcho(mcpTransport)),
            onStep = { steps += it },
            onUsage = { usages += it },
        )
        assertEquals("答案是 hello", result.text)
        assertEquals(1, result.toolCalls)
        assertEquals(listOf("调用工具 Fake · echo"), steps)
        assertEquals(2, usages.size)
        assertEquals(10, usages[0].input)
        assertEquals(3, usages[1].cached)
        assertTrue(result.messages.any { it.role == "tool" && it.content == "hello" && it.toolCallId == "call_1" })
        // 第一次请求带上了工具定义，第二次带上了 tool 结果
        assertTrue(apiTransport.requests.first().third.contains("\"name\":\"m0_echo\""))
        assertTrue(apiTransport.requests[1].third.contains("\"tool_call_id\":\"call_1\""))
    }

    @Test
    fun engine_stopsAtRoundLimit_andReportsMissingTool() = runBlocking {
        val apiTransport = FakeTransport { _, _, _ -> HttpResult(200, emptyMap(), toolCallBody) }
        val mcpTransport = FakeTransport { _, _, _ -> HttpResult(200, emptyMap(), "{}") }
        val engine = AiChatEngine(
            AiApi(apiTransport),
            AiConfig("https://api.x/v1", "k", "m"),
            maxRounds = 1,
        )
        // 工具列表为空：模型要调的 m0_echo 找不到，结果里会告诉模型
        val result = engine.run(listOf(AiMessage("user", "x")), emptyList())
        assertTrue(result.text.contains("轮次上限"))
        assertEquals(1, result.rounds)
        assertEquals(1, result.toolCalls)
        assertTrue(result.messages.any { it.role == "tool" && it.content.contains("没有找到名为 m0_echo 的工具") })
        assertTrue(mcpTransport.requests.isEmpty())
    }

    // ---------- 对话记录 ----------

    @Test
    fun chatHistoryCodec_roundTrips_andDropsInfoLines() {
        val lines = listOf(ChatLine("user", "你好"), ChatLine("assistant", "在"))
        assertEquals(lines, ChatHistoryCodec.decode(ChatHistoryCodec.encode(lines)))
        assertTrue(ChatHistoryCodec.decode("").isEmpty())
        // info（错误提示）不进记录，避免重开后把报错当上下文
        assertEquals(
            listOf(ChatLine("user", "a")),
            ChatHistoryCodec.decode("[{\"role\":\"user\",\"text\":\"a\"},{\"role\":\"info\",\"text\":\"失败\"}]")
        )
        // 超过上限时保留最近的
        val many = (1..60).map { ChatLine("user", "m$it") }
        assertEquals(40, ChatHistoryCodec.decode(ChatHistoryCodec.encode(many)).size)
        assertEquals("m60", ChatHistoryCodec.decode(ChatHistoryCodec.encode(many)).last().text)
    }
}
