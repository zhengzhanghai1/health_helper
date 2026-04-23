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

// 页面：血压历史页
class BloodPressureHistoryActivity : AppCompatActivity() {
    private lateinit var adapter: SimpleTwoLineAdapter
    private var records = emptyList<com.longarc.android.healthhelper.model.BloodPressureRecord>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_list)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.blood_pressure)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val recycler = findViewById<RecyclerView>(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(this)

        adapter = SimpleTwoLineAdapter(emptyList(), onClick = { position ->
            val record = records.getOrNull(position) ?: return@SimpleTwoLineAdapter
            startActivity(Intent(this, BloodPressureDetailActivity::class.java).apply {
                putExtra(BloodPressureDetailActivity.EXTRA_BP_ID, record.id)
            })
        })
        recycler.adapter = adapter

        val button = findViewById<Button>(R.id.btn_primary)
        button.visibility = View.VISIBLE
        button.text = getString(R.string.add_record)
        button.setOnClickListener {
            startActivity(Intent(this, AddBloodPressureActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        records = HealthRepository.get(this).db.getBloodPressureHistory()
        adapter.submit(records.map {
            "${it.systolic}/${it.diastolic} ${getString(R.string.mmhg)}" to
                "${UiTextMapper.bpTypeText(this, it.type)} · ${DateTimeUtils.formatDateTime(it.measuredAt)}"
        })
    }
}
