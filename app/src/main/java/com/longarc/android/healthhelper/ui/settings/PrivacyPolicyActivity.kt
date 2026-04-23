package com.longarc.android.healthhelper.ui.settings

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R

// 页面：隐私政策页
class PrivacyPolicyActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_privacy)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.privacy_policy)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }
    }
}
