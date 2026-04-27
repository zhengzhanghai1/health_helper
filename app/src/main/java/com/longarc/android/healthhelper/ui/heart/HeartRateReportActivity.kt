package com.wilddream.wordwhisper.app.ui.heart

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.util.DateTimeUtils

// 页面：心率报告详情页
class HeartRateReportActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_heart_rate_report)
        com.wilddream.wordwhisper.app.util.SystemBarInsets.applyEdgeToEdge(this)

        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.detail)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val bpm = intent.getIntExtra(EXTRA_BPM, 0)
        val measuredTime = intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis())
        val stressLevel = intent.getIntExtra(EXTRA_STRESS_LEVEL, STRESS_MEDIUM)

        findViewById<TextView>(R.id.tv_report_bpm).text = "$bpm ${getString(R.string.bpm)}"
        findViewById<TextView>(R.id.tv_report_time).text = DateTimeUtils.formatDateTime(measuredTime)
        findViewById<TextView>(R.id.tv_report_result).text = when {
            bpm == 0 -> getString(R.string.no_data)
            bpm < 60 -> getString(R.string.low_bp)
            bpm <= 100 -> getString(R.string.normal_bg)
            else -> getString(R.string.high_bp)
        }
        findViewById<TextView>(R.id.tv_report_stress).text = when (stressLevel) {
            STRESS_LOW -> getString(R.string.stress_low)
            STRESS_HIGH -> getString(R.string.stress_high)
            else -> getString(R.string.stress_medium)
        }
    }

    companion object {
        const val EXTRA_BPM = "extra_bpm"
        const val EXTRA_TIME = "extra_time"
        const val EXTRA_STRESS_LEVEL = "extra_stress_level"

        const val STRESS_LOW = 0
        const val STRESS_MEDIUM = 1
        const val STRESS_HIGH = 2
    }
}
