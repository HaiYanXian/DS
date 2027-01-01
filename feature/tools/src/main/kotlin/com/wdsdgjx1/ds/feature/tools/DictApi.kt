package com.wdsdgjx1.ds.feature.tools

import com.wdsdgjx1.ds.core.common.HttpResult
import com.wdsdgjx1.ds.core.common.Json
import com.wdsdgjx1.ds.core.common.asArr
import com.wdsdgjx1.ds.core.common.asObj
import com.wdsdgjx1.ds.core.common.asText
import com.wdsdgjx1.ds.core.common.httpGetText
import java.net.URLEncoder
import java.util.Locale

/** 一条词典结果。 */
data class DictEntry(
    val word: String,
    val phonetic: String = "",
    val explains: List<String> = emptyList(),
    val examples: List<String> = emptyList(),
    val source: String = "",
)

/**
 * 字典查询：先查内置常用词表（离线），再补上两个公开接口：
 * ① 有道 `suggest`（英汉简释，一次多条）② Free Dictionary API（英英释义、音标、例句，仅英文单词）。
 * 接口都是公开端点、无 SLA；哪一个失败就跳过并在结果的 source 里看得出来。
 */
object DictApi {

    suspend fun lookup(
        query: String,
        fetcher: suspend (String) -> HttpResult = { httpGetText(it) },
    ): List<DictEntry> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val out = ArrayList<DictEntry>()

        OfflineTexts.lookupWord(q)?.let { explains ->
            out += DictEntry(word = q.lowercase(Locale.US), explains = explains, source = "内置常用词")
        }

        runCatching {
            val res = fetcher("https://dict.youdao.com/suggest?num=5&doctype=json&q=${enc(q)}")
            if (res.code in 200..299) out += parseYoudao(res.body)
        }

        if (q.all { it.isLetter() || it == '-' || it == '\'' || it == ' ' }) {
            runCatching {
                val res = fetcher("https://api.dictionaryapi.dev/api/v2/entries/en/${enc(q)}")
                if (res.code in 200..299) out += parseFreeDictionary(res.body).take(2)
            }
        }
        return out
    }

    /** 有道 suggest 返回：data.entries[{entry, explain}]。 */
    fun parseYoudao(body: String): List<DictEntry> {
        val root = Json.parseObject(body) ?: return emptyList()
        val entries = root["data"].asObj()?.get("entries").asArr() ?: return emptyList()
        return entries.mapNotNull { item ->
            val o = item.asObj() ?: return@mapNotNull null
            val word = o["entry"].asText()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val explain = o["explain"].asText()?.trim().orEmpty()
            if (explain.isEmpty()) return@mapNotNull null
            DictEntry(word = word, explains = listOf(explain), source = "有道词典")
        }
    }

    /** Free Dictionary API 返回：数组，元素含 word/phonetic/phonetics/meanings[].definitions[]。 */
    fun parseFreeDictionary(body: String): List<DictEntry> {
        val arr = runCatching { Json.parse(body).asArr() }.getOrNull() ?: return emptyList()
        return arr.mapNotNull { item ->
            val o = item.asObj() ?: return@mapNotNull null
            val word = o["word"].asText() ?: return@mapNotNull null
            val phonetic = o["phonetic"].asText()?.takeIf { it.isNotBlank() }
                ?: o["phonetics"].asArr()?.mapNotNull { it.asObj()?.get("text").asText() }
                    ?.firstOrNull { it.isNotBlank() }.orEmpty()
            val explains = ArrayList<String>()
            val examples = ArrayList<String>()
            o["meanings"].asArr()?.forEach { m ->
                val mo = m.asObj() ?: return@forEach
                val pos = mo["partOfSpeech"].asText().orEmpty()
                mo["definitions"].asArr()?.take(3)?.forEach { d ->
                    val dobj = d.asObj() ?: return@forEach
                    dobj["definition"].asText()?.takeIf { it.isNotBlank() }?.let { def ->
                        explains += if (pos.isBlank()) def else "$pos. $def"
                    }
                    dobj["example"].asText()?.takeIf { it.isNotBlank() }?.let { ex ->
                        if (examples.size < 3) examples += ex
                    }
                }
            }
            if (explains.isEmpty()) return@mapNotNull null
            DictEntry(word = word, phonetic = phonetic, explains = explains.take(6), examples = examples, source = "Free Dictionary API")
        }
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
}
