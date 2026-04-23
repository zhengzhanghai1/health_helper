package com.longarc.android.healthhelper

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.home.HomeFragment
import com.longarc.android.healthhelper.ui.settings.SettingsFragment
import com.longarc.android.healthhelper.ui.tracker.TrackerFragment
import com.longarc.android.healthhelper.util.LocaleManager

// 页面：主页面（Home/Tracker/Settings）
class MainActivity : AppCompatActivity() {
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var mainContainer: View

    override fun onCreate(savedInstanceState: Bundle?) {
        LocaleManager.applySavedLocale(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 业务逻辑：主页面启用安全区适配，避免打孔屏/状态栏/手势区遮挡关键 UI。
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // 启动页已完成 SDK 初始化，主页仅加载业务数据。
        HealthRepository.get(this).db.seedIfEmpty()

        mainContainer = findViewById(R.id.main_container)
        bottomNav = findViewById(R.id.bottom_nav)
        applyWindowInsets()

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

    private fun applyWindowInsets() {
        val baseContainerPaddingTop = mainContainer.paddingTop
        val baseNavPaddingBottom = bottomNav.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            mainContainer.setPadding(
                mainContainer.paddingLeft,
                baseContainerPaddingTop + systemBars.top,
                mainContainer.paddingRight,
                mainContainer.paddingBottom
            )
            bottomNav.setPadding(
                bottomNav.paddingLeft,
                bottomNav.paddingTop,
                bottomNav.paddingRight,
                baseNavPaddingBottom + systemBars.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(findViewById(android.R.id.content))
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
