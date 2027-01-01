package com.wdsdgjx1.ds.feature.tools

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

/** 表达式求值失败，message 直接展示给用户。 */
class CalcException(message: String) : Exception(message)

/**
 * 纯 Kotlin 表达式计算引擎（不依赖 Symja 等 CAS 库）：
 * 支持 + - * / ^ ! %、括号、隐式乘法（2π、3(1+2)）、常用函数与常数，可选角度制。
 *
 * 语义说明：`%` 为后缀百分号（50% = 0.5），取模用 `mod(a,b)`；
 * `!` 为后缀阶乘（仅支持 0–170 的整数）；`^` 右结合（2^3^2 = 2^9）。
 */
object CalcEngine {

    private val CONSTANTS = mapOf(
        "pi" to Math.PI,
        "e" to Math.E,
        "tau" to 2 * Math.PI,
        "phi" to (1 + sqrt(5.0)) / 2,
    )

    private val FUNCTIONS = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh",
        "ln", "log", "log2", "sqrt", "cbrt", "abs", "exp",
        "floor", "ceil", "round", "sign",
        "pow", "mod", "gcd", "lcm", "max", "min", "ncr", "npr",
    )

    /** 界面上给用户看的函数提示（按按钮时用）。 */
    val HINTS = "函数：sin cos tan asin acos atan ln log log2 sqrt cbrt abs exp floor ceil round sign pow mod gcd lcm max min ncr npr；常数：pi e tau phi；% 为百分号，! 为阶乘，^ 为乘方"

    fun evaluate(expression: String, degrees: Boolean = false): Double {
        val tokens = tokenize(expression)
        if (tokens.isEmpty()) throw CalcException("表达式为空")
        val parser = Parser(tokens, degrees)
        val value = parser.parseExpr()
        if (parser.hasMore()) throw CalcException("表达式不完整或有多余内容")
        if (value.isNaN()) throw CalcException("结果不是有效数字")
        return value
    }

    fun evaluateToText(expression: String, degrees: Boolean = false): String = format(evaluate(expression, degrees))

    /** 结果文本：整数直接输出，小数保留 12 位有效数字并去掉尾零，极大极小用科学计数法。 */
    fun format(v: Double): String {
        if (v.isNaN()) return "NaN"
        if (v.isInfinite()) return if (v > 0) "∞" else "-∞"
        if (v == 0.0) return "0"
        val a = abs(v)
        if (a < 1e15 && v == floor(v)) return v.toLong().toString()
        val bd = BigDecimal(v).round(MathContext(12)).stripTrailingZeros()
        return if (a >= 1e15 || a < 1e-9) bd.toString() else bd.toPlainString()
    }

    // ---------------- 词法 ----------------

    private sealed interface Token {
        data class Num(val value: Double) : Token
        data class Ident(val name: String) : Token
        data class Op(val symbol: String) : Token
    }

    private fun tokenize(input: String): List<Token> {
        val s = input
            .replace('×', '*').replace('÷', '/').replace('−', '-').replace('—', '-')
            .replace('（', '(').replace('）', ')').replace('＋', '+').replace('－', '-')
            .replace('π', 'π')
        val out = ArrayList<Token>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || (c == '.' && i + 1 < s.length && s[i + 1].isDigit()) -> {
                    var j = i
                    while (j < s.length && (s[j].isDigit() || s[j] == '.')) j++
                    if (j < s.length && (s[j] == 'e' || s[j] == 'E')) {
                        var k = j + 1
                        if (k < s.length && (s[k] == '+' || s[k] == '-')) k++
                        if (k < s.length && s[k].isDigit()) {
                            while (k < s.length && s[k].isDigit()) k++
                            j = k
                        }
                    }
                    val text = s.substring(i, j)
                    val value = text.toDoubleOrNull() ?: throw CalcException("数字写法不对：$text")
                    out += Token.Num(value)
                    i = j
                }
                c == 'π' -> { out += Token.Ident("pi"); i++ }
                c == '√' -> { out += Token.Ident("sqrt"); i++ }
                c.isLetter() || c == '_' -> {
                    var j = i
                    while (j < s.length && (s[j].isLetterOrDigit() || s[j] == '_')) j++
                    out += Token.Ident(s.substring(i, j).lowercase(Locale.US))
                    i = j
                }
                c in "+-*/^%!()," -> { out += Token.Op(c.toString()); i++ }
                else -> throw CalcException("不支持的字符：$c")
            }
        }
        return out
    }

    // ---------------- 语法（递归下降） ----------------

    private class Parser(private val tokens: List<Token>, private val degrees: Boolean) {
        private var pos = 0

        fun hasMore(): Boolean = pos < tokens.size

        private fun peek(): Token? = tokens.getOrNull(pos)

        fun parseExpr(): Double {
            var v = parseTerm()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.symbol == "+" || t.symbol == "-")) {
                    pos++
                    val rhs = parseTerm()
                    v = if (t.symbol == "+") v + rhs else v - rhs
                } else {
                    return v
                }
            }
        }

        private fun parseTerm(): Double {
            var v = parsePower()
            while (true) {
                val t = peek()
                when {
                    t is Token.Op && (t.symbol == "*" || t.symbol == "/") -> {
                        pos++
                        val rhs = parsePower()
                        if (t.symbol == "/") {
                            if (rhs == 0.0) throw CalcException("除数不能为 0")
                            v /= rhs
                        } else {
                            v *= rhs
                        }
                    }
                    // 隐式乘法：2π、3(1+2)、2sin(30)
                    t is Token.Num || t is Token.Ident || (t is Token.Op && t.symbol == "(") -> v *= parsePower()
                    else -> return v
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            val t = peek()
            if (t is Token.Op && t.symbol == "^") {
                pos++
                return base.pow(parsePower())
            }
            return base
        }

        private fun parseUnary(): Double {
            val t = peek()
            if (t is Token.Op && (t.symbol == "-" || t.symbol == "+")) {
                pos++
                val v = parseUnary()
                return if (t.symbol == "-") -v else v
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Double {
            var v = parsePrimary()
            while (true) {
                val t = peek()
                when {
                    t is Token.Op && t.symbol == "!" -> { pos++; v = factorial(v) }
                    t is Token.Op && t.symbol == "%" -> { pos++; v /= 100.0 }
                    else -> return v
                }
            }
        }

        private fun parsePrimary(): Double {
            val t = peek() ?: throw CalcException("表达式不完整")
            when (t) {
                is Token.Num -> { pos++; return t.value }
                is Token.Ident -> {
                    pos++
                    val name = t.name
                    if (name in FUNCTIONS) {
                        val nt = peek()
                        if (nt is Token.Op && nt.symbol == "(") {
                            pos++
                            val args = ArrayList<Double>()
                            val close = peek()
                            if (close is Token.Op && close.symbol == ")") {
                                pos++
                            } else {
                                while (true) {
                                    args += parseExpr()
                                    val sep = peek()
                                    if (sep is Token.Op && sep.symbol == ",") { pos++; continue }
                                    if (sep is Token.Op && sep.symbol == ")") { pos++; break }
                                    throw CalcException("函数 $name 的括号不匹配")
                                }
                            }
                            return callFunction(name, args)
                        }
                        // √9 这种无括号写法
                        if (name == "sqrt") return callFunction("sqrt", listOf(parsePostfix()))
                        throw CalcException("函数 $name 后面需要括号，例如 ${name}(30)")
                    }
                    CONSTANTS[name]?.let { return it }
                    throw CalcException("未知符号：$name")
                }
                is Token.Op -> {
                    if (t.symbol == "(") {
                        pos++
                        val v = parseExpr()
                        val close = peek()
                        if (close !is Token.Op || close.symbol != ")") throw CalcException("括号不匹配")
                        pos++
                        return v
                    }
                    throw CalcException("不完整的表达式：${t.symbol}")
                }
            }
        }

        private fun callFunction(name: String, args: List<Double>): Double {
            fun one(): Double {
                if (args.size != 1) throw CalcException("$name 需要 1 个参数")
                return args[0]
            }
            fun two(): Pair<Double, Double> {
                if (args.size != 2) throw CalcException("$name 需要 2 个参数")
                return args[0] to args[1]
            }
            return when (name) {
                "sin" -> sin(toRadians(one()))
                "cos" -> cos(toRadians(one()))
                "tan" -> tan(toRadians(one()))
                "asin" -> fromRadians(asin(one()))
                "acos" -> fromRadians(acos(one()))
                "atan" -> fromRadians(atan(one()))
                "sinh" -> sinh(one())
                "cosh" -> cosh(one())
                "tanh" -> tanh(one())
                "ln" -> {
                    val x = one()
                    if (x <= 0) throw CalcException("ln 的输入必须大于 0")
                    ln(x)
                }
                "log" -> {
                    val x = one()
                    if (x <= 0) throw CalcException("log 的输入必须大于 0")
                    log10(x)
                }
                "log2" -> {
                    val x = one()
                    if (x <= 0) throw CalcException("log2 的输入必须大于 0")
                    log2(x)
                }
                "sqrt" -> {
                    val x = one()
                    if (x < 0) throw CalcException("负数不能开平方")
                    sqrt(x)
                }
                "cbrt" -> cbrt(one())
                "abs" -> abs(one())
                "exp" -> exp(one())
                "floor" -> floor(one())
                "ceil" -> ceil(one())
                "round" -> round(one())
                "sign" -> sign(one())
                "pow" -> { val (a, b) = two(); a.pow(b) }
                "mod" -> {
                    val (a, b) = two()
                    if (b == 0.0) throw CalcException("除数不能为 0")
                    a % b
                }
                "gcd" -> { val (a, b) = two(); gcdOf(a, b) }
                "lcm" -> {
                    val (a, b) = two()
                    val g = gcdOf(a, b)
                    if (g == 0.0) 0.0 else abs(a * b) / g
                }
                "max" -> { val (a, b) = two(); max(a, b) }
                "min" -> { val (a, b) = two(); min(a, b) }
                "ncr" -> { val (n, r) = two(); combination(n, r) }
                "npr" -> { val (n, r) = two(); permutation(n, r) }
                else -> throw CalcException("未知函数：$name")
            }
        }

        private fun toRadians(v: Double): Double = if (degrees) Math.toRadians(v) else v
        private fun fromRadians(v: Double): Double = if (degrees) Math.toDegrees(v) else v
    }

    // ---------------- 辅助 ----------------

    private fun factorial(v: Double): Double {
        if (v < 0 || v != floor(v) || v > 170) throw CalcException("阶乘只支持 0–170 的整数")
        var r = 1.0
        var i = 2
        while (i <= v.toInt()) {
            r *= i
            i++
        }
        return r
    }

    private fun gcdOf(a: Double, b: Double): Double {
        var x = abs(a)
        var y = abs(b)
        if (x != floor(x) || y != floor(y)) throw CalcException("gcd 只支持整数")
        while (y != 0.0) {
            val t = x % y
            x = y
            y = t
        }
        return x
    }

    private fun combination(n: Double, r: Double): Double {
        if (n < 0 || r < 0 || n != floor(n) || r != floor(r) || r > n) throw CalcException("ncr 需要 0 ≤ r ≤ n 的整数")
        if (n > 170) throw CalcException("ncr 的 n 不能超过 170")
        return factorial(n) / (factorial(r) * factorial(n - r))
    }

    private fun permutation(n: Double, r: Double): Double {
        if (n < 0 || r < 0 || n != floor(n) || r != floor(r) || r > n) throw CalcException("npr 需要 0 ≤ r ≤ n 的整数")
        if (n > 170) throw CalcException("npr 的 n 不能超过 170")
        return factorial(n) / factorial(n - r)
    }
}
