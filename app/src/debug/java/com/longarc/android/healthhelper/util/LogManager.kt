package com.longarc.android.healthhelper.util

import android.util.Log

/**
 * 调试日志管理器（仅存在于 debug 源集）。
 * 说明：
 * 1. 该类只会参与 Debug 构建，Release 构建产物不包含此类。
 * 2. 适合在调试阶段统一控制日志输出格式与长度分段策略。
 */
object LogManager {
    private const val DEFAULT_TAG = "HealthHelper"
    private const val MAX_LOG_LENGTH = 3500

    fun d(message: String, tag: String = DEFAULT_TAG) = printChunks(Log.DEBUG, tag, message, null)

    fun i(message: String, tag: String = DEFAULT_TAG) = printChunks(Log.INFO, tag, message, null)

    fun w(message: String, tag: String = DEFAULT_TAG) = printChunks(Log.WARN, tag, message, null)

    fun e(message: String, tag: String = DEFAULT_TAG, throwable: Throwable? = null) =
        printChunks(Log.ERROR, tag, message, throwable)

    private fun printChunks(priority: Int, tag: String, message: String, throwable: Throwable?) {
        if (message.isEmpty()) {
            Log.println(priority, tag, "")
            throwable?.let { Log.println(priority, tag, Log.getStackTraceString(it)) }
            return
        }

        var start = 0
        while (start < message.length) {
            val end = (start + MAX_LOG_LENGTH).coerceAtMost(message.length)
            Log.println(priority, tag, message.substring(start, end))
            start = end
        }
        throwable?.let { Log.println(priority, tag, Log.getStackTraceString(it)) }
    }
}
