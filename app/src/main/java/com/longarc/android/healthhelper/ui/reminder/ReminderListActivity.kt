package com.wilddream.wordwhisper.app.ui.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.GridLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.model.Reminder
import com.wilddream.wordwhisper.app.model.RecordKind
import com.wilddream.wordwhisper.app.ui.common.CenterScalePickerView
import com.wilddream.wordwhisper.app.ui.common.UiTextMapper
import com.wilddream.wordwhisper.app.util.ReminderScheduler
import java.util.Calendar

// 页面：提醒列表页
class ReminderListActivity : AppCompatActivity() {
    private lateinit var recycler: RecyclerView
    private lateinit var adapter: ReminderAdapter
    private val db by lazy { HealthRepository.get(this).db }
    private var reminders = emptyList<Reminder>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_list)
        com.wilddream.wordwhisper.app.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.reminder)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        recycler = findViewById(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(this)

        adapter = ReminderAdapter(
            items = emptyList(),
            onToggle = { reminder, isEnabled ->
                db.updateReminderEnabled(reminder.id, isEnabled)
                try {
                    if (isEnabled) {
                        ReminderScheduler.schedule(this, reminder.copy(enabled = true))
                    } else {
                        ReminderScheduler.cancel(this, reminder.id)
                    }
                } catch (_: Exception) {
                }
                recycler.post { loadData() }
            },
            onClick = { reminder ->
                showReminderDetail(reminder)
            }
        )
        recycler.adapter = adapter

        val button = findViewById<Button>(R.id.btn_primary)
        button.visibility = View.VISIBLE
        button.text = getString(R.string.add_reminder)
        button.setOnClickListener { showAddDialog() }

        requestNotificationPermissionIfNeeded()
        requestExactAlarmPermissionIfNeeded()
        loadData()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) return
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            REQUEST_NOTIFICATION_PERMISSION
        )
    }

    private fun requestExactAlarmPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (alarmManager.canScheduleExactAlarms()) return
        AlertDialog.Builder(this)
            .setTitle(R.string.reminder_permission_title)
            .setMessage(R.string.reminder_permission_message)
            .setPositiveButton(R.string.reminder_permission_open) { _, _ ->
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun loadData() {
        reminders = db.getReminders()
        val weekdaysNames = listOf(
            getString(R.string.monday_short),
            getString(R.string.tuesday_short),
            getString(R.string.wednesday_short),
            getString(R.string.thursday_short),
            getString(R.string.friday_short),
            getString(R.string.saturday_short),
            getString(R.string.sunday_short)
        )

        adapter.submit(reminders.map {
            val time = String.format("%02d:%02d", it.hour, it.minute)
            val days = if (it.weekdaysMask == 0) {
                getString(R.string.all)
            } else {
                weekdaysNames.mapIndexedNotNull { idx, d -> if ((it.weekdaysMask and (1 shl idx)) != 0) d else null }
                    .joinToString(",")
            }
            ReminderAdapter.ReminderRow(
                reminder = it,
                line1 = UiTextMapper.recordKindText(this, it.kind),
                line2 = "$time · $days"
            )
        })
    }

    private fun showReminderDetail(reminder: Reminder) {
        val content = layoutInflater.inflate(R.layout.dialog_reminder_detail, null)
        content.findViewById<TextView>(R.id.tv_reminder_detail_type).text =
            UiTextMapper.recordKindText(this, reminder.kind)
        content.findViewById<TextView>(R.id.tv_reminder_detail_time).text =
            String.format("%02d:%02d", reminder.hour, reminder.minute)
        content.findViewById<TextView>(R.id.tv_reminder_detail_weekdays).text =
            weekdaysText(reminder.weekdaysMask)
        content.findViewById<TextView>(R.id.tv_reminder_detail_status).text =
            getString(if (reminder.enabled) R.string.enabled else R.string.disabled)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.detail)
            .setView(content)
            .setPositiveButton(R.string.delete) { _, _ ->
                deleteReminder(reminder)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
        dialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_round)
    }

    private fun deleteReminder(reminder: Reminder) {
        db.deleteReminder(reminder.id)
        ReminderScheduler.cancel(this, reminder.id)
        Toast.makeText(this, R.string.record_deleted, Toast.LENGTH_SHORT).show()
        loadData()
    }

    private fun weekdaysText(weekdaysMask: Int): String {
        if (weekdaysMask == 0) return getString(R.string.all)
        val weekdaysNames = listOf(
            getString(R.string.monday_short),
            getString(R.string.tuesday_short),
            getString(R.string.wednesday_short),
            getString(R.string.thursday_short),
            getString(R.string.friday_short),
            getString(R.string.saturday_short),
            getString(R.string.sunday_short)
        )
        return weekdaysNames.mapIndexedNotNull { idx, day ->
            if ((weekdaysMask and (1 shl idx)) != 0) day else null
        }.joinToString(",")
    }

    private fun showAddDialog() {
        val content = layoutInflater.inflate(R.layout.dialog_add_reminder, null)
        val spinner = content.findViewById<Spinner>(R.id.sp_kind)
        val hourPicker = content.findViewById<CenterScalePickerView>(R.id.picker_reminder_hour)
        val minutePicker = content.findViewById<CenterScalePickerView>(R.id.picker_reminder_minute)
        val weekdaysLayout = content.findViewById<GridLayout>(R.id.layout_weekdays)
        val now = Calendar.getInstance()

        // 提醒时间使用与血压选择器一致的滚轮样式，避免系统 TimePicker 在不同机型上样式不统一。
        hourPicker.setRange(0, 23)
        hourPicker.setValueFormatter { "%02d".format(it) }
        hourPicker.setValue(now.get(Calendar.HOUR_OF_DAY))
        minutePicker.setRange(0, 59)
        minutePicker.setValueFormatter { "%02d".format(it) }
        minutePicker.setValue(now.get(Calendar.MINUTE))

        val kinds = RecordKind.entries
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            kinds.map { UiTextMapper.recordKindText(this, it) }
        )

        val dayLabels = listOf(
            getString(R.string.monday_short),
            getString(R.string.tuesday_short),
            getString(R.string.wednesday_short),
            getString(R.string.thursday_short),
            getString(R.string.friday_short),
            getString(R.string.saturday_short),
            getString(R.string.sunday_short)
        )
        val dayChecks = dayLabels.map { label ->
            CheckBox(this).apply {
                text = label
                textSize = 12f
                isChecked = true
                buttonTintList = getColorStateList(R.color.reminder_weekday_check_tint)
                maxLines = 1
                minHeight = 0
                minimumHeight = 0
                includeFontPadding = false
                val horizontalPadding = (4 * resources.displayMetrics.density).toInt()
                setPadding(horizontalPadding, 8, horizontalPadding, 8)
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(0, 4, 0, 4)
                }
            }.also { weekdaysLayout.addView(it) }
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.add_reminder))
            .setView(content)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                var mask = 0
                dayChecks.forEachIndexed { index, checkBox ->
                    if (checkBox.isChecked) mask = mask or (1 shl index)
                }
                val id = db.addReminder(
                    kinds[spinner.selectedItemPosition],
                    hourPicker.getValue(),
                    minutePicker.getValue(),
                    mask
                )
                val reminder = db.getReminders().first { it.id == id }
                ReminderScheduler.schedule(this, reminder)
                loadData()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
        dialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_round)
    }

    companion object {
        private const val REQUEST_NOTIFICATION_PERMISSION = 3001
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

}
