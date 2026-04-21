package com.longarc.android.healthhelper.ui.bg

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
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
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.new_record)

        val spinner = findViewById<Spinner>(R.id.sp_bg_state)
        val seek = findViewById<SeekBar>(R.id.seek_bg)
        val tvValue = findViewById<TextView>(R.id.tv_bg_value)
        val tvType = findViewById<TextView>(R.id.tv_bg_type)
        val tvTime = findViewById<TextView>(R.id.tv_bg_time_value)

        val states = BloodSugarState.entries.filter { it != BloodSugarState.ALL }
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            states.map { UiTextMapper.bgStateText(this, it) }
        )
        tvTime.text = DateTimeUtils.formatDateTime(selectedTime)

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

        findViewById<Button>(R.id.btn_pick_bg_time).setOnClickListener {
            pickDateTime {
                selectedTime = it
                tvTime.text = DateTimeUtils.formatDateTime(it)
            }
        }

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
