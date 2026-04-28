package com.wilddream.wordwhisper.app.util

import android.content.Context
import androidx.core.content.edit
import java.util.UUID

object UserManager {
    private const val PREFS = "user_prefs"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_INSTALL_UTC_MS = "install_utc_ms"
    private const val MS_PER_HOUR = 60L * 60L * 1000L
    private const val MS_PER_DAY = 24L * 60L * 60L * 1000L
    @Volatile
    private var cachedUserId: String? = null
    @Volatile
    private var cachedInstallUtcMs: Long? = null

    /**
     * 返回本地用户ID：首次启动自动生成并落盘，卸载前保持不变。
     */
    fun userId(context: Context): String {
        // 业务逻辑：读取用户ID时同步确保“安装UTC时间”已落盘，避免后续 Day 计算缺失。
        ensureInstallUtcMs(context)
        cachedUserId?.let { return it }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_USER_ID, null)
        if (!existing.isNullOrBlank()) {
            cachedUserId = existing
            return existing
        }

        val newId = UUID.randomUUID().toString()
        prefs.edit { putString(KEY_USER_ID, newId) }
        cachedUserId = newId
        return newId
    }

    /**
     * 返回安装后的第几天（Day 0 开始计数），按 UTC 时间计算。
     */
    fun dayNumber(context: Context): Int {
        val installUtcMs = ensureInstallUtcMs(context)
        val nowUtcMs = System.currentTimeMillis()
        // 按 UTC 自然日计算 Day 差值：跨到下一天即 +1，而不是按满 24 小时累计。
        val installDay = Math.floorDiv(installUtcMs, MS_PER_DAY)
        val nowDay = Math.floorDiv(nowUtcMs, MS_PER_DAY)
        return (nowDay - installDay).toInt().coerceAtLeast(0)
    }

    /**
     * 判断当前是否为安装后的指定 Day（Day 0 开始，按 UTC 自然日）。
     */
    fun isDay(context: Context, day: Int): Boolean {
        if (day < 0) return false
        return dayNumber(context) == day
    }

    /**
     * 判断从首次安装启动到现在，是否已经超过指定小时数。
     */
    fun isInstalledOverHours(context: Context, hours: Int): Boolean {
        if (hours < 0) return false
        val installUtcMs = ensureInstallUtcMs(context)
        val elapsedMs = System.currentTimeMillis() - installUtcMs
        // 业务逻辑：这里按真实经过时长计算，和 Day 逻辑的 UTC 自然日不同。
        return elapsedMs >= hours * MS_PER_HOUR
    }

    /**
     * 读取或初始化安装 UTC 时间戳（毫秒）。
     */
    private fun ensureInstallUtcMs(context: Context): Long {
        cachedInstallUtcMs?.let { return it }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getLong(KEY_INSTALL_UTC_MS, 0L)
        if (existing > 0L) {
            cachedInstallUtcMs = existing
            return existing
        }

        val nowUtcMs = System.currentTimeMillis()
        prefs.edit { putLong(KEY_INSTALL_UTC_MS, nowUtcMs) }
        cachedInstallUtcMs = nowUtcMs
        return nowUtcMs
    }
}
