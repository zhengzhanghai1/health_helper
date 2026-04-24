package com.wilddream.wordwhisper.app.ui.bg

import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxError
import com.applovin.mediation.nativeAds.MaxNativeAdView
import com.applovin.mediation.nativeAds.MaxNativeAdViewBinder
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.ad.AdManager
import com.wilddream.wordwhisper.app.ad.format.NativeAdController
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.model.BloodSugarState
import com.wilddream.wordwhisper.app.model.BloodSugarType
import com.wilddream.wordwhisper.app.ui.common.CenterScalePickerView
import com.wilddream.wordwhisper.app.ui.common.BloodSugarRangeTrackView
import com.wilddream.wordwhisper.app.ui.common.UiTextMapper
import com.wilddream.wordwhisper.app.util.DateTimeUtils
import com.wilddream.wordwhisper.app.util.HealthRules
import java.util.Calendar

// 页面：添加血糖记录页
class AddBloodSugarActivity : AppCompatActivity() {
    private var selectedTime = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_blood_sugar)
        com.wilddream.wordwhisper.app.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.new_record)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val spinner = findViewById<Spinner>(R.id.sp_bg_state)
        val seek = findViewById<SeekBar>(R.id.seek_bg)
        val tvValue = findViewById<TextView>(R.id.tv_bg_value)
        val tvType = findViewById<TextView>(R.id.tv_bg_type)
        val tvTime = findViewById<TextView>(R.id.tv_bg_time_value)
        val trackView = findViewById<BloodSugarRangeTrackView>(R.id.view_bg_range_track)

        // 下拉状态只提供可录入状态，不包含“ALL”筛选项。
        val states = BloodSugarState.entries.filter { it != BloodSugarState.ALL }
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            states.map { UiTextMapper.bgStateText(this, it) }
        )
        tvTime.text = DateTimeUtils.formatDateTime(selectedTime)
        findViewById<android.view.View>(R.id.layout_bg_time_select).setOnClickListener {
            showTimePickerDialog(tvTime)
        }

        fun valueFromSeek() = seek.progress / 10.0 + 2.0
        fun thresholdsForState(state: BloodSugarState): Pair<Double, Double> {
            // 不同测量状态使用不同阈值区间，按国际常见区间分类。
            return when (state) {
                BloodSugarState.DURING_FASTING,
                BloodSugarState.BEFORE_EATING -> 5.5 to 6.9

                BloodSugarState.AFTER_EATING_1H -> 7.8 to 10.9
                BloodSugarState.AFTER_EATING_2H -> 7.8 to 11.0

                BloodSugarState.DEFAULT,
                BloodSugarState.BEFORE_BEDTIME,
                BloodSugarState.BEFORE_WORKOUT,
                BloodSugarState.AFTER_WORKOUT,
                BloodSugarState.ALL -> 7.8 to 11.0
            }
        }

        fun refresh() {
            // 每次滑动或切状态时，实时刷新数值、类型和区间色带。
            val value = valueFromSeek()
            val state = states[spinner.selectedItemPosition]
            val type = HealthRules.classifyBloodSugar(value, state)
            val (normalMax, elevatedMax) = thresholdsForState(state)
            trackView.setThresholds(normalMax, elevatedMax)
            val numberPart = String.format("%.1f", value)
            val unitPart = getString(R.string.mmol_l)
            val full = "$numberPart $unitPart"
            tvValue.text = SpannableString(full).apply {
                setSpan(
                    RelativeSizeSpan(0.52f),
                    full.length - unitPart.length,
                    full.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            tvType.text = UiTextMapper.bgTypeText(this, type)
            tvType.setTextColor(colorForType(type))
        }

        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                refresh()
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = refresh()
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
        refresh()

        findViewById<Button>(R.id.btn_save_bg).setOnClickListener {
            // 保存后跳转详情，直接查看该条记录完整信息。
            val id = HealthRepository.get(this).db.addBloodSugar(
                valueMmolL = valueFromSeek(),
                state = states[spinner.selectedItemPosition],
                measuredAt = selectedTime
            )
            Toast.makeText(this, R.string.record_saved, Toast.LENGTH_SHORT).show()
            startActivity(android.content.Intent(this, BloodSugarDetailActivity::class.java).apply {
                putExtra(BloodSugarDetailActivity.EXTRA_BG_ID, id)
            })
            finish()
        }

        // 业务逻辑：血糖录入页底部展示 Native 广告位。
        val nativeSlot = findViewById<View>(R.id.layout_max_native_ad_slot).apply {
            visibility = View.GONE
        }
        val nativeContainer = findViewById<FrameLayout>(R.id.fl_max_native_ad_container)
        val nativeBinder = MaxNativeAdViewBinder.Builder(R.layout.view_max_native_ad)
            .setTitleTextViewId(R.id.tv_max_native_title)
            .setBodyTextViewId(R.id.tv_max_native_body)
            .setIconImageViewId(R.id.iv_max_native_icon)
            .setCallToActionButtonId(R.id.btn_max_native_cta)
            .setMediaContentViewGroupId(R.id.fl_max_native_media)
            .build()
        AdManager.native(
            activity = this,
            container = nativeContainer,
            binder = nativeBinder,
            autoLoad = true,
            callback = object : NativeAdController.Callback {
                override fun onNativeAdLoaded(nativeAdView: MaxNativeAdView?, ad: MaxAd) {
                    // 仅在原生广告真实返回后显示广告区域。
                    nativeSlot.visibility = View.VISIBLE
                }

                override fun onNativeAdLoadFailed(adUnitId: String, error: MaxError) {
                    nativeSlot.visibility = View.GONE
                }
            }
        )
    }

    private fun showTimePickerDialog(tvTime: TextView) {
        // 复用统一时间滚轮弹窗，保证血压/血糖录入体验一致。
        val content = LayoutInflater.from(this).inflate(R.layout.dialog_bp_time_picker, null)
        val npYear = content.findViewById<CenterScalePickerView>(R.id.np_dialog_bp_year)
        val npMonth = content.findViewById<CenterScalePickerView>(R.id.np_dialog_bp_month)
        val npDay = content.findViewById<CenterScalePickerView>(R.id.np_dialog_bp_day)
        val npHour = content.findViewById<CenterScalePickerView>(R.id.np_dialog_bp_hour)
        val npMinute = content.findViewById<CenterScalePickerView>(R.id.np_dialog_bp_minute)
        val preview = content.findViewById<TextView>(R.id.tv_dialog_bp_time_preview)

        var dialogSelectedTime = selectedTime
        bindInlineDatePicker(npYear, npMonth, npDay, npHour, npMinute) {
            dialogSelectedTime = it
            preview.text = DateTimeUtils.formatDateTime(it)
        }
        preview.text = DateTimeUtils.formatDateTime(dialogSelectedTime)

        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.date_time))
            .setView(content)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                selectedTime = dialogSelectedTime
                tvTime.text = DateTimeUtils.formatDateTime(selectedTime)
            }
            .create()

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_round)
            dialog.window?.attributes = dialog.window?.attributes?.apply {
                windowAnimations = R.style.DialogAnimationSoft
            }
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.textSize = 18f
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.textSize = 18f
        }
        dialog.show()
    }

    private fun bindInlineDatePicker(
        npYear: CenterScalePickerView,
        npMonth: CenterScalePickerView,
        npDay: CenterScalePickerView,
        npHour: CenterScalePickerView,
        npMinute: CenterScalePickerView,
        onTimeChanged: (Long) -> Unit
    ) {
        // 初始化滚轮到“当前选择时间”，避免用户再次手动对齐。
        val c = Calendar.getInstance().apply { timeInMillis = selectedTime }
        var updating = false
        var dayMax = c.getActualMaximum(Calendar.DAY_OF_MONTH)

        npYear.setRange(2020, 2099)
        npYear.setValue(c.get(Calendar.YEAR))
        npMonth.setRange(1, 12)
        npMonth.setValue(c.get(Calendar.MONTH) + 1)
        npHour.setRange(0, 23)
        npHour.setValue(c.get(Calendar.HOUR_OF_DAY))
        npMinute.setRange(0, 59)
        npMinute.setValue(c.get(Calendar.MINUTE))

        fun updateDayRangeIfNeeded() {
            // 月份或年份变化时，同步修正“日”列的可选范围。
            val maxDay = Calendar.getInstance().apply {
                set(npYear.getValue(), npMonth.getValue() - 1, 1)
            }.getActualMaximum(Calendar.DAY_OF_MONTH)
            if (maxDay == dayMax) return
            dayMax = maxDay
            val oldDay = npDay.getValue()
            npDay.setRange(1, maxDay)
            npDay.setValue(oldDay.coerceAtMost(maxDay))
        }

        fun syncTime(ensureDayRange: Boolean) {
            if (updating) return
            updating = true
            if (ensureDayRange) updateDayRangeIfNeeded()
            c.set(npYear.getValue(), npMonth.getValue() - 1, npDay.getValue(), npHour.getValue(), npMinute.getValue(), 0)
            c.set(Calendar.MILLISECOND, 0)
            onTimeChanged(c.timeInMillis)
            updating = false
        }

        npDay.setRange(1, dayMax)
        npDay.setValue(c.get(Calendar.DAY_OF_MONTH))

        npYear.setOnValueChangedListener { syncTime(true) }
        npMonth.setOnValueChangedListener { syncTime(true) }
        npDay.setOnValueChangedListener { syncTime(false) }
        npHour.setOnValueChangedListener { syncTime(false) }
        npMinute.setOnValueChangedListener { syncTime(false) }
        syncTime(true)
    }

    private fun colorForType(type: BloodSugarType): Int {
        return when (type) {
            BloodSugarType.HYPO -> getColor(R.color.type_low)
            BloodSugarType.NORMAL -> getColor(R.color.type_normal)
            BloodSugarType.ELEVATED -> getColor(R.color.type_high)
            BloodSugarType.HYPER -> getColor(R.color.type_hyper)
        }
    }

}
