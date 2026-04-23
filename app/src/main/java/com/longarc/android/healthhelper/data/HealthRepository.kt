package com.longarc.android.healthhelper.data

import android.content.Context

// 业务入口：统一提供数据库访问单例，避免页面各自创建 DB 带来的资源浪费。
class HealthRepository private constructor(context: Context) {
    val db = HealthDbHelper(context.applicationContext)

    companion object {
        @Volatile
        private var instance: HealthRepository? = null

        fun get(context: Context): HealthRepository {
            // 双重检查锁：保证线程安全，同时减少加锁开销。
            return instance ?: synchronized(this) {
                instance ?: HealthRepository(context).also { instance = it }
            }
        }
    }
}
