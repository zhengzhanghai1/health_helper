package com.longarc.android.healthhelper.ui.bg

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.model.BloodSugarType
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.util.DateTimeUtils

// 页面：血糖报告详情页
class BloodSugarDetailActivity : AppCompatActivity() {
    private var recordId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bg_detail)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)

        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.detail)
        findViewById<View>(R.id.btn_top_back).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btn_top_action).apply {
            visibility = View.VISIBLE
            setImageResource(android.R.drawable.ic_menu_delete)
            setOnClickListener { deleteRecord() }
        }

        recordId = intent.getLongExtra(EXTRA_BG_ID, -1L)
        if (recordId <= 0L) {
            finish()
            return
        }

        bindRecord()
    }

    private fun bindRecord() {
        val record = HealthRepository.get(this).db.getBloodSugarById(recordId)
        if (record == null) {
            Toast.makeText(this, R.string.no_data, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val valueText = String.format("%.1f %s", record.valueMmolL, getString(R.string.mmol_l))
        val typeText = UiTextMapper.bgTypeText(this, record.type)

        findViewById<TextView>(R.id.tv_bg_detail_value).text = valueText
        findViewById<TextView>(R.id.tv_bg_detail_type).text = typeText
        findViewById<TextView>(R.id.tv_bg_detail_type).setTextColor(colorForType(record.type))

        findViewById<TextView>(R.id.tv_bg_detail_value_line).text = valueText
        findViewById<TextView>(R.id.tv_bg_detail_type_line).text = typeText
        findViewById<TextView>(R.id.tv_bg_detail_state).text = UiTextMapper.bgStateText(this, record.state)
        findViewById<TextView>(R.id.tv_bg_detail_time).text = DateTimeUtils.formatDateTime(record.measuredAt)
    }

    private fun deleteRecord() {
        HealthRepository.get(this).db.deleteBloodSugar(recordId)
        Toast.makeText(this, R.string.record_deleted, Toast.LENGTH_SHORT).show()
        setResult(RESULT_OK)
        finish()
    }

    private fun colorForType(type: BloodSugarType): Int {
        return when (type) {
            BloodSugarType.HYPO -> getColor(R.color.type_low)
            BloodSugarType.NORMAL -> getColor(R.color.type_normal)
            BloodSugarType.ELEVATED -> getColor(R.color.type_high)
            BloodSugarType.HYPER -> getColor(R.color.type_hyper)
        }
    }

    companion object {
        const val EXTRA_BG_ID = "extra_bg_id"
    }
}
