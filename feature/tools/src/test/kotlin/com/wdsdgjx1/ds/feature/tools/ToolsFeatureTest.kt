package com.wdsdgjx1.ds.feature.tools

import com.wdsdgjx1.ds.core.common.HttpResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolsFeatureTest {

    // ---------------- 计算器 ----------------

    private fun calc(expr: String, degrees: Boolean = false) = CalcEngine.evaluateToText(expr, degrees)

    @Test
    fun calc_basicArithmeticAndPrecedence() {
        assertEquals("7", calc("1+2*3"))
        assertEquals("98", calc("2*(3+4)^2"))
        assertEquals("1", calc("7-2*3"))
        assertEquals("0.3", calc("0.1+0.2"))
        assertEquals("0.333333333333", calc("1/3"))
        assertEquals("512", calc("2^3^2"))
        assertEquals("120", calc("5!"))
        assertEquals("0.5", calc("50%"))
        assertEquals("9", calc("3(1+2)"))
        assertEquals("3", calc("√9"))
        assertEquals("6.28318530718", calc("2pi"))
    }

    @Test
    fun calc_functionsAndAngleModes() {
        assertEquals("0.5", calc("sin(30)", degrees = true))
        assertEquals("0.479425538604", calc("sin(0.5)"))
        assertEquals("90", calc("asin(1)", degrees = true))
        assertEquals("3", calc("log(1000)"))
        assertEquals("0", calc("ln(1)"))
        assertEquals("1.41421356237", calc("sqrt(2)"))
        assertEquals("1", calc("mod(7,3)"))
        assertEquals("6", calc("gcd(12,18)"))
        assertEquals("10", calc("ncr(5,2)"))
        assertEquals("20", calc("npr(5,2)"))
        assertEquals("5", calc("max(5,2)"))
        assertEquals("1", calc("abs(-1)"))
    }

    @Test
    fun calc_reportsUserFacingErrors() {
        assertTrue(errorOf("1/0").contains("除数不能为 0"))
        assertTrue(errorOf("(1+2").contains("括号"))
        assertTrue(errorOf("foo(1)").contains("未知符号"))
        assertTrue(errorOf("sin 30").contains("需要括号"))
        assertTrue(errorOf("2+").contains("表达式不完整"))
        assertTrue(errorOf("").contains("表达式为空"))
        assertTrue(errorOf("(-1)!").contains("阶乘"))
        assertTrue(errorOf("sqrt(-4)").contains("负数"))
    }

    private fun errorOf(expr: String): String =
        runCatching { CalcEngine.evaluate(expr) }.exceptionOrNull()?.message ?: ""

    @Test
    fun calc_formatHandlesExtremes() {
        assertEquals("0", CalcEngine.format(-0.0))
        assertEquals("7", CalcEngine.format(7.0))
        assertEquals("∞", CalcEngine.format(Double.POSITIVE_INFINITY))
        assertTrue(CalcEngine.format(1e20).startsWith("1"))
        assertEquals("0.000000001", CalcEngine.format(1e-9))
    }

    // ---------------- 离线库 ----------------

    @Test
    fun offlineTexts_wordAndPhraseLookup() {
        assertTrue(OfflineTexts.wordCount > 100)
        assertTrue(OfflineTexts.phraseCount > 30)
        assertNotNull(OfflineTexts.lookupWord("Hello"))
        assertNotNull(OfflineTexts.lookupWord("apple"))
        assertNull(OfflineTexts.lookupWord("zzzzz"))
        assertEquals("你好", OfflineTexts.lookupPhrase("hello", "zh-CN"))
        assertEquals("你好", OfflineTexts.lookupPhrase("Hello!", "zh-CN"))
        assertEquals("hello", OfflineTexts.lookupPhrase("你好。", "en"))
        assertNull(OfflineTexts.lookupPhrase("hello", "ja"))
        assertNull(OfflineTexts.lookupPhrase("一句没收录的话", "en"))
    }

    // ---------------- 翻译 ----------------

    @Test
    fun translate_parsesGoogleShapes() {
        assertEquals("你好世界" to "en", TranslateApi.parseGoogle("""[["\u4f60\u597d\u4e16\u754c","en"]]"""))
        assertEquals("你好。你好吗？" to "en", TranslateApi.parseGoogle("""[["你好。","en"],["你好吗？","en"]]"""))
        assertEquals("译文" to "en", TranslateApi.parseGoogle("""["译文","en"]"""))
        assertEquals("it's" to "en", TranslateApi.parseGoogle("""[["it&#39;s","en"]]"""))
        assertNull(TranslateApi.parseGoogle("not json"))
        assertEquals("zh-CN", TranslateApi.detect("你好"))
        assertEquals("ja", TranslateApi.detect("こんにちは"))
        assertEquals("en", TranslateApi.detect("hello"))
    }

    @Test
    fun translate_prefersOfflinePhrase_thenOnline_thenReportsFailure() = runBlocking {
        // 离线短语命中时不应发任何请求
        var called = 0
        val offline = TranslateApi.translate("你好", "auto", "en") {
            called++
            HttpResult(200, emptyMap(), "")
        }
        assertEquals("hello", offline.text)
        assertEquals(0, called)
        assertTrue(offline.provider.contains("离线"))

        // Google 端点成功（这句不在离线短语表里）
        val online = TranslateApi.translate("i like apples", "auto", "zh-CN") {
            HttpResult(200, emptyMap(), """[["我喜欢苹果","en"]]""")
        }
        assertEquals("我喜欢苹果", online.text)
        assertTrue(online.provider.contains("Google"))

        // 目标语言与自动检测一致时直接返回，不请求在线接口
        val same = TranslateApi.translate("good night", "auto", "en") { HttpResult(500, emptyMap(), "") }
        assertTrue(same.provider.contains("无需翻译"))

        // 两个在线源都失败 → TranslateFailure 里列出原因
        val fail = runCatching {
            TranslateApi.translate("一句没收录的话", "auto", "en") { HttpResult(503, emptyMap(), "busy") }
        }.exceptionOrNull()
        assertTrue(fail is TranslateFailure)
        assertTrue(fail!!.message!!.contains("Google"))
        assertTrue(fail.message!!.contains("MyMemory"))
    }

    // ---------------- 字典 ----------------

    @Test
    fun dictionary_parsesYoudaoAndFreeDictionary() {
        val youdao = "{\"result\":{\"msg\":\"success\",\"code\":200},\"data\":{\"entries\":[" +
            "{\"explain\":\"n. 苹果；苹果树\",\"entry\":\"apple\"}," +
            "{\"explain\":\"n. 小应用程序\",\"entry\":\"applet\"}],\"query\":\"apple\"}}"
        val list = DictApi.parseYoudao(youdao)
        assertEquals(2, list.size)
        assertEquals("apple", list[0].word)
        assertEquals(listOf("n. 苹果；苹果树"), list[0].explains)
        assertEquals("有道词典", list[0].source)

        val free = """[{"word":"hello","phonetic":"/həˈləʊ/","meanings":[{"partOfSpeech":"noun","definitions":[{"definition":"A greeting","example":"hello there"}]}]}]"""
        val en = DictApi.parseFreeDictionary(free)
        assertEquals(1, en.size)
        assertEquals("/həˈləʊ/", en[0].phonetic)
        assertEquals(listOf("noun. A greeting"), en[0].explains)
        assertEquals(listOf("hello there"), en[0].examples)
        assertTrue(DictApi.parseFreeDictionary("not json").isEmpty())
    }

    @Test
    fun dictionary_lookup_mergesOfflineAndOnline() = runBlocking {
        val youdaoBody = "{\"data\":{\"entries\":[{\"explain\":\"n. 苹果\",\"entry\":\"apple\"}]}}"
        val entries = DictApi.lookup("apple") { url ->
            when {
                url.contains("youdao") -> HttpResult(200, emptyMap(), youdaoBody)
                else -> HttpResult(404, emptyMap(), "")
            }
        }
        assertTrue(entries.any { it.source == "内置常用词" })
        assertTrue(entries.any { it.source == "有道词典" })

        // 接口全部失败时仍能拿到离线结果
        val offlineOnly = DictApi.lookup("book") { HttpResult(500, emptyMap(), "") }
        assertEquals(1, offlineOnly.size)
        assertEquals("内置常用词", offlineOnly[0].source)

        // 完全查不到则返回空表（界面会提示未找到）
        assertTrue(DictApi.lookup("zzzzz") { HttpResult(404, emptyMap(), "") }.isEmpty())
    }
}
