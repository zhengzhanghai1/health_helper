package com.wilddream.wordwhisper.app.ui.bg

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.model.BloodSugarState
import com.wilddream.wordwhisper.app.ui.common.SimpleTwoLineAdapter
import com.wilddream.wordwhisper.app.ui.common.UiTextMapper
import com.wilddream.wordwhisper.app.util.DateTimeUtils

// 页面：血糖历史页
class BloodSugarHistoryActivity : AppCompatActivity() {
    private lateinit var adapter: SimpleTwoLineAdapter
    private var records = emptyList<com.wilddream.wordwhisper.app.model.BloodSugarRecord>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_list)
        com.wilddream.wordwhisper.app.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.blood_sugar)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val recycler = findViewById<RecyclerView>(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(this)

        adapter = SimpleTwoLineAdapter(
            items = emptyList(),
            showArrow = true,
            onClick = { position ->
                val record = records.getOrNull(position) ?: return@SimpleTwoLineAdapter
                startActivity(Intent(this, BloodSugarDetailActivity::class.java).apply {
                    putExtra(BloodSugarDetailActivity.EXTRA_BG_ID, record.id)
                })
            }
        )
        recycler.adapter = adapter

        val button = findViewById<Button>(R.id.btn_primary)
        button.visibility = View.VISIBLE
        button.text = getString(R.string.add_record)
        button.setOnClickListener {
            startActivity(Intent(this, AddBloodSugarActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        records = HealthRepository.get(this).db.getBloodSugarHistory(BloodSugarState.ALL)
        adapter.submit(records.map {
            "${"%.1f".format(it.valueMmolL)} ${getString(R.string.mmol_l)}" to
                "${UiTextMapper.bgTypeText(this, it.type)} · ${UiTextMapper.bgStateText(this, it.state)} · ${DateTimeUtils.formatDateTime(it.measuredAt)}"
        })
    }

}
