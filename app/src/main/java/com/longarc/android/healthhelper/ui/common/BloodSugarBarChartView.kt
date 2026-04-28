package com.wilddream.wordwhisper.app.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.model.BloodSugarRecord
import com.wilddream.wordwhisper.app.model.BloodSugarType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class BloodSugarBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFB0B0B0.toInt()
        strokeWidth = dp(1f)
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val xLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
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
    private var points: List<BloodSugarRecord> = emptyList()

    fun setRecords(records: List<BloodSugarRecord>) {
        points = records
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val left = paddingLeft + dp(38f)
        val right = width - paddingRight.toFloat()
        val top = paddingTop + dp(18f)
        val bottom = height - paddingBottom - dp(22f)
        if (right <= left || bottom <= top) return

        canvas.drawLine(left, bottom, right, bottom, axisPaint)
        canvas.drawLine(left, top, left, bottom, axisPaint)

        if (points.isEmpty()) {
            canvas.drawText(context.getString(R.string.no_data), width / 2f, (top + bottom) / 2f, emptyPaint)
            return
        }

        val maxValue = points.maxOf { it.valueMmolL }
        val yMax = max(8.0, kotlin.math.ceil(maxValue + 0.5))
        val yMin = 0.0
        val yRange = max(0.1, yMax - yMin)
        drawYLabels(canvas, left, top, bottom, yMin, yMax)

        val count = points.size
        val slotWidth = (right - left) / count
        val barWidth = min(dp(16f), slotWidth * 0.62f)

        points.forEachIndexed { index, item ->
            val cx = left + slotWidth * index + slotWidth / 2f
            val yTop = valueToY(item.valueMmolL, yMin, yRange, top, bottom)
            barPaint.color = colorForType(item.type)
            canvas.drawRect(RectF(cx - barWidth / 2f, yTop, cx + barWidth / 2f, bottom), barPaint)
            val valueText = String.format(Locale.getDefault(), "%.1f", item.valueMmolL)
            val valueY = (yTop - dp(5f)).coerceAtLeast(top - dp(4f))
            canvas.drawText(valueText, cx, valueY, valuePaint)
            canvas.drawText(xLabelFormat.format(Date(item.measuredAt)), cx, height - dp(6f), xLabelPaint)
        }
    }

    private fun drawYLabels(canvas: Canvas, axisLeft: Float, top: Float, bottom: Float, yMin: Double, yMax: Double) {
        val steps = 4
        val fm = yLabelPaint.fontMetrics
        val baseAdjust = -(fm.ascent + fm.descent) / 2f
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val value = yMin + (yMax - yMin) * t
            val y = valueToY(value, yMin, yMax - yMin, top, bottom)
            val baseline = y + baseAdjust
            val textTop = baseline + fm.top
            if (textTop >= top) {
                canvas.drawLine(axisLeft - dp(4f), y, axisLeft, y, axisPaint)
                canvas.drawText(String.format(Locale.getDefault(), "%.1f", value), axisLeft - dp(6f), baseline, yLabelPaint)
            }
        }
    }

    private fun valueToY(value: Double, yMin: Double, yRange: Double, top: Float, bottom: Float): Float {
        val ratio = (((value - yMin) / yRange).toFloat()).coerceIn(0f, 1f)
        return bottom - ratio * (bottom - top)
    }

    private fun colorForType(type: BloodSugarType): Int {
        return when (type) {
            BloodSugarType.HYPO -> context.getColor(R.color.type_low)
            BloodSugarType.NORMAL -> context.getColor(R.color.type_normal)
            BloodSugarType.ELEVATED -> context.getColor(R.color.type_high)
            BloodSugarType.HYPER -> context.getColor(R.color.type_hyper)
        }
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun sp(v: Float): Float = v * resources.displayMetrics.scaledDensity
}
