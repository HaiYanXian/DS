package com.wdsdgjx1.ds.core.common

/** 统一日志接口；实现负责过滤敏感信息（密码/Key/Cookie/自定义一言正文/本地路径）。 */
interface Logger {
    fun d(tag: String, msg: String)
    fun i(tag: String, msg: String)
    fun w(tag: String, msg: String)
    fun e(tag: String, msg: String, error: Throwable? = null)
}

object NoopLogger : Logger {
    override fun d(tag: String, msg: String) = Unit
    override fun i(tag: String, msg: String) = Unit
    override fun w(tag: String, msg: String) = Unit
    override fun e(tag: String, msg: String, error: Throwable?) = Unit
}

private val SENSITIVE = listOf(
    GatekeeperConst.FIRST_LAUNCH_PASSWORD,
    "Cookie", "cookie=", "Authorization", "Bearer ", "api_key", "apiKey", "token=",
)

/** 写日志前的脱敏处理。 */
fun redactForLog(msg: String): String {
    var out = msg
    for (s in SENSITIVE) {
        if (s.isNotEmpty()) out = out.replace(s, "***")
    }
    return out
}

/**
 * 本地文件日志（实现 Logger，供设置里的「本地日志写入」开关使用）。
 * 写库/加载失败等异常通过它落到 app/files/logs/ds.log；开关关闭时不再写入。
 * 单文件超过 [MAX_BYTES] 时轮转为 ds.log.1（只保留一份历史）。
 */
object AppLog : Logger {
    @Volatile var enabled: Boolean = true
    @Volatile var file: java.io.File? = null

    override fun d(tag: String, msg: String) = write("D", tag, msg, null)
    override fun i(tag: String, msg: String) = write("I", tag, msg, null)
    override fun w(tag: String, msg: String) = write("W", tag, msg, null)
    override fun e(tag: String, msg: String, error: Throwable?) = write("E", tag, msg, error)

    private fun write(level: String, tag: String, msg: String, error: Throwable?) {
        if (!enabled) return
        val target = file ?: return
        val line = buildString {
            append(java.time.LocalDateTime.now().toString().replace('T', ' ').take(19))
            append(' ').append(level).append('/').append(tag).append(": ").append(redactForLog(msg))
            if (error != null) append(" | ").append(error.javaClass.simpleName).append(": ").append(error.message ?: "")
        }
        runCatching {
            synchronized(this) {
                target.parentFile?.mkdirs()
                if (target.length() > MAX_BYTES) {
                    val old = java.io.File(target.path + ".1")
                    if (old.exists()) old.delete()
                    target.renameTo(old)
                }
                target.appendText(line + "\n")
            }
        }
    }

    private const val MAX_BYTES = 512 * 1024
}
