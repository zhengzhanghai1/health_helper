package com.longarc.android.healthhelper.ui.bg

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.ui.tracker.BloodSugarTrackerFragment

// 页面：首页血糖入口页
class HomeBloodSugarTrackerActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home_bg_tracker)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)

        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.blood_sugar)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.home_bg_tracker_container, BloodSugarTrackerFragment())
                .commit()
        }
    }
}
