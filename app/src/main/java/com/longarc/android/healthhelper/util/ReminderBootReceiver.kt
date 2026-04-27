package com.wilddream.wordwhisper.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // 业务逻辑：系统重启或应用更新后，系统闹钟会被清理，需要恢复本地已开启的提醒。
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            ReminderScheduler.rescheduleEnabled(context)
        }
    }
}
