package com.ababilx.guard.notify

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/** Draws 24 bars (background uses per hour). The current hour is coral, the rest mint. */
object DashGraph {

    private const val MINT = 0xFF19B98B.toInt()
    private const val CORAL = 0xFFFF6B6B.toInt()
    private const val EMPTY = 0x3319B98B

    fun draw(hours: IntArray, currentHour: Int, widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val max = (hours.maxOrNull() ?: 0).coerceAtLeast(1)
        val slot = widthPx / 24f
        val gap = slot * 0.25f
        val radius = (slot - gap) / 2
        hours.forEachIndexed { hour, value ->
            // Empty hours still get a small stub, so the day's shape is always visible.
            val h = if (value == 0) radius * 2 else (heightPx * value / max.toFloat()).coerceAtLeast(radius * 2)
            paint.color = when {
                value == 0 -> EMPTY
                hour == currentHour -> CORAL
                else -> MINT
            }
            val left = hour * slot + gap / 2
            canvas.drawRoundRect(RectF(left, heightPx - h, left + slot - gap, heightPx.toFloat()), radius, radius, paint)
        }
        return bitmap
    }
}
