package com.wilddream.wordwhisper.app.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.wilddream.wordwhisper.app.R

// 页面组件：心率检测环形进度
class RingProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f * resources.displayMetrics.density
        color = ContextCompat.getColor(context, R.color.text_secondary)
        alpha = 70
        strokeCap = Paint.Cap.ROUND
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f * resources.displayMetrics.density
        color = ContextCompat.getColor(context, R.color.primary_green_dark)
        strokeCap = Paint.Cap.ROUND
    }

    private val arcRect = RectF()
    private var progress = 0f

    fun setProgress(value: Int) {
        val safe = value.coerceIn(0, 100).toFloat()
        if (safe == progress) return
        progress = safe
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val pad = maxOf(trackPaint.strokeWidth, progressPaint.strokeWidth) / 2f + 2f
        arcRect.set(pad, pad, w - pad, h - pad)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawArc(arcRect, -90f, 360f, false, trackPaint)
        if (progress > 0f) {
            canvas.drawArc(arcRect, -90f, 360f * (progress / 100f), false, progressPaint)
        }
    }
}
