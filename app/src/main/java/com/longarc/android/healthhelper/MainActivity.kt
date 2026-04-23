package com.longarc.android.healthhelper

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.home.HomeFragment
import com.longarc.android.healthhelper.ui.settings.SettingsFragment
import com.longarc.android.healthhelper.ui.tracker.TrackerFragment
import com.longarc.android.healthhelper.ad.AdManager
import com.longarc.android.healthhelper.util.FirebaseManager
import com.longarc.android.healthhelper.util.LocaleManager
import com.longarc.android.healthhelper.util.UserManager

// 页面：主页面（Home/Tracker/Settings）
class MainActivity : AppCompatActivity() {
    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        LocaleManager.applySavedLocale(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 应用入口初始化：用户ID + Firebase + MAX + 演示数据。
        val userId = UserManager.userId(this)
        FirebaseManager.init(this)
        AdManager.init(this, userId)
        HealthRepository.get(this).db.seedIfEmpty()

        bottomNav = findViewById(R.id.bottom_nav)
        if (savedInstanceState == null) {
            // 首次进入默认展示首页。
            switchFragment(HomeFragment())
        }
        bottomNav.setOnItemSelectedListener {
            // 底部导航驱动三大主页面切换。
            when (it.itemId) {
                R.id.nav_home -> switchFragment(HomeFragment())
                R.id.nav_tracker -> switchFragment(TrackerFragment())
                R.id.nav_settings -> switchFragment(SettingsFragment())
            }
            true
        }
    }

    fun openTracker(tabIndex: Int) {
        val targetTab = tabIndex.coerceIn(0, 1)
        if (bottomNav.selectedItemId != R.id.nav_tracker) {
            bottomNav.selectedItemId = R.id.nav_tracker
        }
        switchFragment(TrackerFragment.newInstance(targetTab))
    }

    private fun switchFragment(fragment: Fragment) {
        supportFragmentManager
            .beginTransaction()
            .replace(R.id.main_container, fragment)
            .commit()
    }
}
