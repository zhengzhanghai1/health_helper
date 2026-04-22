package com.longarc.android.healthhelper.ui.bg

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.NumberPicker
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.model.BloodSugarState
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.util.DateTimeUtils
import com.longarc.android.healthhelper.util.HealthRules
import java.util.Calendar

class AddBloodSugarActivity : AppCompatActivity() {
    private var selectedTime = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_blood_sugar)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.new_record)
        findViewById<TextView>(R.id.btn_top_back).setOnClickListener { finish() }

        val spinner = findViewById<Spinner>(R.id.sp_bg_state)
        val seek = findViewById<SeekBar>(R.id.seek_bg)
        val tvValue = findViewById<TextView>(R.id.tv_bg_value)
        val tvType = findViewById<TextView>(R.id.tv_bg_type)
        val tvTime = findViewById<TextView>(R.id.tv_bg_time_value)
        val npYear = findViewById<NumberPicker>(R.id.np_bg_year)
        val npMonth = findViewById<NumberPicker>(R.id.np_bg_month)
        val npDay = findViewById<NumberPicker>(R.id.np_bg_day)
        val npHour = findViewById<NumberPicker>(R.id.np_bg_hour)
        val npMinute = findViewById<NumberPicker>(R.id.np_bg_minute)

        val states = BloodSugarState.entries.filter { it != BloodSugarState.ALL }
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            states.map { UiTextMapper.bgStateText(this, it) }
        )
        tvTime.text = DateTimeUtils.formatDateTime(selectedTime)
        bindInlineDatePicker(npYear, npMonth, npDay, npHour, npMinute, tvTime)

        fun valueFromSeek() = seek.progress / 10.0 + 2.0

        fun refresh() {
            val value = valueFromSeek()
            val state = states[spinner.selectedItemPosition]
            val type = HealthRules.classifyBloodSugar(value, state)
            tvValue.text = String.format("%.1f %s", value, getString(R.string.mmol_l))
            tvType.text = UiTextMapper.bgTypeText(this, type)
        }

        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                refresh()
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = refresh()
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
        refresh()

        findViewById<Button>(R.id.btn_save_bg).setOnClickListener {
            HealthRepository.get(this).db.addBloodSugar(
                valueMmolL = valueFromSeek(),
                state = states[spinner.selectedItemPosition],
                measuredAt = selectedTime
            )
            Toast.makeText(this, R.string.record_saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun bindInlineDatePicker(
        npYear: NumberPicker,
        npMonth: NumberPicker,
        npDay: NumberPicker,
        npHour: NumberPicker,
        npMinute: NumberPicker,
        tvTime: TextView
    ) {
        val c = Calendar.getInstance().apply { timeInMillis = selectedTime }

        npYear.minValue = 2020
        npYear.maxValue = 2099
        npYear.value = c.get(Calendar.YEAR)
        npMonth.minValue = 1
        npMonth.maxValue = 12
        npMonth.value = c.get(Calendar.MONTH) + 1
        npHour.minValue = 0
        npHour.maxValue = 23
        npHour.value = c.get(Calendar.HOUR_OF_DAY)
        npMinute.minValue = 0
        npMinute.maxValue = 59
        npMinute.value = c.get(Calendar.MINUTE)
        npHour.setFormatter { String.format("%02d", it) }
        npMinute.setFormatter { String.format("%02d", it) }

        fun updateDayRange() {
            val maxDay = Calendar.getInstance().apply {
                set(npYear.value, npMonth.value - 1, 1)
            }.getActualMaximum(Calendar.DAY_OF_MONTH)
            val oldDay = npDay.value
            npDay.minValue = 1
            npDay.maxValue = maxDay
            npDay.value = oldDay.coerceAtMost(maxDay)
        }

        fun syncTime() {
            updateDayRange()
            c.set(npYear.value, npMonth.value - 1, npDay.value, npHour.value, npMinute.value, 0)
            c.set(Calendar.MILLISECOND, 0)
            selectedTime = c.timeInMillis
            tvTime.text = DateTimeUtils.formatDateTime(selectedTime)
        }

        npDay.minValue = 1
        npDay.maxValue = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        npDay.value = c.get(Calendar.DAY_OF_MONTH)

        val dateListener = NumberPicker.OnValueChangeListener { _, _, _ -> syncTime() }
        npYear.setOnValueChangedListener(dateListener)
        npMonth.setOnValueChangedListener(dateListener)
        npDay.setOnValueChangedListener(dateListener)
        npHour.setOnValueChangedListener(dateListener)
        npMinute.setOnValueChangedListener(dateListener)
        syncTime()
    }

}
