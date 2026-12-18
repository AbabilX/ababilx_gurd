package com.ababilx.guard.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import com.ababilx.guard.R

/**
 * 24 rounded bars: background uses per hour today. The current hour is coral, others mint,
 * empty hours a faint stub. Hour marks (00 06 12 18 23) run underneath. Colours follow the theme.
 */
class HourChart(context: Context) : View(context) {

    private var hours = IntArray(24)
    private var nowHour = 0
    private val bar = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 10 * resources.displayMetrics.scaledDensity
        color = context.getColor(R.color.ink_soft)
        typeface = context.resources.getFont(R.font.inter)
    }
    private val labelSpace = text.textSize * 1.8f

    fun show(perHour: IntArray, currentHour: Int) {
        hours = perHour.copyOf()
        nowHour = currentHour
        contentDescription = "Background uses by hour today, ${perHour.sum()} in total"
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val chartH = height - labelSpace
        val slot = width / 24f
        val gap = slot * 0.28f
        val radius = (slot - gap) / 2
        val max = (hours.maxOrNull() ?: 0).coerceAtLeast(1)
        hours.forEachIndexed { hour, value ->
            val h = if (value == 0) radius * 2 else (chartH * value / max).coerceAtLeast(radius * 2)
            bar.color = context.getColor(
                when {
                    value == 0 -> R.color.line
                    hour == nowHour -> R.color.pink
                    else -> R.color.accent
                },
            )
            val left = hour * slot + gap / 2
            canvas.drawRoundRect(RectF(left, chartH - h, left + slot - gap, chartH), radius, radius, bar)
        }
        for (mark in listOf(0, 6, 12, 18, 23)) {
            val label = "%02d".format(mark)
            val x = (mark * slot + slot / 2 - text.measureText(label) / 2).coerceIn(0f, width - text.measureText(label))
            canvas.drawText(label, x, height - text.descent(), text)
        }
    }
}
