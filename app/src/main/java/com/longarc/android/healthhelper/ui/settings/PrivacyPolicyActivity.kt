package com.longarc.android.healthhelper.ui.settings

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.R

class PrivacyPolicyActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_privacy)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.privacy_policy)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
