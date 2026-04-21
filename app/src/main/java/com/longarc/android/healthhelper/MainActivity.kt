package com.longarc.android.healthhelper

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.home.HomeFragment
import com.longarc.android.healthhelper.ui.settings.SettingsFragment
import com.longarc.android.healthhelper.ui.tracker.TrackerFragment
import com.longarc.android.healthhelper.util.LocaleManager

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        LocaleManager.applySavedLocale(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        HealthRepository.get(this).db.seedIfEmpty()

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        if (savedInstanceState == null) {
            switchFragment(HomeFragment())
        }
        bottomNav.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.nav_home -> switchFragment(HomeFragment())
                R.id.nav_tracker -> switchFragment(TrackerFragment())
                R.id.nav_settings -> switchFragment(SettingsFragment())
            }
            true
        }
    }

    private fun switchFragment(fragment: Fragment) {
        supportFragmentManager
            .beginTransaction()
            .replace(R.id.main_container, fragment)
            .commit()
    }
}
