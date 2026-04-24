package com.longarc.android.healthhelper.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.TextView
import android.content.pm.ApplicationInfo
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.ad.AdManager
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.model.BloodPressureType
import com.longarc.android.healthhelper.model.BloodSugarType
import com.longarc.android.healthhelper.ui.bg.HomeBloodSugarTrackerActivity
import com.longarc.android.healthhelper.ui.bp.HomeBloodPressureTrackerActivity
import com.longarc.android.healthhelper.ui.heart.HeartRateHistoryActivity
import com.longarc.android.healthhelper.ui.heart.HeartRateMeasureActivity

class HomeFragment : Fragment() {
    private var bpValueView: TextView? = null
    private var bgValueView: TextView? = null
    private var hrLatestView: TextView? = null
    private var heartAnimView: ImageView? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        bpValueView = view.findViewById(R.id.tv_home_bp_value)
        bgValueView = view.findViewById(R.id.tv_home_bg_value)
        hrLatestView = view.findViewById(R.id.tv_home_hr_latest)
        heartAnimView = view.findViewById(R.id.iv_home_heart_anim)

        // 首页入口：分别跳转到测量、历史、血压追踪和血糖追踪页面。
        view.findViewById<View>(R.id.btn_measure_heart).setOnClickListener {
            startActivity(Intent(requireContext(), HeartRateMeasureActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_heart_history).setOnClickListener {
            startActivity(Intent(requireContext(), HeartRateHistoryActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_go_bp).setOnClickListener {
            startActivity(Intent(requireContext(), HomeBloodPressureTrackerActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_go_bg).setOnClickListener {
            startActivity(Intent(requireContext(), HomeBloodSugarTrackerActivity::class.java))
        }

        val maxDebugFab = view.findViewById<FloatingActionButton>(R.id.fab_max_debug)
        val isDebuggable = (requireContext().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebuggable) {
            maxDebugFab.visibility = View.VISIBLE
            maxDebugFab.setOnClickListener {
                // 调试页展示统一走 AdManager，业务层不直接依赖 MAX SDK。
                AdManager.showMediationDebugger(requireContext())
            }
        } else {
            maxDebugFab.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        refreshLatestRecords()
        startCardAnimations()
    }

    override fun onPause() {
        super.onPause()
        heartAnimView?.clearAnimation()
    }

    private fun refreshLatestRecords() {
        val db = HealthRepository.get(requireContext()).db

        // 读取最近血压并按类型映射颜色，快速体现风险级别。
        val latestBp = db.getLatestBloodPressure()
        if (latestBp == null) {
            bpValueView?.text = "--/-- ${getString(R.string.mmhg)}"
            bpValueView?.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        } else {
            bpValueView?.text = "${latestBp.systolic}/${latestBp.diastolic} ${getString(R.string.mmhg)}"
            val bpColor = when (latestBp.type) {
                BloodPressureType.LOW -> R.color.type_low
                BloodPressureType.IDEAL, BloodPressureType.NORMAL -> R.color.type_normal
                BloodPressureType.NORMAL_HIGH -> R.color.type_high
                BloodPressureType.HYPERTENSION -> R.color.type_hyper
            }
            bpValueView?.setTextColor(ContextCompat.getColor(requireContext(), bpColor))
        }

        // 读取最近血糖并按类型映射颜色。
        val latestBg = db.getLatestBloodSugar()
        if (latestBg == null) {
            bgValueView?.text = "-- ${getString(R.string.mmol_l)}"
            bgValueView?.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        } else {
            bgValueView?.text = String.format("%.1f %s", latestBg.valueMmolL, getString(R.string.mmol_l))
            val bgColor = when (latestBg.type) {
                BloodSugarType.HYPO -> R.color.type_low
                BloodSugarType.NORMAL -> R.color.type_normal
                BloodSugarType.ELEVATED -> R.color.type_high
                BloodSugarType.HYPER -> R.color.type_hyper
            }
            bgValueView?.setTextColor(ContextCompat.getColor(requireContext(), bgColor))
        }

        // 心率区域只展示最近一次值，作为首页摘要信息。
        val latestHr = db.getLatestHeartRate()
        hrLatestView?.text = if (latestHr == null) {
            "${getString(R.string.latest_record)}: -- ${getString(R.string.bpm)}"
        } else {
            "${getString(R.string.latest_record)}: ${latestHr.bpm} ${getString(R.string.bpm)}"
        }
    }

    private fun startCardAnimations() {
        // 心形持续心跳动效，强化“可测量”感知。
        val heartAnimation = AnimationUtils.loadAnimation(requireContext(), R.anim.heart_beat)
        heartAnimView?.startAnimation(heartAnimation)
    }
}
