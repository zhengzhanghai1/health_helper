package com.longarc.android.healthhelper.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.longarc.android.healthhelper.model.RecordKind
import com.longarc.android.healthhelper.model.Reminder
import java.util.Calendar

object ReminderScheduler {
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_KIND = "extra_kind"

    fun schedule(context: Context, reminder: Reminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_KIND, reminder.kind.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAt = computeNextTrigger(reminder.hour, reminder.minute, reminder.weekdaysMask)
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    fun cancel(context: Context, reminderId: Long) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }

    private fun computeNextTrigger(hour: Int, minute: Int, weekdaysMask: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        fun isEnabledDay(dayOfWeek: Int): Boolean {
            val normalized = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
            return (weekdaysMask and (1 shl normalized)) != 0
        }

        if (weekdaysMask == 0) {
            if (target.before(now)) target.add(Calendar.DAY_OF_YEAR, 1)
            return target.timeInMillis
        }

        repeat(8) {
            if (!target.before(now) && isEnabledDay(target.get(Calendar.DAY_OF_WEEK))) {
                return target.timeInMillis
            }
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    fun kindTitle(kind: RecordKind): String {
        return when (kind) {
            RecordKind.HEART_RATE -> "Heart rate"
            RecordKind.BLOOD_PRESSURE -> "Blood pressure"
            RecordKind.BLOOD_SUGAR -> "Blood sugar"
        }
    }
}
