package com.ababilx.guard.ui

import android.app.Activity
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.ababilx.guard.R

/** Shared building blocks so every page uses the same titles, cards, gaps and bar rows. */
class PageKit(private val activity: Activity) {

    fun dp(v: Int) = Widgets.dp(activity, v)

    fun gapAbove(v: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        .apply { topMargin = dp(v) }

    fun text(value: String, size: Float, color: Int) = TextView(activity).apply {
        text = value
        textSize = size
        setTextColor(activity.getColor(color))
    }

    /** Big page title in Space Grotesk. */
    fun title(value: String) = text(value, 26f, R.color.ink).apply {
        typeface = activity.resources.getFont(R.font.space_grotesk)
        fontVariationSettings = "'wght' 600"
    }

    fun heading(value: String) = text(value, 16f, R.color.ink).apply {
        typeface = activity.resources.getFont(R.font.space_grotesk)
        fontVariationSettings = "'wght' 600"
    }

    /** Small mint "ABABILX GUARD" line above a page title. */
    fun brand() = text("ABABILX GUARD", 12f, R.color.accent).apply {
        typeface = activity.resources.getFont(R.font.space_grotesk)
        letterSpacing = 0.2f
    }

    /** A rounded card; space only between its children. */
    fun card(vararg children: View) = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.card)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        children.forEachIndexed { i, child -> addView(child, if (i == 0) child.layoutParams ?: gapAbove(0) else (child.layoutParams as? LinearLayout.LayoutParams)?.apply { topMargin = dp(12) } ?: gapAbove(12)) }
    }

    /** icon (or app icon) · name · bar · number. */
    fun barRow(icon: Int, appPkg: String?, label: String, value: Int, max: Int, alert: Boolean = false, valueText: String = "%,d".format(value)) =
        LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
            addView(ImageView(activity).apply {
                val appIcon = appPkg?.let { runCatching { activity.packageManager.getApplicationIcon(it) }.getOrNull() }
                if (appIcon != null) setImageDrawable(appIcon) else {
                    setImageResource(if (icon != 0) icon else R.drawable.nav_apps)
                    imageTintList = ColorStateList.valueOf(activity.getColor(R.color.ink))
                }
            }, LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginEnd = dp(12) })
            addView(LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                addView(text(label, 14f, R.color.ink).apply { maxLines = 1 })
                addView(ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
                    this.max = max.coerceAtLeast(1)
                    progress = value
                    progressTintList = ColorStateList.valueOf(activity.getColor(if (alert) R.color.pink else R.color.accent))
                    progressBackgroundTintList = ColorStateList.valueOf(activity.getColor(R.color.line))
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)).apply { topMargin = dp(4) })
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(text(valueText, 13f, R.color.ink_soft).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(dp(64), ViewGroup.LayoutParams.WRAP_CONTENT))
        }
}
