package com.longarc.android.healthhelper.data

import android.content.Context

class HealthRepository private constructor(context: Context) {
    val db = HealthDbHelper(context.applicationContext)

    companion object {
        @Volatile
        private var instance: HealthRepository? = null

        fun get(context: Context): HealthRepository {
            return instance ?: synchronized(this) {
                instance ?: HealthRepository(context).also { instance = it }
            }
        }
    }
}
