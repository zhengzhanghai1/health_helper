package com.wilddream.wordwhisper.app.ui.home

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.format.DateFormat
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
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
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.ad.AdManager
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.model.BloodPressureType
import com.wilddream.wordwhisper.app.model.BloodSugarType
import com.wilddream.wordwhisper.app.ui.bg.HomeBloodSugarTrackerActivity
import com.wilddream.wordwhisper.app.ui.bp.HomeBloodPressureTrackerActivity
import com.wilddream.wordwhisper.app.ui.heart.HeartRateHistoryActivity
import com.wilddream.wordwhisper.app.ui.heart.HeartRateMeasureActivity
import com.wilddream.wordwhisper.app.util.FcmManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {
    private var homeDateView: TextView? = null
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
        homeDateView = view.findViewById(R.id.tv_home_date)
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
        updateHomeDate()
        refreshLatestRecords()
        startCardAnimations()
        // 每次启动后首次进入首页触发一次本地通知。
        FcmManager.showHomeEntryNotificationOnce(requireContext())
    }

    override fun onPause() {
        super.onPause()
        heartAnimView?.clearAnimation()
    }

    private fun updateHomeDate() {
        // 首页顶部按系统语言展示“月日 + 星期”，避免 App 名称硬编码。
        val locale = Locale.getDefault()
        val pattern = DateFormat.getBestDateTimePattern(locale, "MMMdEEEE")
        homeDateView?.text = SimpleDateFormat(pattern, locale).format(Date())
    }

    private fun refreshLatestRecords() {
        val db = HealthRepository.get(requireContext()).db

        // 读取最近血压并按类型映射颜色，快速体现风险级别。
        val latestBp = db.getLatestBloodPressure()
        if (latestBp == null) {
            bpValueView?.text = formatValueWithUnit(
                valuePart = "--/--",
                unitPart = getString(R.string.mmhg),
                valueColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)
            )
        } else {
            val valueColor = when (latestBp.type) {
                BloodPressureType.LOW -> R.color.type_low
                BloodPressureType.IDEAL, BloodPressureType.NORMAL -> R.color.type_normal
                BloodPressureType.NORMAL_HIGH -> R.color.type_high
                BloodPressureType.HYPERTENSION -> R.color.type_hyper
            }
            bpValueView?.text = formatValueWithUnit(
                valuePart = "${latestBp.systolic}/${latestBp.diastolic}",
                unitPart = getString(R.string.mmhg),
                valueColor = ContextCompat.getColor(requireContext(), valueColor)
            )
        }

        // 读取最近血糖并按类型映射颜色。
        val latestBg = db.getLatestBloodSugar()
        if (latestBg == null) {
            bgValueView?.text = formatValueWithUnit(
                valuePart = "--",
                unitPart = getString(R.string.mmol_l),
                valueColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)
            )
        } else {
            val valueColor = when (latestBg.type) {
                BloodSugarType.HYPO -> R.color.type_low
                BloodSugarType.NORMAL -> R.color.type_normal
                BloodSugarType.ELEVATED -> R.color.type_high
                BloodSugarType.HYPER -> R.color.type_hyper
            }
            bgValueView?.text = formatValueWithUnit(
                valuePart = String.format("%.1f", latestBg.valueMmolL),
                unitPart = getString(R.string.mmol_l),
                valueColor = ContextCompat.getColor(requireContext(), valueColor)
            )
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

    private fun formatValueWithUnit(
        valuePart: String,
        unitPart: String,
        valueColor: Int
    ): CharSequence {
        val full = "$valuePart $unitPart"
        val unitColor = blendToWhite(valueColor, 0.42f)
        return SpannableString(full).apply {
            setSpan(ForegroundColorSpan(valueColor), 0, valuePart.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(
                ForegroundColorSpan(unitColor),
                valuePart.length + 1,
                full.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            setSpan(
                RelativeSizeSpan(0.72f),
                valuePart.length + 1,
                full.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun blendToWhite(color: Int, ratio: Float): Int {
        val clamped = ratio.coerceIn(0f, 1f)
        val r = (Color.red(color) + (255 - Color.red(color)) * clamped).toInt()
        val g = (Color.green(color) + (255 - Color.green(color)) * clamped).toInt()
        val b = (Color.blue(color) + (255 - Color.blue(color)) * clamped).toInt()
        return Color.argb(Color.alpha(color), r, g, b)
    }
}
