package com.longarc.android.healthhelper.ui.heart

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.util.DateTimeUtils

// 页面：心率报告详情页
class HeartRateReportActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_heart_rate_report)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)

        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.detail)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val bpm = intent.getIntExtra(EXTRA_BPM, 0)
        val measuredTime = intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis())

        findViewById<TextView>(R.id.tv_report_bpm).text = "$bpm ${getString(R.string.bpm)}"
        findViewById<TextView>(R.id.tv_report_time).text = DateTimeUtils.formatDateTime(measuredTime)
        findViewById<TextView>(R.id.tv_report_result).text = when {
            bpm == 0 -> getString(R.string.no_data)
            bpm < 60 -> getString(R.string.low_bp)
            bpm <= 100 -> getString(R.string.normal_bg)
            else -> getString(R.string.high_bp)
        }
    }

    companion object {
        const val EXTRA_BPM = "extra_bpm"
        const val EXTRA_TIME = "extra_time"
    }
}
