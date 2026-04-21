package com.longarc.android.healthhelper.ui.bg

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
import com.longarc.android.healthhelper.model.BloodSugarState
import com.longarc.android.healthhelper.ui.common.SimpleTwoLineAdapter
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.util.DateTimeUtils

class BloodSugarHistoryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_list)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.blood_sugar)

        findViewById<TextView>(R.id.tv_title).text = getString(R.string.blood_sugar)
        val recycler = findViewById<RecyclerView>(R.id.recycler)
        recycler.layoutManager = LinearLayoutManager(this)

        val records = HealthRepository.get(this).db.getBloodSugarHistory(BloodSugarState.ALL)
        recycler.adapter = SimpleTwoLineAdapter(records.map {
            "${"%.1f".format(it.valueMmolL)} ${getString(R.string.mmol_l)}" to
                "${UiTextMapper.bgTypeText(this, it.type)} · ${UiTextMapper.bgStateText(this, it.state)} · ${DateTimeUtils.formatDateTime(it.measuredAt)}"
        })

        val button = findViewById<Button>(R.id.btn_primary)
        button.visibility = View.VISIBLE
        button.text = getString(R.string.add_record)
        button.setOnClickListener {
            startActivity(Intent(this, AddBloodSugarActivity::class.java))
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
