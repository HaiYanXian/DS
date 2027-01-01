package com.wdsdgjx1.ds.feature.tools

import com.wdsdgjx1.ds.core.common.HttpResult
import com.wdsdgjx1.ds.core.common.Json
import com.wdsdgjx1.ds.core.common.asArr
import com.wdsdgjx1.ds.core.common.asObj
import com.wdsdgjx1.ds.core.common.asText
import com.wdsdgjx1.ds.core.common.httpGetText
import java.net.URLEncoder

/** 一种可选语言。 */
data class TranslateLang(val code: String, val label: String)

data class TranslateResult(val text: String, val detected: String, val provider: String)

/** 翻译失败（所有在线源都不可用且离线也没有命中）。 */
class TranslateFailure(message: String) : Exception(message)

/**
 * 翻译：依次尝试 ① 内置常用短语（离线） → ② Google 公开端点 → ③ MyMemory。
 * 两处在线接口都是公开的非官方端点，无 SLA；失败时把每个源的原因一起告诉用户。
 * `fetcher` 可注入，便于 JVM 单测。
 */
object TranslateApi {

    val languages: List<TranslateLang> = listOf(
        TranslateLang("auto", "自动检测"),
        TranslateLang("zh-CN", "中文"),
        TranslateLang("en", "英文"),
        TranslateLang("ja", "日文"),
        TranslateLang("ko", "韩文"),
        TranslateLang("fr", "法文"),
        TranslateLang("de", "德文"),
        TranslateLang("es", "西班牙文"),
        TranslateLang("ru", "俄文"),
    )

    fun label(code: String): String = languages.firstOrNull { it.code == code }?.label ?: code

    suspend fun translate(
        text: String,
        from: String,
        to: String,
        fetcher: suspend (String) -> HttpResult = { httpGetText(it) },
    ): TranslateResult {
        val q = text.trim()
        if (q.isEmpty()) throw TranslateFailure("先输入要翻译的内容")
        val guessed = detect(q)
        if (from != "auto" && from == to) return TranslateResult(q, from, "无需翻译")
        if (from == "auto" && guessed == to) return TranslateResult(q, guessed, "无需翻译（已是目标语言）")

        OfflineTexts.lookupPhrase(q, to)?.let { return TranslateResult(it, guessed, "内置短语（离线）") }

        val errors = ArrayList<String>()
        runCatching {
            val url = "https://clients5.google.com/translate_a/t?client=dict-chrome-ex" +
                "&sl=$from&tl=$to&q=${enc(q)}"
            val res = fetcher(url)
            if (res.code !in 200..299) throw IllegalStateException("HTTP ${res.code}")
            val parsed = parseGoogle(res.body) ?: throw IllegalStateException("返回内容无法解析")
            return TranslateResult(parsed.first, parsed.second.ifBlank { detect(q) }, "Google 公开端点")
        }.onFailure { errors += "Google：${it.message ?: it.javaClass.simpleName}" }

        runCatching {
            val src = if (from == "auto") detect(q) else from
            val pair = "$src|$to"
            val url = "https://api.mymemory.translated.net/get?q=${enc(q)}&langpair=${enc(pair)}"
            val res = fetcher(url)
            if (res.code !in 200..299) throw IllegalStateException("HTTP ${res.code}")
            val t = Json.parseObject(res.body)?.get("responseData").asObj()?.get("translatedText").asText()
            if (t.isNullOrBlank()) throw IllegalStateException("返回内容无法解析")
            if (t.contains("MYMEMORY WARNING")) throw IllegalStateException("免费额度已用完")
            return TranslateResult(t, src, "MyMemory")
        }.onFailure { errors += "MyMemory：${it.message ?: it.javaClass.simpleName}" }

        throw TranslateFailure("在线翻译不可用（${errors.joinToString("；")}）；离线短语表也没收录这句话")
    }

    /** 解析 Google 端点：通常是 `[["译文","en"]]`，也兼容 `["译文","en"]` 与多句返回。 */
    fun parseGoogle(body: String): Pair<String, String>? {
        val arr = runCatching { Json.parse(body).asArr() }.getOrNull() ?: return null
        if (arr.isEmpty()) return null
        if (arr[0] is String) {
            val text = arr[0].asText().orEmpty()
            if (text.isEmpty()) return null
            return unescape(text) to (arr.getOrNull(1).asText() ?: "")
        }
        val sb = StringBuilder()
        var detected = ""
        for (item in arr) {
            val pair = item.asArr() ?: continue
            pair.firstOrNull()?.asText()?.let { sb.append(it) }
            if (detected.isEmpty()) detected = pair.getOrNull(1).asText() ?: ""
        }
        if (sb.isEmpty()) return null
        return unescape(sb.toString()) to detected
    }

    /** 简易语种推测：CJK 汉字 → zh-CN，假名 → ja，韩文字母 → ko，否则 en。只用于拼 langpair。 */
    fun detect(text: String): String = when {
        text.any { it in '\u3040'..'\u30FF' } -> "ja"
        text.any { it in '\uAC00'..'\uD7AF' } -> "ko"
        text.any { it in '\u4E00'..'\u9FFF' } -> "zh-CN"
        else -> "en"
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun unescape(s: String): String = s
        .replace("&#39;", "'")
        .replace("&quot;", "\"")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
}
