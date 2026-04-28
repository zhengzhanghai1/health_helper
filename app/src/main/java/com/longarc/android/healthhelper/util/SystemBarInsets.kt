package com.wilddream.wordwhisper.app.util

import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.wilddream.wordwhisper.app.R

object SystemBarInsets {
    /**
     * 为 Activity 根布局统一应用状态栏/导航栏安全区，避免刘海屏/打孔屏与手势区遮挡。
     */
    fun applyEdgeToEdge(activity: AppCompatActivity, includeBottomInset: Boolean = true) {
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        activity.window.navigationBarColor = activity.getColor(android.R.color.white)
        activity.window.statusBarColor = activity.getColor(R.color.surface_bg)
        WindowInsetsControllerCompat(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        val content = activity.findViewById<ViewGroup>(android.R.id.content)
        val root: View = content.getChildAt(0) ?: return

        val baseLeft = root.paddingLeft
        val baseTop = root.paddingTop
        val baseRight = root.paddingRight
        val baseBottom = root.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                baseLeft + systemBars.left,
                baseTop + systemBars.top,
                baseRight + systemBars.right,
                baseBottom + if (includeBottomInset) systemBars.bottom else 0
            )
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }
}
