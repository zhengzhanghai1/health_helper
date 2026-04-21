package com.longarc.android.healthhelper.ui.common

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.longarc.android.healthhelper.R

object StatsBarRenderer {
    fun renderBars(
        context: Context,
        container: LinearLayout,
        rows: List<Triple<String, Int, Int>>,
        barBackgroundRes: Int
    ) {
        container.removeAllViews()
        val max = rows.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
        rows.forEach { (label, count, colorRes) ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 4, 0, 4)
            }
            val text = TextView(context).apply {
                text = "$label: $count"
                textSize = 14f
            }
            val barWrap = LinearLayout(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    20
                )
                setBackgroundResource(barBackgroundRes)
            }
            val bar = View(context).apply {
                setBackgroundColor(context.getColor(colorRes))
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    count.toFloat() / max
                )
            }
            barWrap.addView(bar)
            row.addView(text)
            row.addView(barWrap)
            container.addView(row)
        }
    }
}
