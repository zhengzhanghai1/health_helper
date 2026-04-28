package com.wilddream.wordwhisper.app

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.ui.home.HomeFragment
import com.wilddream.wordwhisper.app.ui.settings.SettingsFragment
import com.wilddream.wordwhisper.app.ui.tracker.TrackerFragment
import com.wilddream.wordwhisper.app.util.LocaleManager
import com.wilddream.wordwhisper.app.util.ReminderScheduler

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
        window.navigationBarColor = getColor(android.R.color.white)
        window.statusBarColor = getColor(R.color.surface_bg)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        // 启动页已完成 SDK 初始化，主页仅加载业务数据。
        HealthRepository.get(this).db.seedIfEmpty()
        // 业务逻辑：应用启动时恢复已开启提醒，处理系统重启、应用更新后闹钟被清掉的情况。
        ReminderScheduler.rescheduleEnabled(this)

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
