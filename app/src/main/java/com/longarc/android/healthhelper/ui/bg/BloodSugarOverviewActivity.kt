package com.longarc.android.healthhelper.ui.bg

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.model.BloodSugarState
import com.longarc.android.healthhelper.model.BloodSugarType
import com.longarc.android.healthhelper.ui.common.StatsBarRenderer
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.ui.reminder.ReminderListActivity

// 页面：血糖预览页
class BloodSugarOverviewActivity : AppCompatActivity() {
    private lateinit var spinner: Spinner
    private lateinit var tvStats: TextView
    private lateinit var countsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bg_overview)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.blood_sugar)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        spinner = findViewById(R.id.sp_bg_filter_overview)
        tvStats = findViewById(R.id.tv_bg_stats)
        countsContainer = findViewById(R.id.layout_bg_counts)

        val states = BloodSugarState.entries
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, states.map {
            UiTextMapper.bgStateText(this, it)
        })
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                refresh(states[position])
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }

        findViewById<Button>(R.id.btn_bg_all_history).setOnClickListener {
            startActivity(Intent(this, BloodSugarHistoryActivity::class.java))
        }
        findViewById<Button>(R.id.btn_bg_add_record).setOnClickListener {
            startActivity(Intent(this, AddBloodSugarActivity::class.java))
        }
        findViewById<Button>(R.id.btn_bg_add_reminder).setOnClickListener {
            startActivity(Intent(this, ReminderListActivity::class.java))
        }

        refresh(BloodSugarState.ALL)
    }

    private fun refresh(state: BloodSugarState) {
        val db = HealthRepository.get(this).db
        val stats = db.getBloodSugarStats(state)
        tvStats.text = "Latest: ${"%.1f".format(stats.latest)} ${getString(R.string.mmol_l)}\n" +
            "3-day Avg: ${"%.1f".format(stats.avg3Days)} ${getString(R.string.mmol_l)}\n" +
            "Overall Avg: ${"%.1f".format(stats.avgTotal)} ${getString(R.string.mmol_l)}\n" +
            "Total: ${stats.total}"

        val counts = db.getBloodSugarTypeCounts(state)
        val rows = BloodSugarType.entries.map {
            Triple(
                UiTextMapper.bgTypeText(this, it),
                counts[it] ?: 0,
                when (it) {
                    BloodSugarType.HYPO -> R.color.type_low
                    BloodSugarType.NORMAL -> R.color.type_normal
                    BloodSugarType.ELEVATED -> R.color.type_high
                    BloodSugarType.HYPER -> R.color.type_hyper
                }
            )
        }
        StatsBarRenderer.renderBars(this, countsContainer, rows, R.drawable.bg_round_soft_green)
    }

}
