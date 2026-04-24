package com.longarc.android.healthhelper.util

/**
 * 统一日志入口（Debug 实现）。
 * 业务层统一调用 AppLogger，Debug 下实际转发到 LogManager 输出。
 */
object AppLogger {
    fun d(message: String, tag: String = "HealthHelper") = LogManager.d(message, tag)

    fun i(message: String, tag: String = "HealthHelper") = LogManager.i(message, tag)

    fun w(message: String, tag: String = "HealthHelper") = LogManager.w(message, tag)

    fun e(message: String, tag: String = "HealthHelper", throwable: Throwable? = null) =
        LogManager.e(message, tag, throwable)
}
