package com.wilddream.wordwhisper.app.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.wilddream.wordwhisper.app.R
import kotlin.math.abs
import kotlin.math.roundToInt

class CenterScalePickerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : RecyclerView(context, attrs) {

    private val itemHeight = dp(48f).toInt()
    private val maxTextSp = 28f
    private val minScale = 0.5f
    private val maxTextColor = context.getColor(R.color.text_primary)
    private val minTextColor = 0xFFB8B8B8.toInt()
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x66C9A8FF
        strokeWidth = dp(0.5f)
    }

    private var minValue = 0
    private var maxValue = 100
    private var values: List<Int> = (minValue..maxValue).toList()
    private var currentValue = minValue
    private var valueFormatter: (Int) -> String = { it.toString() }
    private var valueChangedListener: ((Int) -> Unit)? = null
    private val snapHelper = LinearSnapHelper()
    private val wheelAdapter = WheelAdapter()

    init {
        layoutManager = LinearLayoutManager(context, VERTICAL, false)
        adapter = wheelAdapter
        clipToPadding = false
        overScrollMode = OVER_SCROLL_NEVER
        setHasFixedSize(true)
        snapHelper.attachToRecyclerView(this)

        addOnScrollListener(object : OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                updateChildScale()
                invalidate()
            }

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == SCROLL_STATE_IDLE) {
                    val lm = layoutManager as LinearLayoutManager
                    val snapView = snapHelper.findSnapView(lm) ?: return
                    val pos = lm.getPosition(snapView).coerceIn(0, values.lastIndex)
                    val newValue = values[pos]
                    if (newValue != currentValue) {
                        currentValue = newValue
                        valueChangedListener?.invoke(newValue)
                    }
                    updateChildScale()
                }
            }
        })
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val pad = ((h - itemHeight) / 2).coerceAtLeast(0)
        setPadding(paddingLeft, pad, paddingRight, pad)
        post {
            scrollToValue(currentValue, false)
            snapToCenterIfNeeded()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val centerY = height / 2f
        val half = itemHeight / 2f
        canvas.drawLine(0f, centerY - half, width.toFloat(), centerY - half, dividerPaint)
        canvas.drawLine(0f, centerY + half, width.toFloat(), centerY + half, dividerPaint)
    }

    fun setRange(min: Int, max: Int) {
        if (min == minValue && max == maxValue) return
        val oldValue = currentValue
        minValue = min
        maxValue = max
        values = (minValue..maxValue).toList()
        currentValue = oldValue.coerceIn(minValue, maxValue)
        wheelAdapter.notifyDataSetChanged()
        post {
            if (currentValue != oldValue) {
                // Only recenter when current value became out-of-range.
                scrollToValue(currentValue, false)
            } else {
                // Keep current center and just redraw style; avoid visible "flash" recenter.
                updateChildScale()
                invalidate()
            }
        }
    }

    fun setValue(value: Int, smooth: Boolean = false) {
        val v = value.coerceIn(minValue, maxValue)
        if (v == currentValue) return
        currentValue = v
        scrollToValue(v, smooth)
    }

    fun getValue(): Int = currentValue

    fun setValueFormatter(formatter: (Int) -> String) {
        valueFormatter = formatter
        wheelAdapter.notifyDataSetChanged()
        post { updateChildScale() }
    }

    fun setOnValueChangedListener(listener: (Int) -> Unit) {
        valueChangedListener = listener
    }

    private fun scrollToValue(value: Int, smooth: Boolean) {
        val pos = (value - minValue).coerceIn(0, values.lastIndex)
        if (smooth) {
            smoothScrollToPosition(pos)
        } else {
            // Offset is relative to layout start (which already accounts for RecyclerView padding).
            (layoutManager as LinearLayoutManager).scrollToPositionWithOffset(pos, 0)
        }
        post {
            snapToCenterIfNeeded()
            updateChildScale()
        }
    }

    private fun snapToCenterIfNeeded() {
        val lm = layoutManager ?: return
        val snapView = snapHelper.findSnapView(lm) ?: return
        val distance = snapHelper.calculateDistanceToFinalSnap(lm, snapView) ?: return
        if (distance[0] != 0 || distance[1] != 0) {
            scrollBy(distance[0], distance[1])
        }
    }

    private fun updateChildScale() {
        val centerY = height / 2f
        val maxDistance = (height / 2f).coerceAtLeast(1f)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val tv = child.findViewById<TextView>(R.id.tv_wheel_value) ?: continue
            val childCenterY = child.y + child.height / 2f
            val distance = abs(childCenterY - centerY)
            val t = (distance / maxDistance).coerceIn(0f, 1f)
            val scale = 1f - (1f - minScale) * t
            tv.textSize = maxTextSp * scale
            tv.paint.isFakeBoldText = true
            tv.setTextColor(interpolateColor(maxTextColor, minTextColor, t))
            tv.alpha = (0.35f + (1f - t) * 0.65f).coerceIn(0.35f, 1f)
        }
    }

    private fun interpolateColor(start: Int, end: Int, t: Float): Int {
        val ratio = t.coerceIn(0f, 1f)
        val a = (Color.alpha(start) + (Color.alpha(end) - Color.alpha(start)) * ratio).roundToInt()
        val r = (Color.red(start) + (Color.red(end) - Color.red(start)) * ratio).roundToInt()
        val g = (Color.green(start) + (Color.green(end) - Color.green(start)) * ratio).roundToInt()
        val b = (Color.blue(start) + (Color.blue(end) - Color.blue(start)) * ratio).roundToInt()
        return Color.argb(a, r, g, b)
    }

    private inner class WheelAdapter : Adapter<WheelVH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WheelVH {
            val tv = TextView(parent.context).apply {
                id = R.id.tv_wheel_value
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, itemHeight)
                gravity = Gravity.CENTER
                setTextColor(context.getColor(R.color.text_primary))
                textSize = maxTextSp
                paint.isFakeBoldText = true
            }
            return WheelVH(tv)
        }

        override fun onBindViewHolder(holder: WheelVH, position: Int) {
            holder.text.text = valueFormatter(values[position])
        }

        override fun getItemCount(): Int = values.size
    }

    private class WheelVH(view: View) : ViewHolder(view) {
        val text: TextView = view as TextView
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
}
