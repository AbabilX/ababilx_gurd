package com.ababilx.guard.ui

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full-width pages side by side. Swipe or call [goTo]; it always settles on a whole page.
 * Built on HorizontalScrollView, so up/down lists inside each page keep scrolling normally.
 */
class SwipePager(context: Context) : HorizontalScrollView(context) {

    private val strip = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private var current = 0
    private var flung = false

    /** Called while swiping with the page nearest to the middle, and when a page is reached. */
    var onPage: (Int) -> Unit = {}

    /** Exact position while moving (1.5 = halfway between pages 1 and 2), for the sliding tab highlight. */
    var onScrollPosition: (Float) -> Unit = {}

    init {
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        isFillViewport = true
        addView(strip, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT))
    }

    fun addPage(page: View) {
        strip.addView(page, LinearLayout.LayoutParams(width.coerceAtLeast(1), LinearLayout.LayoutParams.MATCH_PARENT))
    }

    fun goTo(index: Int, animate: Boolean = true) {
        current = index.coerceIn(0, (strip.childCount - 1).coerceAtLeast(0))
        if (animate) smoothScrollTo(current * width, 0) else scrollTo(current * width, 0)
        onPage(current)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        for (i in 0 until strip.childCount) strip.getChildAt(i).layoutParams.width = w
        strip.requestLayout()
        post { goTo(current, animate = false) }
    }

    /** A quick flick moves one page in its direction. */
    override fun fling(velocityX: Int) {
        flung = true
        if (abs(velocityX) < 600) return settle()
        goTo(if (velocityX > 0) current + 1 else current - 1)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        val handled = super.onTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_CANCEL) settle()
        // A slow drag ends with no fling: settle on the nearest page.
        if (ev.actionMasked == MotionEvent.ACTION_UP) post { if (!flung) settle(); flung = false }
        return handled
    }

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        if (width > 0) {
            onScrollPosition(l.toFloat() / width)
            onPage((l.toFloat() / width).roundToInt())
        }
    }

    private fun settle() = goTo((scrollX.toFloat() / width.coerceAtLeast(1)).roundToInt())
}
