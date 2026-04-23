package com.longarc.android.healthhelper.ui.bp

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.util.DateTimeUtils

// 页面：血压报告详情页
class BloodPressureDetailActivity : AppCompatActivity() {
    private var recordId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bp_detail)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)

        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.detail)
        findViewById<View>(R.id.btn_top_back).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btn_top_action).apply {
            visibility = View.VISIBLE
            setImageResource(android.R.drawable.ic_menu_delete)
            setOnClickListener { deleteRecord() }
        }

        recordId = intent.getLongExtra(EXTRA_BP_ID, -1L)
        if (recordId <= 0L) {
            finish()
            return
        }

        bindRecord()
    }

    private fun bindRecord() {
        val record = HealthRepository.get(this).db.getBloodPressureById(recordId)
        if (record == null) {
            Toast.makeText(this, R.string.no_data, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        findViewById<TextView>(R.id.tv_bp_detail_value).text =
            "${record.systolic}/${record.diastolic} ${getString(R.string.mmhg)}"
        findViewById<TextView>(R.id.tv_bp_detail_type).text =
            UiTextMapper.bpTypeText(this, record.type)
        findViewById<TextView>(R.id.tv_bp_detail_systolic).text =
            "${record.systolic} ${getString(R.string.mmhg)}"
        findViewById<TextView>(R.id.tv_bp_detail_diastolic).text =
            "${record.diastolic} ${getString(R.string.mmhg)}"
        findViewById<TextView>(R.id.tv_bp_detail_pulse).text =
            "${record.pulse} ${getString(R.string.bpm)}"
        findViewById<TextView>(R.id.tv_bp_detail_time).text =
            DateTimeUtils.formatDateTime(record.measuredAt)
    }

    private fun deleteRecord() {
        HealthRepository.get(this).db.deleteBloodPressure(recordId)
        Toast.makeText(this, R.string.record_deleted, Toast.LENGTH_SHORT).show()
        setResult(RESULT_OK)
        finish()
    }

    companion object {
        const val EXTRA_BP_ID = "extra_bp_id"
    }
}
