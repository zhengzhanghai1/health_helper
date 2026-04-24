package com.wilddream.wordwhisper.app.ui.bp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxError
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.ad.AdManager
import com.wilddream.wordwhisper.app.ad.format.MrecAdController
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.ui.common.CenterScalePickerView
import com.wilddream.wordwhisper.app.ui.common.UiTextMapper
import com.wilddream.wordwhisper.app.util.DateTimeUtils
import com.wilddream.wordwhisper.app.util.HealthRules
import java.util.Calendar

// 页面：添加血压记录页
class AddBloodPressureActivity : AppCompatActivity() {
    private var selectedTime = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_blood_pressure)
        com.wilddream.wordwhisper.app.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.new_record)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val npSys = findViewById<CenterScalePickerView>(R.id.np_systolic)
        val npDia = findViewById<CenterScalePickerView>(R.id.np_diastolic)
        val npPulse = findViewById<CenterScalePickerView>(R.id.np_pulse)
        val tvType = findViewById<TextView>(R.id.tv_bp_type)
        val tvTime = findViewById<TextView>(R.id.tv_time_value)

        npSys.setRange(70, 220)
        npSys.setValue(100)
        npDia.setRange(40, 130)
        npDia.setValue(60)
        npPulse.setRange(40, 200)
        npPulse.setValue(60)

        fun refreshType() {
            // 根据当前收缩压/舒张压实时计算类型，帮助用户边选边看结果。
            val t = HealthRules.classifyBloodPressure(npSys.getValue(), npDia.getValue())
            tvType.text = UiTextMapper.bpTypeText(this, t)
        }

        refreshType()
        tvTime.text = DateTimeUtils.formatDateTime(selectedTime)

        findViewById<android.view.View>(R.id.layout_bp_time_select).setOnClickListener {
            showTimePickerDialog(tvTime)
        }

        npSys.setOnValueChangedListener { refreshType() }
        npDia.setOnValueChangedListener { refreshType() }

        findViewById<Button>(R.id.btn_save_bp).setOnClickListener {
            // 保存后直接进入详情页，便于立刻确认本次记录。
            val id = HealthRepository.get(this).db.addBloodPressure(
                npSys.getValue(),
                npDia.getValue(),
                npPulse.getValue(),
                selectedTime
            )
            Toast.makeText(this, R.string.record_saved, Toast.LENGTH_SHORT).show()
            startActivity(android.content.Intent(this, BloodPressureDetailActivity::class.java).apply {
                putExtra(BloodPressureDetailActivity.EXTRA_BP_ID, id)
            })
            finish()
        }

        // 业务逻辑：血压录入页底部展示 MREC 广告位。
        val mrecSlot = findViewById<View>(R.id.layout_max_mrec_ad_slot).apply {
            visibility = View.GONE
        }
        val mrecContainer = findViewById<FrameLayout>(R.id.fl_max_mrec_ad_container)
        AdManager.mrec(
            activity = this,
            container = mrecContainer,
            autoLoad = true,
            callback = object : MrecAdController.Callback {
                override fun onAdReady(ad: MaxAd) {
                    // 广告加载成功后再显示卡片，避免“无广告占位”。
                    mrecSlot.visibility = View.VISIBLE
                }

                override fun onAdFailed(adUnitId: String, error: MaxError) {
                    mrecSlot.visibility = View.GONE
                }
            }
        )
    }

    private fun showTimePickerDialog(tvTime: TextView) {
        // 时间选择改为弹窗滚轮，避免与主页面滚动冲突。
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
            // 弹窗样式统一为圆角 + 柔和过渡动画。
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
        // 以当前已选时间作为滚轮初始值，保证“看到即所得”。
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
            // 月份/年份变化时动态修正当月最大天数，避免出现无效日期。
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
}
