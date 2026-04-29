package com.wilddream.wordwhisper.app.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.model.BloodPressureRecord
import com.wilddream.wordwhisper.app.model.BloodPressureType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class BloodPressureRangeChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFB0B0B0.toInt()
        strokeWidth = dp(1f)
    }
    private val xAxisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x338C8C8C
        strokeWidth = dp(1f)
    }
    private val yGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x338C8C8C
        strokeWidth = dp(1f)
        pathEffect = DashPathEffect(floatArrayOf(dp(5f), dp(5f)), 0f)
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.type_normal)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.text_secondary)
        textSize = sp(11f)
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.text_primary)
        textSize = sp(10f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val yLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.text_secondary)
        textSize = sp(10f)
        textAlign = Paint.Align.RIGHT
    }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.text_secondary)
        textSize = sp(14f)
        textAlign = Paint.Align.CENTER
    }

    private val xLabelFormat = SimpleDateFormat("MM-dd", Locale.getDefault())
    private var points: List<BloodPressureRecord> = emptyList()

    fun setRecords(records: List<BloodPressureRecord>) {
        points = records
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val left = paddingLeft + dp(40f)
        val right = width - paddingRight.toFloat()
        val top = paddingTop + dp(18f)
        val bottom = height - paddingBottom - dp(22f)

        if (right <= left || bottom <= top) return

        canvas.drawLine(left, bottom, right, bottom, xAxisPaint)

        if (points.isEmpty()) {
            canvas.drawText(
                context.getString(R.string.no_data),
                width / 2f,
                (top + bottom) / 2f,
                emptyPaint
            )
            return
        }

        val maxSys = points.maxOf { it.systolic }
        val minDia = points.minOf { it.diastolic }
        val yMin = min(50, (minDia / 10) * 10)
        val yMax = max(200, ((maxSys + 9) / 10) * 10)
        val yRange = max(1, yMax - yMin).toFloat()
        drawYLabels(canvas, left, right, top, bottom, yMin, yMax)

        val count = points.size
        val slotWidth = (right - left) / count
        val barWidth = min(dp(18f), slotWidth * 0.6f)

        points.forEachIndexed { index, item ->
            val cx = left + slotWidth * index + slotWidth / 2f
            val yTop = valueToY(item.systolic, yMin, yRange, top, bottom)
            val yBottom = valueToY(item.diastolic, yMin, yRange, top, bottom)
            barPaint.color = colorForType(item.type)
            canvas.drawRoundRect(
                RectF(cx - barWidth / 2f, yTop, cx + barWidth / 2f, yBottom),
                dp(6f),
                dp(6f),
                barPaint
            )
            val systolicY = (yTop - dp(5f)).coerceAtLeast(top - dp(4f))
            val diastolicY = (yBottom + dp(13f)).coerceAtMost(bottom - dp(3f))
            canvas.drawText(item.systolic.toString(), cx, systolicY, valuePaint)
            canvas.drawText(item.diastolic.toString(), cx, diastolicY, valuePaint)
            canvas.drawText(xLabelFormat.format(Date(item.measuredAt)), cx, height - dp(6f), textPaint)
        }
    }

    private fun colorForType(type: BloodPressureType): Int {
        return when (type) {
            BloodPressureType.LOW -> context.getColor(R.color.type_low)
            BloodPressureType.IDEAL -> context.getColor(R.color.type_ideal)
            BloodPressureType.NORMAL -> context.getColor(R.color.type_normal)
            BloodPressureType.NORMAL_HIGH -> context.getColor(R.color.type_high)
            BloodPressureType.HYPERTENSION -> context.getColor(R.color.type_hyper)
        }
    }

    private fun drawYLabels(
        canvas: Canvas,
        axisLeft: Float,
        chartRight: Float,
        top: Float,
        bottom: Float,
        yMin: Int,
        yMax: Int
    ) {
        val range = (yMax - yMin).coerceAtLeast(10)
        val approxStep = (range / 4f)
        val valueStep = ((kotlin.math.ceil(approxStep / 10f).toInt()).coerceAtLeast(1)) * 10
        val fm = yLabelPaint.fontMetrics
        val baseAdjust = -(fm.ascent + fm.descent) / 2f

        var value = yMin
        while (value <= yMax) {
            val y = valueToY(value, yMin, range.toFloat(), top, bottom)
            val baseline = y + baseAdjust
            val textTop = baseline + fm.top
            if (textTop >= top) {
                // 底部已经有 X 轴实线，最底部刻度不再叠加虚线。
                if (y < bottom - dp(1f)) {
                    // Y 轴刻度用淡色虚线横向贯穿图表，提升读数参考但不抢柱状图视觉重点。
                    canvas.drawLine(axisLeft, y, chartRight, y, yGridPaint)
                }
                canvas.drawText(value.toString(), axisLeft - dp(6f), baseline, yLabelPaint)
            }
            value += valueStep
        }
    }

    private fun valueToY(value: Int, yMin: Int, yRange: Float, top: Float, bottom: Float): Float {
        val ratio = ((value - yMin) / yRange).coerceIn(0f, 1f)
        return bottom - ratio * (bottom - top)
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun sp(v: Float): Float = v * resources.displayMetrics.scaledDensity
}
