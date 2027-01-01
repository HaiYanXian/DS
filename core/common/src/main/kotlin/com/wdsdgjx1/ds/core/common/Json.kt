package com.wdsdgjx1.ds.core.common

/**
 * 极简 JSON 解析/生成（纯 Kotlin，不引入第三方依赖，便于 JVM 单测）。
 * 解析结果类型：Map<String, Any?> / List<Any?> / String / Long / Double / Boolean / null。
 */
object Json {

    fun parse(text: String): Any? {
        val p = Parser(text)
        p.skipWs()
        val v = p.readValue()
        p.skipWs()
        if (!p.eof()) throw IllegalArgumentException("JSON 末尾有多余内容")
        return v
    }

    fun parseObject(text: String): Map<String, Any?>? = runCatching { parse(text) }.getOrNull().asObj()

    fun stringify(value: Any?): String = StringBuilder().also { write(it, value) }.toString()

    private fun write(sb: StringBuilder, v: Any?) {
        when (v) {
            null -> sb.append("null")
            is String -> writeString(sb, v)
            is Boolean -> sb.append(if (v) "true" else "false")
            is Int, is Long -> sb.append(v.toString())
            is Float, is Double -> {
                val d = (v as Number).toDouble()
                if (d.isNaN() || d.isInfinite()) sb.append("null")
                else if (d == d.toLong().toDouble()) sb.append(d.toLong().toString())
                else sb.append(d.toString())
            }
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                v.forEach { (k, value) ->
                    if (!first) sb.append(',')
                    first = false
                    writeString(sb, k.toString())
                    sb.append(':')
                    write(sb, value)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                v.forEach { item ->
                    if (!first) sb.append(',')
                    first = false
                    write(sb, item)
                }
                sb.append(']')
            }
            is Array<*> -> write(sb, v.toList())
            else -> writeString(sb, v.toString())
        }
    }

    private fun writeString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (c in s) {
            when {
                c == '"' -> sb.append("\\\"")
                c == '\\' -> sb.append("\\\\")
                c == '\n' -> sb.append("\\n")
                c == '\r' -> sb.append("\\r")
                c == '\t' -> sb.append("\\t")
                c == '\b' -> sb.append("\\b")
                c.code < 0x20 -> sb.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                else -> sb.append(c)
            }
        }
        sb.append('"')
    }

    private class Parser(private val s: String) {
        private var i = 0

        fun eof(): Boolean = i >= s.length

        fun skipWs() {
            while (i < s.length && (s[i] == ' ' || s[i] == '\t' || s[i] == '\n' || s[i] == '\r')) i++
        }

        fun readValue(): Any? {
            skipWs()
            if (eof()) throw IllegalArgumentException("JSON 提前结束")
            val c = s[i]
            return when {
                c == '{' -> readObject()
                c == '[' -> readArray()
                c == '"' -> readString()
                c == 't' -> { expect("true"); true }
                c == 'f' -> { expect("false"); false }
                c == 'n' -> { expect("null"); null }
                c == '-' || c in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("非法字符 '$c'")
            }
        }

        private fun expect(lit: String) {
            if (!s.startsWith(lit, i)) throw IllegalArgumentException("期望 $lit")
            i += lit.length
        }

        private fun readObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            i++
            skipWs()
            if (!eof() && s[i] == '}') { i++; return map }
            while (true) {
                skipWs()
                if (eof() || s[i] != '"') throw IllegalArgumentException("对象的键必须是字符串")
                val key = readString()
                skipWs()
                if (eof() || s[i] != ':') throw IllegalArgumentException("缺少 ':'")
                i++
                map[key] = readValue()
                skipWs()
                if (eof()) throw IllegalArgumentException("对象未闭合")
                when (s[i]) {
                    ',' -> i++
                    '}' -> { i++; return map }
                    else -> throw IllegalArgumentException("对象中出现非法字符 '${s[i]}'")
                }
            }
        }

        private fun readArray(): List<Any?> {
            val list = ArrayList<Any?>()
            i++
            skipWs()
            if (!eof() && s[i] == ']') { i++; return list }
            while (true) {
                list += readValue()
                skipWs()
                if (eof()) throw IllegalArgumentException("数组未闭合")
                when (s[i]) {
                    ',' -> i++
                    ']' -> { i++; return list }
                    else -> throw IllegalArgumentException("数组中出现非法字符 '${s[i]}'")
                }
            }
        }

        private fun readString(): String {
            i++
            val sb = StringBuilder()
            while (true) {
                if (eof()) throw IllegalArgumentException("字符串未闭合")
                val c = s[i++]
                when {
                    c == '"' -> return sb.toString()
                    c == '\\' -> {
                        if (eof()) throw IllegalArgumentException("转义未结束")
                        val e = s[i++]
                        when (e) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (i + 4 > s.length) throw IllegalArgumentException("\\u 转义不完整")
                                val hex = s.substring(i, i + 4)
                                val code = hex.toIntOrNull(16) ?: throw IllegalArgumentException("非法 \\u 转义：$hex")
                                sb.append(code.toChar())
                                i += 4
                            }
                            else -> throw IllegalArgumentException("非法转义 \\$e")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun readNumber(): Any {
            val start = i
            if (s[i] == '-') i++
            while (i < s.length && s[i] in '0'..'9') i++
            var isFloat = false
            if (i < s.length && s[i] == '.') {
                isFloat = true
                i++
                while (i < s.length && s[i] in '0'..'9') i++
            }
            if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
                isFloat = true
                i++
                if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
                while (i < s.length && s[i] in '0'..'9') i++
            }
            val text = s.substring(start, i)
            return if (isFloat) text.toDouble() else (text.toLongOrNull() ?: text.toDouble())
        }
    }
}

@Suppress("UNCHECKED_CAST")
fun Any?.asObj(): Map<String, Any?>? = this as? Map<String, Any?>

fun Any?.asArr(): List<Any?>? = this as? List<Any?>

fun Any?.asText(): String? = when (this) {
    is String -> this
    is Number -> this.toString()
    is Boolean -> this.toString()
    else -> null
}

fun Any?.asInt(): Int? = when (this) {
    is Number -> this.toInt()
    is String -> this.trim().toIntOrNull()
    else -> null
}

fun Any?.asBool(): Boolean? = this as? Boolean
