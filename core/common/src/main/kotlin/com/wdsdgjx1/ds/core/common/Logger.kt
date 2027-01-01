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
