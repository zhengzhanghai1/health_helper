package com.longarc.android.healthhelper.util

/**
 * 统一日志入口（Release 实现）。
 * Release 下为 no-op，确保不会输出调试日志。
 */
object AppLogger {
    fun d(message: String, tag: String = "HealthHelper") = Unit

    fun i(message: String, tag: String = "HealthHelper") = Unit

    fun w(message: String, tag: String = "HealthHelper") = Unit

    fun e(message: String, tag: String = "HealthHelper", throwable: Throwable? = null) = Unit
}
