package com.longarc.android.healthhelper.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.longarc.android.healthhelper.R

class BloodSugarRangeTrackView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val minValue = 2.0
    private val maxValue = 16.0
    private var normalMax = 7.8
    private var elevatedMax = 11.0

    private val hypoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.type_low) }
    private val normalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.type_normal) }
    private val elevatedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.type_high) }
    private val hyperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.type_hyper) }

    private val clipPath = Path()
    private val rect = RectF()

    fun setThresholds(normalUpper: Double, elevatedUpper: Double) {
        normalMax = normalUpper.coerceIn(minValue, maxValue)
        elevatedMax = elevatedUpper.coerceIn(normalMax, maxValue)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rect.set(0f, 0f, w.toFloat(), h.toFloat())
        clipPath.reset()
        val r = h / 2f
        clipPath.addRoundRect(rect, r, r, Path.Direction.CW)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        canvas.save()
        canvas.clipPath(clipPath)

        val xHypo = valueToX(3.9)
        val xNormal = valueToX(normalMax)
        val xElevated = valueToX(elevatedMax)
        val end = width.toFloat()
        val h = height.toFloat()

        canvas.drawRect(0f, 0f, xHypo, h, hypoPaint)
        canvas.drawRect(xHypo, 0f, xNormal, h, normalPaint)
        canvas.drawRect(xNormal, 0f, xElevated, h, elevatedPaint)
        canvas.drawRect(xElevated, 0f, end, h, hyperPaint)

        canvas.restore()
    }

    private fun valueToX(v: Double): Float {
        val ratio = ((v - minValue) / (maxValue - minValue)).toFloat().coerceIn(0f, 1f)
        return ratio * width
    }
}
