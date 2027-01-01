package com.wdsdgjx1.ds.feature.music

import android.content.Context
import android.net.Uri
import java.io.File

/** 歌词行：时间（毫秒）+ 文本。 */
data class LrcLine(val timeMs: Long, val text: String)

/**
 * LRC 歌词解析与定位。
 * 设计思路参考 Mineradio（GPL-3.0）的“歌词舞台”玩法，本文件为 Kotlin 原创实现，未复制其代码。
 */
object Lrc {
    private val TAG = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")

    /** 解析 LRC 文本：支持一行多个时间戳，忽略无时间戳行与空文本行。 */
    fun parse(text: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        for (raw in text.lineSequence()) {
            val matches = TAG.findAll(raw).toList()
            if (matches.isEmpty()) continue
            val content = raw.substring(matches.last().range.last + 1).trim()
            if (content.isEmpty()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toLongOrNull() ?: continue
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> (frac.toLongOrNull() ?: 0L) * 100
                    2 -> (frac.toLongOrNull() ?: 0L) * 10
                    else -> frac.take(3).toLongOrNull() ?: 0L
                }
                out.add(LrcLine(min * 60_000 + sec * 1000 + ms, content))
            }
        }
        return out.sortedBy { it.timeMs }
    }

    /** 当前时间对应的歌词行下标；未到第一句时返回 -1。 */
    fun currentIndex(lines: List<LrcLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs) idx = i else break
        }
        return idx
    }

    /** 同名 .lrc 侧车歌词（仅本地 file:// 音频）。 */
    fun sidecarLyrics(context: Context, uriString: String): List<LrcLine> {
        val path = if (uriString.startsWith("file://")) Uri.parse(uriString).path else null
        if (path.isNullOrEmpty()) return emptyList()
        val audio = File(path)
        val parent = audio.parentFile ?: return emptyList()
        val lrc = File(parent, audio.nameWithoutExtension + ".lrc")
        if (!lrc.isFile) return emptyList()
        return runCatching { parse(lrc.readText()) }.getOrDefault(emptyList())
    }
}
