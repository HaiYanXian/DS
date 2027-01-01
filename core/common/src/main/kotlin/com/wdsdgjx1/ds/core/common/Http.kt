package com.wdsdgjx1.ds.core.common

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** 一次 HTTP POST 的结果；headers 的键已统一小写。 */
data class HttpResult(val code: Int, val headers: Map<String, String>, val body: String)

/** 传输层抽象：默认走 HttpURLConnection，单测可用假实现。 */
interface HttpTransport {
    suspend fun post(url: String, headers: Map<String, String>, body: String): HttpResult
}

/** 基于 HttpURLConnection 的实现（不引入 okhttp / ktor 等额外依赖）。 */
class UrlConnectionTransport(
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 60_000,
) : HttpTransport {
    override suspend fun post(url: String, headers: Map<String, String>, body: String): HttpResult =
        withContext(Dispatchers.IO) {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = connectTimeoutMs
                conn.readTimeout = readTimeoutMs
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                val hs = HashMap<String, String>()
                (conn.headerFields ?: emptyMap()).forEach { (k, v) ->
                    if (k != null && v != null) hs[k.lowercase()] = v.joinToString(",")
                }
                HttpResult(code, hs, text)
            } finally {
                conn.disconnect()
            }
        }
}

/**
 * 简单 GET 文本请求（翻译 / 字典等公开接口用）；非常用网络异常直接往外抛，
 * 由调用方决定兑底与提示文案。
 */
suspend fun httpGetText(
    url: String,
    headers: Map<String, String> = emptyMap(),
    connectTimeoutMs: Int = 10_000,
    readTimeoutMs: Int = 20_000,
): HttpResult = withContext(Dispatchers.IO) {
    val conn = URL(url).openConnection() as HttpURLConnection
    try {
        conn.requestMethod = "GET"
        conn.connectTimeout = connectTimeoutMs
        conn.readTimeout = readTimeoutMs
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) DS-Toolbox")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        val hs = HashMap<String, String>()
        (conn.headerFields ?: emptyMap()).forEach { (k, v) ->
            if (k != null && v != null) hs[k.lowercase()] = v.joinToString(",")
        }
        HttpResult(code, hs, text)
    } finally {
        conn.disconnect()
    }
}
