package com.longarc.android.healthhelper.ui.reminder

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.model.Reminder
import com.longarc.android.healthhelper.model.RecordKind
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.util.ReminderScheduler

// 页面：提醒列表页
class ReminderListActivity : AppCompatActivity() {
    private lateinit var recycler: RecyclerView
    private lateinit var adapter: ReminderAdapter
    private val db by lazy { HealthRepository.get(this).db }
    private var reminders = emptyList<Reminder>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_list)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)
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
            onLongClick = { reminder ->
                db.deleteReminder(reminder.id)
                ReminderScheduler.cancel(this, reminder.id)
                Toast.makeText(this, R.string.record_deleted, Toast.LENGTH_SHORT).show()
                loadData()
            }
        )
        recycler.adapter = adapter

        val button = findViewById<Button>(R.id.btn_primary)
        button.visibility = View.VISIBLE
        button.text = getString(R.string.add_reminder)
        button.setOnClickListener { showAddDialog() }

        loadData()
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

    private fun showAddDialog() {
        val content = layoutInflater.inflate(R.layout.dialog_add_reminder, null)
        val spinner = content.findViewById<Spinner>(R.id.sp_kind)
        val timePicker = content.findViewById<TimePicker>(R.id.time_picker)
        val weekdaysLayout = content.findViewById<LinearLayout>(R.id.layout_weekdays)
        timePicker.setIs24HourView(true)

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
            }.also { weekdaysLayout.addView(it) }
        }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.add_reminder))
            .setView(content)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                var mask = 0
                dayChecks.forEachIndexed { index, checkBox ->
                    if (checkBox.isChecked) mask = mask or (1 shl index)
                }
                val id = db.addReminder(
                    kinds[spinner.selectedItemPosition],
                    timePicker.hour,
                    timePicker.minute,
                    mask
                )
                val reminder = db.getReminders().first { it.id == id }
                ReminderScheduler.schedule(this, reminder)
                loadData()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

}
