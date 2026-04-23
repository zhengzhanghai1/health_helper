package com.longarc.android.healthhelper.util

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

object FirebaseManager {
    private data class PendingEvent(
        val name: String,
        val params: Bundle?
    )

    private const val MAX_PENDING_EVENTS = 200

    @Volatile
    private var initialized = false
    @Volatile
    private var analytics: FirebaseAnalytics? = null
    private val pendingEvents = ArrayDeque<PendingEvent>()

    /**
     * 初始化 Firebase，并把本地用户ID同步到 Analytics 和 Crashlytics。
     */
    fun init(context: Context): Boolean {
        if (initialized) return true
        synchronized(this) {
            if (initialized) return true

            // 先尝试初始化 FirebaseApp；未配置 google-services 时可能返回 null。
            val app = if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseApp.getInstance()
            } else {
                FirebaseApp.initializeApp(context)
            } ?: return false

            // 初始化成功后，统一设置用户ID，便于跨 SDK 关联同一用户行为与崩溃。
            val userId = UserManager.userId(context)
            val firebaseAnalytics = FirebaseAnalytics.getInstance(app.applicationContext)
            firebaseAnalytics.setUserId(userId)
            FirebaseCrashlytics.getInstance().setUserId(userId)

            analytics = firebaseAnalytics
            initialized = true
            flushPendingLocked()
            return true
        }
    }

    /**
     * 统一埋点入口：用于记录页面行为和业务事件。
     */
    fun logEvent(context: Context, eventName: String, params: Bundle? = null) {
        val safeParams = params?.let { Bundle(it) }

        // 初始化成功后直接上报；失败时先缓存到内存，等后续初始化成功再补发。
        if (!init(context.applicationContext)) {
            synchronized(this) {
                enqueuePendingLocked(eventName, safeParams)
            }
            return
        }

        analytics?.logEvent(eventName, safeParams)
    }

    private fun enqueuePendingLocked(eventName: String, params: Bundle?) {
        if (pendingEvents.size >= MAX_PENDING_EVENTS) {
            pendingEvents.removeFirst()
        }
        pendingEvents.addLast(PendingEvent(eventName, params))
    }

    private fun flushPendingLocked() {
        val firebaseAnalytics = analytics ?: return
        while (pendingEvents.isNotEmpty()) {
            val event = pendingEvents.removeFirst()
            firebaseAnalytics.logEvent(event.name, event.params)
        }
    }
}
