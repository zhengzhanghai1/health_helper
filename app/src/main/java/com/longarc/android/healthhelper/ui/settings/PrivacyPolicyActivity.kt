package com.wilddream.wordwhisper.app.ui.settings

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.wilddream.wordwhisper.app.R

// 页面：隐私政策页
class PrivacyPolicyActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_privacy)
        com.wilddream.wordwhisper.app.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.privacy_policy)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }
    }
}
