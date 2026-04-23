package com.longarc.android.healthhelper.util

import android.content.Context
import androidx.core.content.edit
import java.util.UUID

object UserManager {
    private const val PREFS = "user_prefs"
    private const val KEY_USER_ID = "user_id"
    @Volatile
    private var cachedUserId: String? = null

    /**
     * 返回本地用户ID：首次启动自动生成并落盘，卸载前保持不变。
     */
    fun userId(context: Context): String {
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
}
