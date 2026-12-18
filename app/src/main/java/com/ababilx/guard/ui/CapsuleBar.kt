package com.ababilx.guard.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.ababilx.guard.R
import kotlin.math.roundToInt

/** One tab: line icon + name. */
data class NavTab(val icon: Int, val label: String)

/**
 * Floating capsule like the AbabilX app's: 64dp tall, 84dp per tab, every tab shows its
 * icon and name, and a soft highlight slides behind the chosen tab as the pages move.
 */
class CapsuleBar(context: Context, private val tabs: List<NavTab>, onTap: (Int) -> Unit) : FrameLayout(context) {

    private val slot = dp(TAB_WIDTH)
    private val indicator = View(context).apply { setBackgroundResource(R.drawable.nav_indicator) }
    private val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private var selected = -1

    init {
        setBackgroundResource(R.drawable.capsule)
        // A clean border instead of a shadow: some phones draw elevation shadows as a
        // rectangle behind a fully rounded shape.
        clipToOutline = true
        addView(indicator, LayoutParams(slot - 2 * dp(GAP), dp(HEIGHT) - 2 * dp(GAP)).apply { topMargin = dp(GAP); leftMargin = dp(GAP) })
        addView(row, LayoutParams(slot * tabs.size, dp(HEIGHT)))
        tabs.forEachIndexed { i, tab -> row.addView(tabView(tab) { onTap(i) }, LinearLayout.LayoutParams(slot, dp(HEIGHT))) }
        layoutParams = LayoutParams(slot * tabs.size, dp(HEIGHT))
        setPosition(0f)
    }

    /** [position] is the page under the screen, with fractions while swiping (1.5 = halfway). */
    fun setPosition(position: Float) {
        val p = position.coerceIn(0f, (tabs.size - 1).toFloat())
        indicator.translationX = p * slot
        val nearest = p.roundToInt()
        if (nearest == selected) return
        selected = nearest
        for (i in tabs.indices) {
            val on = i == nearest
            val tab = row.getChildAt(i) as LinearLayout
            val color = ColorStateList.valueOf(context.getColor(if (on) R.color.ink else R.color.ink_soft))
            (tab.getChildAt(0) as ImageView).imageTintList = color
            (tab.getChildAt(1) as TextView).apply {
                setTextColor(color)
                fontVariationSettings = if (on) "'wght' 700" else "'wght' 500"
            }
            tab.isSelected = on
        }
    }

    private fun tabView(tab: NavTab, onClick: () -> Unit) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        contentDescription = tab.label
        setOnClickListener { onClick() }
        addView(ImageView(context).apply { setImageResource(tab.icon) }, LinearLayout.LayoutParams(dp(22), dp(22)))
        addView(TextView(context).apply {
            text = tab.label
            textSize = 11f
            maxLines = 1
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) })
    }

    private fun dp(v: Int) = Widgets.dp(context, v)

    private companion object {
        const val HEIGHT = 64
        const val TAB_WIDTH = 84
        const val GAP = 6
    }
}
