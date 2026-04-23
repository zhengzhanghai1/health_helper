package com.longarc.android.healthhelper.ui.heart

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.common.SimpleTwoLineAdapter
import com.longarc.android.healthhelper.util.DateTimeUtils

// 页面：心率历史页
class HeartRateHistoryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_list)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.heart_rate_history)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val recycler = findViewById<RecyclerView>(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(this)

        val items = HealthRepository.get(this).db.getHeartRateHistory().map {
            "${it.bpm} ${getString(R.string.bpm)}" to DateTimeUtils.formatDateTime(it.measuredAt)
        }
        recycler.adapter = SimpleTwoLineAdapter(items)
    }

}
