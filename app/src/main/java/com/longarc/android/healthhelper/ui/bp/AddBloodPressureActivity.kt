package com.longarc.android.healthhelper.ui.bp

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.common.CenterScalePickerView
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.util.DateTimeUtils
import com.longarc.android.healthhelper.util.HealthRules
import java.util.Calendar

class AddBloodPressureActivity : AppCompatActivity() {
    private var selectedTime = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_blood_pressure)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.new_record)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val npSys = findViewById<CenterScalePickerView>(R.id.np_systolic)
        val npDia = findViewById<CenterScalePickerView>(R.id.np_diastolic)
        val npPulse = findViewById<CenterScalePickerView>(R.id.np_pulse)
        val tvType = findViewById<TextView>(R.id.tv_bp_type)
        val tvTime = findViewById<TextView>(R.id.tv_time_value)
        val npYear = findViewById<CenterScalePickerView>(R.id.np_bp_year)
        val npMonth = findViewById<CenterScalePickerView>(R.id.np_bp_month)
        val npDay = findViewById<CenterScalePickerView>(R.id.np_bp_day)
        val npHour = findViewById<CenterScalePickerView>(R.id.np_bp_hour)
        val npMinute = findViewById<CenterScalePickerView>(R.id.np_bp_minute)

        npSys.setRange(70, 220); npSys.setValue(100)
        npDia.setRange(40, 130); npDia.setValue(60)
        npPulse.setRange(40, 200); npPulse.setValue(60)

        fun refreshType() {
            val t = HealthRules.classifyBloodPressure(npSys.getValue(), npDia.getValue())
            tvType.text = UiTextMapper.bpTypeText(this, t)
        }
        refreshType()
        tvTime.text = DateTimeUtils.formatDateTime(selectedTime)
        bindInlineDatePicker(npYear, npMonth, npDay, npHour, npMinute, tvTime)

        npSys.setOnValueChangedListener { refreshType() }
        npDia.setOnValueChangedListener { refreshType() }

        findViewById<Button>(R.id.btn_save_bp).setOnClickListener {
            val id = HealthRepository.get(this).db.addBloodPressure(
                npSys.getValue(),
                npDia.getValue(),
                npPulse.getValue(),
                selectedTime
            )
            Toast.makeText(this, R.string.record_saved, Toast.LENGTH_SHORT).show()
            startActivity(android.content.Intent(this, BloodPressureDetailActivity::class.java).apply {
                putExtra(BloodPressureDetailActivity.EXTRA_BP_ID, id)
            })
            finish()
        }
    }

    private fun bindInlineDatePicker(
        npYear: CenterScalePickerView,
        npMonth: CenterScalePickerView,
        npDay: CenterScalePickerView,
        npHour: CenterScalePickerView,
        npMinute: CenterScalePickerView,
        tvTime: TextView
    ) {
        val c = Calendar.getInstance().apply { timeInMillis = selectedTime }
        var updating = false
        var dayMax = c.getActualMaximum(Calendar.DAY_OF_MONTH)

        npYear.setRange(2020, 2099)
        npYear.setValue(c.get(Calendar.YEAR))
        npMonth.setRange(1, 12)
        npMonth.setValue(c.get(Calendar.MONTH) + 1)
        npHour.setRange(0, 23)
        npHour.setValue(c.get(Calendar.HOUR_OF_DAY))
        npMinute.setRange(0, 59)
        npMinute.setValue(c.get(Calendar.MINUTE))

        fun updateDayRangeIfNeeded() {
            val maxDay = Calendar.getInstance().apply {
                set(npYear.getValue(), npMonth.getValue() - 1, 1)
            }.getActualMaximum(Calendar.DAY_OF_MONTH)
            if (maxDay == dayMax) return
            dayMax = maxDay
            val oldDay = npDay.getValue()
            npDay.setRange(1, maxDay)
            npDay.setValue(oldDay.coerceAtMost(maxDay))
        }

        fun syncTime(ensureDayRange: Boolean) {
            if (updating) return
            updating = true
            if (ensureDayRange) updateDayRangeIfNeeded()
            c.set(npYear.getValue(), npMonth.getValue() - 1, npDay.getValue(), npHour.getValue(), npMinute.getValue(), 0)
            c.set(Calendar.MILLISECOND, 0)
            selectedTime = c.timeInMillis
            tvTime.text = DateTimeUtils.formatDateTime(selectedTime)
            updating = false
        }

        npDay.setRange(1, dayMax)
        npDay.setValue(c.get(Calendar.DAY_OF_MONTH))

        npYear.setOnValueChangedListener { syncTime(true) }
        npMonth.setOnValueChangedListener { syncTime(true) }
        npDay.setOnValueChangedListener { syncTime(false) }
        npHour.setOnValueChangedListener { syncTime(false) }
        npMinute.setOnValueChangedListener { syncTime(false) }
        syncTime(true)
    }

}
