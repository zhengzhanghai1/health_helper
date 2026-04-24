package com.longarc.android.healthhelper.ui.tracker

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.datepicker.MaterialDatePicker
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.bp.AddBloodPressureActivity
import com.longarc.android.healthhelper.ui.bp.BloodPressureHistoryActivity
import com.longarc.android.healthhelper.ui.common.BloodPressureRangeChartView
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.ui.reminder.ReminderListActivity
import com.longarc.android.healthhelper.util.HealthRules
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

class BloodPressureTrackerFragment : Fragment() {
    // 摘要区四种模式：最近一次、最高、最低、均值。
    private enum class SummaryMode { LATEST, HIGHEST, LOWEST, AVERAGE }

    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val summaryModes = listOf(
        SummaryMode.LATEST,
        SummaryMode.HIGHEST,
        SummaryMode.LOWEST,
        SummaryMode.AVERAGE
    )
    private var summaryModeIndex = 0
    private val startCal: Calendar = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_MONTH, -6)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    private val endCal: Calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_bp_tracker, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        bindRangeSelector(view)
        bindSummaryModeSwitcher(view)

        view.findViewById<View>(R.id.btn_bp_add).setOnClickListener {
            startActivity(Intent(requireContext(), AddBloodPressureActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bp_history).setOnClickListener {
            startActivity(Intent(requireContext(), BloodPressureHistoryActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bp_reminder).setOnClickListener {
            startActivity(Intent(requireContext(), ReminderListActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        view?.let { refreshRangeBoundContent(it) }
    }

    private fun bindRangeSelector(view: View) {
        val btnRange = view.findViewById<Button>(R.id.btn_bp_date_range)
        btnRange.setOnClickListener { showDateRangePicker(view) }
        refreshRangeBoundContent(view)
    }

    private fun bindSummaryModeSwitcher(view: View) {
        view.findViewById<View>(R.id.btn_bp_mode_prev).setOnClickListener {
            summaryModeIndex = (summaryModeIndex - 1 + summaryModes.size) % summaryModes.size
            refreshRangeBoundContent(view)
        }
        view.findViewById<View>(R.id.btn_bp_mode_next).setOnClickListener {
            summaryModeIndex = (summaryModeIndex + 1) % summaryModes.size
            refreshRangeBoundContent(view)
        }
    }

    private fun refreshRangeDateText(view: View) {
        val btnRange = view.findViewById<Button>(R.id.btn_bp_date_range)
        btnRange.text =
            "${dayFormat.format(startCal.time)} - ${dayFormat.format(endCal.time)}"
    }

    private fun refreshRangeBoundContent(view: View) {
        ensureRangeValid()
        refreshRangeDateText(view)

        // 页面所有展示都受当前时间范围约束。
        val rangeRecords = getRangeRecords()
        renderSummary(view, rangeRecords)

        val chart = view.findViewById<BloodPressureRangeChartView>(R.id.view_bp_range_chart)
        chart.setRecords(rangeRecords.sortedBy { it.measuredAt })
    }

    private fun renderSummary(view: View, rangeRecords: List<com.longarc.android.healthhelper.model.BloodPressureRecord>) {
        val mode = summaryModes[summaryModeIndex]
        val modeTitle = view.findViewById<TextView>(R.id.tv_bp_mode)
        modeTitle.text = when (mode) {
            SummaryMode.LATEST -> getString(R.string.latest_record)
            SummaryMode.HIGHEST -> getString(R.string.max)
            SummaryMode.LOWEST -> getString(R.string.min)
            SummaryMode.AVERAGE -> getString(R.string.avg)
        }

        val valueView = view.findViewById<TextView>(R.id.tv_bp_latest)
        val typeView = view.findViewById<TextView>(R.id.tv_bp_latest_type)

        if (rangeRecords.isEmpty()) {
            valueView.text = getString(R.string.no_data)
            typeView.text = ""
            return
        }

        when (mode) {
            SummaryMode.LATEST -> {
                // 最近一次：按测量时间倒序取最新。
                val record = rangeRecords.maxByOrNull { it.measuredAt }!!
                valueView.text = "${record.systolic}/${record.diastolic} ${getString(R.string.mmhg)}"
                typeView.text = UiTextMapper.bpTypeText(requireContext(), record.type)
            }
            SummaryMode.HIGHEST -> {
                // 最高：优先比较收缩压，收缩压相同再比较舒张压。
                val record = rangeRecords.maxWithOrNull(
                    compareBy<com.longarc.android.healthhelper.model.BloodPressureRecord> { it.systolic }
                        .thenBy { it.diastolic }
                )!!
                valueView.text = "${record.systolic}/${record.diastolic} ${getString(R.string.mmhg)}"
                typeView.text = UiTextMapper.bpTypeText(requireContext(), record.type)
            }
            SummaryMode.LOWEST -> {
                // 最低：优先比较收缩压，收缩压相同再比较舒张压。
                val record = rangeRecords.minWithOrNull(
                    compareBy<com.longarc.android.healthhelper.model.BloodPressureRecord> { it.systolic }
                        .thenBy { it.diastolic }
                )!!
                valueView.text = "${record.systolic}/${record.diastolic} ${getString(R.string.mmhg)}"
                typeView.text = UiTextMapper.bpTypeText(requireContext(), record.type)
            }
            SummaryMode.AVERAGE -> {
                // 均值：按区间内全部记录平均后再反推血压类型。
                val avgSystolic = rangeRecords.map { it.systolic }.average().roundToInt()
                val avgDiastolic = rangeRecords.map { it.diastolic }.average().roundToInt()
                val avgType = HealthRules.classifyBloodPressure(avgSystolic, avgDiastolic)
                valueView.text = "$avgSystolic/$avgDiastolic ${getString(R.string.mmhg)}"
                typeView.text = UiTextMapper.bpTypeText(requireContext(), avgType)
            }
        }
    }

    private fun getRangeRecords() =
        HealthRepository.get(requireContext()).db
            .getBloodPressureHistory(500)
            .filter { it.measuredAt in startCal.timeInMillis..endCal.timeInMillis }

    private fun showDateRangePicker(view: View) {
        // 业务逻辑：起始/结束日期在一个弹窗内各点一次完成选择。
        val title = SpannableString("\n${getString(R.string.choose_time_range)}").apply {
            // 让顶部留白高度变为“半行”，作为上下位置的折中方案。
            setSpan(RelativeSizeSpan(0.45f), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText(title)
            .setSelection(androidx.core.util.Pair(startCal.timeInMillis, endCal.timeInMillis))
            .setTheme(R.style.ThemeOverlay_HealthHelper_MaterialDateRangeDialog)
            .build()
        picker.addOnPositiveButtonClickListener { pair ->
            val startUtc = pair.first ?: return@addOnPositiveButtonClickListener
            val endUtc = pair.second ?: startUtc
            applyUtcDateToLocalCalendar(startUtc, startCal, false)
            applyUtcDateToLocalCalendar(endUtc, endCal, true)
            ensureRangeValid()
            refreshRangeBoundContent(view)
        }
        picker.show(parentFragmentManager, "bp_range_picker")
    }

    private fun applyUtcDateToLocalCalendar(utcMillis: Long, target: Calendar, endOfDay: Boolean) {
        // MaterialDatePicker 返回 UTC 0 点时间戳，这里映射回本地日期边界。
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
        target.set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        target.set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        target.set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        if (endOfDay) {
            target.set(Calendar.HOUR_OF_DAY, 23)
            target.set(Calendar.MINUTE, 59)
            target.set(Calendar.SECOND, 59)
            target.set(Calendar.MILLISECOND, 999)
        } else {
            target.set(Calendar.HOUR_OF_DAY, 0)
            target.set(Calendar.MINUTE, 0)
            target.set(Calendar.SECOND, 0)
            target.set(Calendar.MILLISECOND, 0)
        }
    }

    private fun ensureRangeValid() {
        if (startCal.timeInMillis > endCal.timeInMillis) {
            val temp = startCal.clone() as Calendar
            startCal.timeInMillis = endCal.timeInMillis
            endCal.timeInMillis = temp.timeInMillis
        }
    }
}
