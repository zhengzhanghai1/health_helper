package com.wilddream.wordwhisper.app.ui.heart

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.ui.common.SimpleTwoLineAdapter
import com.wilddream.wordwhisper.app.util.DateTimeUtils

// 页面：心率历史页
class HeartRateHistoryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_list)
        com.wilddream.wordwhisper.app.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.heart_rate_history)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val recycler = findViewById<RecyclerView>(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(this)

        val records = HealthRepository.get(this).db.getHeartRateHistory()
        val items = records.map {
            "${it.bpm} ${getString(R.string.bpm)}" to DateTimeUtils.formatDateTime(it.measuredAt)
        }
        recycler.adapter = SimpleTwoLineAdapter(
            items = items,
            showArrow = true,
            onClick = { position ->
                val record = records.getOrNull(position) ?: return@SimpleTwoLineAdapter
                startActivity(
                    Intent(this, HeartRateReportActivity::class.java)
                        .putExtra(HeartRateReportActivity.EXTRA_BPM, record.bpm)
                        .putExtra(HeartRateReportActivity.EXTRA_TIME, record.measuredAt)
                )
            }
        )
    }

}
