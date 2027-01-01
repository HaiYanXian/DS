package com.wdsdgjx1.ds.core.common

/** 统一错误模型（core:common）。UI 不得直接展示 Throwable/toString。 */
sealed interface AppError {
    data object NetworkUnavailable : AppError
    data object NetworkTimeout : AppError
    data class HttpError(val code: Int) : AppError
    data object Unauthorized : AppError
    data object RateLimited : AppError
    data object ParseError : AppError
    data object CacheCorrupt : AppError
    data object PermissionDenied : AppError
    data object StorageFull : AppError
    data object UnsupportedDevice : AppError
    data object Unknown : AppError
}

enum class RetryPolicy { RETRY, USER_ACTION, NONE }

fun AppError.retryPolicy(): RetryPolicy = when (this) {
    AppError.NetworkUnavailable, AppError.NetworkTimeout, AppError.RateLimited -> RetryPolicy.RETRY
    AppError.Unauthorized, AppError.PermissionDenied, AppError.StorageFull -> RetryPolicy.USER_ACTION
    else -> RetryPolicy.NONE
}

fun Throwable.toAppError(): AppError = when (this) {
    is java.net.UnknownHostException -> AppError.NetworkUnavailable
    is java.net.SocketTimeoutException -> AppError.NetworkTimeout
    is java.net.ConnectException -> AppError.NetworkUnavailable
    is java.io.IOException -> AppError.NetworkUnavailable
    is SecurityException -> AppError.PermissionDenied
    else -> AppError.Unknown
}

fun AppError.fallbackHintZh(): String = when (this) {
    AppError.NetworkUnavailable -> "网络不可用，已使用本地缓存"
    AppError.NetworkTimeout -> "请求超时，已使用本地缓存"
    is AppError.HttpError -> "服务返回错误（${code}），请稍后重试"
    AppError.Unauthorized -> "未授权或登录已失效"
    AppError.RateLimited -> "请求过于频繁，请稍后再试"
    AppError.ParseError -> "数据解析失败"
    AppError.CacheCorrupt -> "本地缓存损坏，可重置恢复"
    AppError.PermissionDenied -> "缺少必要权限，请到系统设置中授予"
    AppError.StorageFull -> "存储空间不足"
    AppError.UnsupportedDevice -> "当前设备不支持该功能"
    AppError.Unknown -> "未知错误"
}
