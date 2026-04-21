package com.longarc.android.healthhelper.ui.bp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.common.SimpleTwoLineAdapter
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.util.DateTimeUtils

class BloodPressureHistoryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_list)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.blood_pressure)

        findViewById<TextView>(R.id.tv_title).text = getString(R.string.blood_pressure)
        val recycler = findViewById<RecyclerView>(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(this)

        val list = HealthRepository.get(this).db.getBloodPressureHistory()
        val adapter = SimpleTwoLineAdapter(list.map {
            "${it.systolic}/${it.diastolic} ${getString(R.string.mmhg)}" to
                "${UiTextMapper.bpTypeText(this, it.type)} · ${DateTimeUtils.formatDateTime(it.measuredAt)}"
        })
        recycler.adapter = adapter

        val button = findViewById<Button>(R.id.btn_primary)
        button.visibility = View.VISIBLE
        button.text = getString(R.string.add_record)
        button.setOnClickListener {
            startActivity(Intent(this, AddBloodPressureActivity::class.java))
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
