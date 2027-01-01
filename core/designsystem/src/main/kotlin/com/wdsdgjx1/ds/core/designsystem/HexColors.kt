package com.wdsdgjx1.ds.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * 十六进制颜色解析（纯 Kotlin 实现，不依赖 android.graphics，可在 JVM 单测里直接跑）。
 * 接受 RRGGBB / #RRGGBB / AARRGGBB / #AARRGGBB，大小写与首尾空格均容忍。
 */
object HexColors {

    /** 规范化成 "#RRGGBB" 或 "#AARRGGBB"（大写）；格式不对返回 null。 */
    fun normalize(input: String): String? {
        val raw = input.trim().removePrefix("#").uppercase()
        if (raw.length != 6 && raw.length != 8) return null
        if (raw.any { it !in "0123456789ABCDEF" }) return null
        return "#$raw"
    }

    /** 解析成 Compose 颜色；6 位按不透明处理，8 位按 AARRGGBB。 */
    fun parse(input: String): Color? {
        val hex = normalize(input) ?: return null
        val digits = hex.substring(1)
        val argb = if (digits.length == 6) 0xFF000000L or digits.toLong(16) else digits.toLong(16)
        return Color(argb.toInt())
    }
}
