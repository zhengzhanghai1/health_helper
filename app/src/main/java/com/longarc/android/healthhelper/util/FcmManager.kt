package com.wilddream.wordwhisper.app.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import android.widget.RemoteViews
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.RemoteMessage
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.ui.launch.LaunchLoadingActivity
import kotlin.random.Random

object FcmManager {
    private const val TAG_FCM = "FCM"
    private const val PREFS = "fcm_prefs"
    private const val KEY_FCM_TOKEN = "fcm_token"
    private const val CHANNEL_ID = "health_helper_fcm"
    private const val CHANNEL_ID_HOME_ENTRY = "health_helper_home_entry"
    private const val HOME_ENTRY_NOTIFY_ID = 24001
    @Volatile
    private var homeEntryNotifiedThisLaunch = false

    /**
     * 初始化 FCM：创建通知通道并主动拉取 token。
     */
    fun init(context: Context) {
        createChannel(context)
        createHomeEntryChannel(context)
        if (!ensureFirebaseReady(context)) {
            AppLogger.w("FCM init skipped: FirebaseApp not ready", TAG_FCM)
            return
        }
        fetchToken(context)
    }

    /**
     * 主动拉取 FCM token 并落地保存，便于后续上传到业务服务端。
     */
    fun fetchToken(context: Context) {
        if (!ensureFirebaseReady(context)) {
            AppLogger.w("FCM token fetch skipped: FirebaseApp not ready", TAG_FCM)
            return
        }
        runCatching {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token ->
                    onNewToken(context, token)
                }
                .addOnFailureListener { e ->
                    AppLogger.w("FCM token fetch failed: ${e.message}", TAG_FCM)
                }
        }.onFailure { e ->
            AppLogger.w("FCM token fetch crashed: ${e.message}", TAG_FCM)
        }
    }

    /**
     * 保存最新 token；业务可从本地读取并同步到服务端。
     */
    fun onNewToken(context: Context, token: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putString(KEY_FCM_TOKEN, token)
        }
        AppLogger.i("FCM token updated", TAG_FCM)
    }

    fun getCachedToken(context: Context): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FCM_TOKEN, null)
    }

    /**
     * 处理前台收到的 FCM 消息，并展示本地通知。
     */
    fun handleRemoteMessage(context: Context, message: RemoteMessage) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            AppLogger.w("FCM notify skipped: POST_NOTIFICATIONS not granted", TAG_FCM)
            return
        }

        val title = message.notification?.title ?: context.getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: message.data["message"]
            ?: return

        val openIntent = Intent(context, LaunchLoadingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(Random.nextInt(), notification)
        AppLogger.d("FCM notification shown", TAG_FCM)
    }

    /**
     * 每次启动后首次进入首页，触发一次本地通知。
     */
    fun showHomeEntryNotificationOnce(context: Context) {
        if (homeEntryNotifiedThisLaunch) return
        homeEntryNotifiedThisLaunch = true
        showHomeEntryNotification(context)
    }

    private fun showHomeEntryNotification(context: Context) {
        createHomeEntryChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            AppLogger.w("Home entry notify skipped: POST_NOTIFICATIONS not granted", TAG_FCM)
            return
        }

        val openIntent = Intent(context, LaunchLoadingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("from_home_entry_notification", true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            24002,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val compactViews = RemoteViews(context.packageName, R.layout.notification_home_entry_compact)
        val expandedViews = RemoteViews(context.packageName, R.layout.notification_home_entry)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_HOME_ENTRY)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setCustomContentView(compactViews)
            .setCustomBigContentView(expandedViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(HOME_ENTRY_NOTIFY_ID, notification)
        AppLogger.d("Home entry notification shown", TAG_FCM)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.app_name),
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)
    }

    private fun createHomeEntryChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID_HOME_ENTRY) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID_HOME_ENTRY,
            context.getString(R.string.home),
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)
    }

    // 业务逻辑：兼容未接入或配置异常场景，FCM 初始化失败时不影响主流程启动。
    private fun ensureFirebaseReady(context: Context): Boolean {
        val appContext = context.applicationContext
        return runCatching {
            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(appContext) != null
            }
        }.getOrDefault(false)
    }
}
