package com.wdsdgjx1.ds.feature.ai

import com.wdsdgjx1.ds.core.common.Json
import com.wdsdgjx1.ds.core.common.asArr
import com.wdsdgjx1.ds.core.common.asObj
import com.wdsdgjx1.ds.core.common.asText

/** 对话展示行（只存 user / assistant 文本，不存工具中间消息，重新打开时可安全继续对话）。 */
data class ChatLine(val role: String, val text: String)

object ChatHistoryCodec {
    const val MAX_LINES = 40

    fun encode(lines: List<ChatLine>): String =
        Json.stringify(lines.takeLast(MAX_LINES).map { mapOf("role" to it.role, "text" to it.text) })

    fun decode(text: String): List<ChatLine> =
        runCatching { Json.parse(text).asArr() }.getOrNull()
            ?.mapNotNull { item ->
                val o = item.asObj() ?: return@mapNotNull null
                val role = o["role"].asText()?.takeIf { it == "user" || it == "assistant" } ?: return@mapNotNull null
                val body = o["text"].asText() ?: return@mapNotNull null
                ChatLine(role, body)
            }
            ?: emptyList()
}
