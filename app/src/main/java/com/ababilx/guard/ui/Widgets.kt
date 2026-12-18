package com.ababilx.guard.ui

import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.ababilx.guard.R

/** Small view builders shared by the screens, so every chip and card looks the same. */
object Widgets {

    fun dp(context: Context, v: Int) = (v * context.resources.displayMetrics.density).toInt()

    /** A rounded chip. Selected = mint fill, dark text. */
    fun chip(context: Context, label: String, selected: Boolean, onClick: () -> Unit) = TextView(context).apply {
        text = label
        textSize = 13f
        setPadding(dp(context, 14), dp(context, 7), dp(context, 14), dp(context, 7))
        setBackgroundResource(if (selected) R.drawable.pill_on else R.drawable.pill)
        setTextColor(context.getColor(if (selected) R.color.on_accent else R.color.ink))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { marginEnd = dp(context, 6) }
        setOnClickListener { onClick() }
    }

    /** One part of the segmented control at the top. */
    fun segment(context: Context, label: String, selected: Boolean, onClick: () -> Unit) = TextView(context).apply {
        text = label
        textSize = 13f
        gravity = Gravity.CENTER
        fontVariationSettings = if (selected) "'wght' 600" else "'wght' 400"
        setTextColor(context.getColor(if (selected) R.color.accent else R.color.ink_soft))
        if (selected) setBackgroundResource(R.drawable.segment_on) else background = null
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        setOnClickListener { onClick() }
    }

    /** A stat card: big Space Grotesk number over a small label. Coral when it is about background use. */
    fun stat(context: Context, value: String, label: String, warm: Boolean, last: Boolean = false, good: Boolean = false) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(if (warm) R.drawable.stat_alert else R.drawable.card)
        setPadding(dp(context, 12), dp(context, 12), dp(context, 8), dp(context, 12))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            .apply { if (!last) marginEnd = dp(context, 8) }
        addView(TextView(context).apply {
            text = value
            textSize = 22f
            typeface = context.resources.getFont(R.font.space_grotesk)
            fontVariationSettings = "'wght' 600"
            setTextColor(context.getColor(if (warm) R.color.pink else if (good) R.color.accent else R.color.ink))
        })
        addView(TextView(context).apply {
            text = label
            textSize = 10f
            maxLines = 1
            isAllCaps = true
            letterSpacing = 0.08f
            setTextColor(context.getColor(R.color.ink_soft))
        })
    }
}
