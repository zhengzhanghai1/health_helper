package com.wilddream.wordwhisper.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.model.RecordKind
import com.wilddream.wordwhisper.app.model.Reminder
import java.util.Calendar

object ReminderScheduler {
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_KIND = "extra_kind"
    private const val TAG_REMINDER = "Reminder"

    fun schedule(context: Context, reminder: Reminder) {
        if (!reminder.enabled) {
            AppLogger.d("schedule skipped: disabled id=${reminder.id}", TAG_REMINDER)
            return
        }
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
        // 业务逻辑：有精准闹钟能力时尽量准时；无权限时降级为非精准闹钟，避免启动或添加提醒时崩溃。
        try {
            if (canUseExactAlarm(alarmManager)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                AppLogger.i("scheduled exact id=${reminder.id}, triggerAt=$triggerAt", TAG_REMINDER)
            } else {
                scheduleInexact(alarmManager, triggerAt, pendingIntent)
                AppLogger.w("scheduled inexact fallback id=${reminder.id}, triggerAt=$triggerAt", TAG_REMINDER)
            }
        } catch (e: SecurityException) {
            scheduleInexact(alarmManager, triggerAt, pendingIntent)
            AppLogger.w("exact alarm denied, fallback inexact id=${reminder.id}", TAG_REMINDER)
        }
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
        AppLogger.d("cancel id=$reminderId", TAG_REMINDER)
    }

    fun rescheduleEnabled(context: Context) {
        HealthRepository.get(context).db.getReminders()
            .filter { it.enabled }
            .forEach { schedule(context, it) }
    }

    private fun canUseExactAlarm(alarmManager: AlarmManager): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }

    private fun scheduleInexact(
        alarmManager: AlarmManager,
        triggerAt: Long,
        pendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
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
