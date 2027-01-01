package com.wdsdgjx1.ds.feature.overlay

/**
 * 桌宠状态（纯逻辑，方便 JVM 单测）：
 * - [exp] 决定等级（每 100 经验 ~1 级）
 * - [fullness]（饱食）与 [mood]（心情）都在 0..100；按小时衰减，离线期间也按经过的小时数衰减（最多算 24 小时）
 */
data class PetState(
    val exp: Int = 0,
    val fullness: Int = 70,
    val mood: Int = 70,
    val updatedAtMs: Long = 0L,
) {
    val level: Int get() = exp / EXP_PER_LEVEL + 1
    val expInLevel: Int get() = exp % EXP_PER_LEVEL

    /** 从上次更新时间到现在的小时衰减（满 1 小时才扣，最多 24 小时）。 */
    fun decayedTo(nowMs: Long): PetState {
        if (updatedAtMs <= 0L) return copy(updatedAtMs = nowMs)
        if (nowMs <= updatedAtMs) return this
        val hours = ((nowMs - updatedAtMs) / HOUR_MS).coerceIn(0L, 24L).toInt()
        if (hours == 0) return this
        return copy(
            fullness = (fullness - 6 * hours).coerceAtLeast(0),
            mood = (mood - 4 * hours).coerceAtLeast(0),
            updatedAtMs = nowMs,
        )
    }

    fun fed(): PetState = copy(
        fullness = (fullness + 25).coerceAtMost(100),
        mood = (mood + 6).coerceAtMost(100),
        exp = exp + 6,
    )

    fun patted(): PetState = copy(
        mood = (mood + 10).coerceAtMost(100),
        exp = exp + 4,
    )

    fun played(): PetState = copy(
        mood = (mood + 18).coerceAtMost(100),
        fullness = (fullness - 10).coerceAtLeast(0),
        exp = exp + 12,
    )

    /** 表情（纯文本，绘制时不用字体图标）。 */
    fun face(): String = when {
        fullness <= 15 -> "(´･_･`)"
        mood >= 80 -> "(≧▽≦)"
        mood >= 55 -> "(＾▽＾)"
        mood >= 30 -> "(・_・)"
        else -> "(￣_￣)"
    }

    fun moodLabel(): String = when {
        fullness <= 15 -> "饿了…"
        mood >= 80 -> "超开心"
        mood >= 55 -> "心情不错"
        mood >= 30 -> "有点无聊"
        else -> "好无聊…"
    }

    fun encode(): String = "v1|$exp|$fullness|$mood|$updatedAtMs"

    companion object {
        const val EXP_PER_LEVEL = 100
        const val HOUR_MS = 3_600_000L
        val INITIAL = PetState()

        /** 解析状态文件；任何非法内容都回到初始状态，不抛异常。 */
        fun decode(text: String?): PetState {
            val parts = text?.trim()?.split("|") ?: return INITIAL
            if (parts.size < 5 || parts[0] != "v1") return INITIAL
            val exp = parts[1].toIntOrNull() ?: return INITIAL
            val full = parts[2].toIntOrNull() ?: return INITIAL
            val mood = parts[3].toIntOrNull() ?: return INITIAL
            val at = parts[4].toLongOrNull() ?: 0L
            return PetState(
                exp = exp.coerceAtLeast(0),
                fullness = full.coerceIn(0, 100),
                mood = mood.coerceIn(0, 100),
                updatedAtMs = at,
            )
        }
    }
}
