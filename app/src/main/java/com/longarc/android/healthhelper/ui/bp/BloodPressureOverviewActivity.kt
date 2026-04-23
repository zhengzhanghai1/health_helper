package com.longarc.android.healthhelper.ui.bp

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.model.BloodPressureType
import com.longarc.android.healthhelper.ui.common.StatsBarRenderer
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.ui.reminder.ReminderListActivity
import com.longarc.android.healthhelper.util.DateTimeUtils
import java.util.Calendar

// 页面：血压预览页
class BloodPressureOverviewActivity : AppCompatActivity() {
    private var startMillis: Long = DateTimeUtils.startOfDaysAgo(1)
    private var endMillis: Long = System.currentTimeMillis()

    private lateinit var tvStats: TextView
    private lateinit var countsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bp_overview)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.blood_pressure)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        tvStats = findViewById(R.id.tv_bp_stats)
        countsContainer = findViewById(R.id.layout_bp_counts)

        findViewById<Button>(R.id.btn_pick_bp_start).setOnClickListener {
            pickDate(startMillis) { startMillis = it; refresh() }
        }
        findViewById<Button>(R.id.btn_pick_bp_end).setOnClickListener {
            pickDate(endMillis) { endMillis = it + 24 * 60 * 60 * 1000 - 1; refresh() }
        }

        findViewById<Button>(R.id.btn_bp_all_history).setOnClickListener {
            startActivity(Intent(this, BloodPressureHistoryActivity::class.java))
        }
        findViewById<Button>(R.id.btn_bp_add_record).setOnClickListener {
            startActivity(Intent(this, AddBloodPressureActivity::class.java))
        }
        findViewById<Button>(R.id.btn_bp_add_reminder).setOnClickListener {
            startActivity(Intent(this, ReminderListActivity::class.java))
        }

        refresh()
    }

    private fun refresh() {
        val db = HealthRepository.get(this).db
        val stats = db.getBloodPressureStats(startMillis, endMillis)
        tvStats.text = "${getString(R.string.max)} ${stats.maxSystolic}/${stats.maxDiastolic} ${getString(R.string.mmhg)}\n" +
            "${getString(R.string.min)} ${stats.minSystolic}/${stats.minDiastolic} ${getString(R.string.mmhg)}\n" +
            "${getString(R.string.avg)} ${"%.1f".format(stats.avgSystolic)}/${"%.1f".format(stats.avgDiastolic)} ${getString(R.string.mmhg)}\n" +
            "Total: ${stats.total}"

        val counts = db.getBloodPressureTypeCounts(startMillis, endMillis)
        val rows = BloodPressureType.entries.map {
            Triple(
                UiTextMapper.bpTypeText(this, it),
                counts[it] ?: 0,
                when (it) {
                    BloodPressureType.LOW -> R.color.type_low
                    BloodPressureType.IDEAL, BloodPressureType.NORMAL -> R.color.type_normal
                    BloodPressureType.NORMAL_HIGH -> R.color.type_high
                    BloodPressureType.HYPERTENSION -> R.color.type_hyper
                }
            )
        }
        StatsBarRenderer.renderBars(this, countsContainer, rows, R.drawable.bg_round_soft_green)
    }

    private fun pickDate(baseMillis: Long, onPicked: (Long) -> Unit) {
        val c = Calendar.getInstance().apply { timeInMillis = baseMillis }
        DatePickerDialog(this, { _, y, m, d ->
            val picked = Calendar.getInstance().apply {
                set(y, m, d, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            onPicked(picked.timeInMillis)
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }

}
