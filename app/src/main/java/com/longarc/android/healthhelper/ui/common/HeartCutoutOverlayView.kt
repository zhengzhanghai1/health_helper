package com.wilddream.wordwhisper.app.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.wilddream.wordwhisper.app.R
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * 心形镂空遮罩：外层半透明，中心心形透明，便于观察摄像头预览内容。
 */
class HeartCutoutOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.surface_bg)
        style = Paint.Style.FILL
    }

    private val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        style = Paint.Style.FILL
    }

    private val heartPath = Path()

    init {
        // CLEAR 模式在软绘制下稳定，避免不同机型镂空失效。
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateHeartPath(w.toFloat(), h.toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val layer = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
        canvas.drawPath(heartPath, clearPaint)
        canvas.restoreToCount(layer)
    }

    private fun updateHeartPath(w: Float, h: Float) {
        heartPath.reset()
        if (w <= 0f || h <= 0f) return

        // 经典心形参数方程缩放到容器中心。
        val cx = w / 2f
        val cy = h / 2f
        val scale = (w.coerceAtMost(h)) * 0.010f
        val step = 0.02f

        var t = 0f
        var first = true
        while (t <= (Math.PI * 2f).toFloat()) {
            val x = 16f * sin(t).pow(3)
            val y = 13f * cos(t) - 5f * cos(2f * t) - 2f * cos(3f * t) - cos(4f * t)
            val px = cx + x * scale
            val py = cy - y * scale
            if (first) {
                heartPath.moveTo(px, py)
                first = false
            } else {
                heartPath.lineTo(px, py)
            }
            t += step
        }
        heartPath.close()
    }
}
