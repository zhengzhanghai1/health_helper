package com.longarc.android.healthhelper.ui.bp

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.NumberPicker
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.util.DateTimeUtils
import com.longarc.android.healthhelper.util.HealthRules
import java.util.Calendar

class AddBloodPressureActivity : AppCompatActivity() {
    private var selectedTime = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_blood_pressure)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.new_record)

        val npSys = findViewById<NumberPicker>(R.id.np_systolic)
        val npDia = findViewById<NumberPicker>(R.id.np_diastolic)
        val npPulse = findViewById<NumberPicker>(R.id.np_pulse)
        val tvType = findViewById<TextView>(R.id.tv_bp_type)
        val tvTime = findViewById<TextView>(R.id.tv_time_value)

        npSys.minValue = 70; npSys.maxValue = 220; npSys.value = 100
        npDia.minValue = 40; npDia.maxValue = 130; npDia.value = 60
        npPulse.minValue = 40; npPulse.maxValue = 200; npPulse.value = 60

        fun refreshType() {
            val t = HealthRules.classifyBloodPressure(npSys.value, npDia.value)
            tvType.text = UiTextMapper.bpTypeText(this, t)
        }
        refreshType()
        tvTime.text = DateTimeUtils.formatDateTime(selectedTime)

        val listener = NumberPicker.OnValueChangeListener { _, _, _ -> refreshType() }
        npSys.setOnValueChangedListener(listener)
        npDia.setOnValueChangedListener(listener)

        findViewById<Button>(R.id.btn_pick_time).setOnClickListener {
            pickDateTime { millis ->
                selectedTime = millis
                tvTime.text = DateTimeUtils.formatDateTime(millis)
            }
        }

        findViewById<Button>(R.id.btn_save_bp).setOnClickListener {
            HealthRepository.get(this).db.addBloodPressure(npSys.value, npDia.value, npPulse.value, selectedTime)
            Toast.makeText(this, R.string.record_saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun pickDateTime(onPicked: (Long) -> Unit) {
        val c = Calendar.getInstance().apply { timeInMillis = selectedTime }
        DatePickerDialog(this, { _, y, m, d ->
            TimePickerDialog(this, { _, hour, minute ->
                c.set(y, m, d, hour, minute)
                onPicked(c.timeInMillis)
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
