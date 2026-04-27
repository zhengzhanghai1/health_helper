package com.wilddream.wordwhisper.app.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.data.HealthRepository

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        createChannel(context)
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, 0L)
        val reminder = HealthRepository.get(context).db.getReminders().firstOrNull { it.id == reminderId }
        if (reminder == null || !reminder.enabled) {
            AppLogger.w("receive skipped: missing or disabled id=$reminderId", TAG_REMINDER)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            AppLogger.w("receive skipped: POST_NOTIFICATIONS not granted id=$reminderId", TAG_REMINDER)
            ReminderScheduler.schedule(context, reminder)
            return
        }

        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: "HEART_RATE"
        val message = when (kind) {
            "BLOOD_PRESSURE" -> context.getString(R.string.remind_bp)
            "BLOOD_SUGAR" -> context.getString(R.string.remind_bg)
            else -> context.getString(R.string.remind_hr)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
        AppLogger.i("notification shown id=$reminderId", TAG_REMINDER)
        ReminderScheduler.schedule(context, reminder)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder),
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "health_helper_reminders"
        private const val TAG_REMINDER = "Reminder"
    }
}
