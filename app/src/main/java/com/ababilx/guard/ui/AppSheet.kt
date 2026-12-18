package com.ababilx.guard.ui

import android.app.Activity
import android.app.Dialog
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.ababilx.guard.R
import java.time.LocalDate
import java.time.ZoneId

/** Bottom sheet for one app: actions on top, then everything it used, newest first, by day. */
class AppSheet(private val activity: Activity, private val rows: Rows) {

    fun show(app: AppUsage, usedTodayMs: Long = 0) {
        val dialog = Dialog(activity)
        val actions = AppActions(activity, app.packageName)
        val body = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.sheet)
            setPadding(dp(20), dp(20), dp(20), dp(12))
        }
        body.addView(header(app))
        body.addView(LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(16), 0, dp(8))
            addView(button("Open", actions.canOpen()) { dialog.dismiss(); actions.open() })
            addView(button("Force stop", true) { dialog.dismiss(); actions.forceStop() })
            addView(button("Uninstall", actions.canUninstall(), danger = true) { dialog.dismiss(); actions.uninstall() })
        })
        val zone = ZoneId.systemDefault()
        body.addView(com.ababilx.guard.limits.LimitSection(activity, app.packageName, usedTodayMs).view.apply { setPadding(0, dp(4), 0, dp(12)) })
        val list = DayGroups.withHeaders(app.events, { it.timeMillis }, zone, LocalDate.now(zone), Row::header, rows::tracking)
        body.addView(ListView(activity).apply {
            adapter = RowAdapter().also { it.show(list) }
            divider = null
            dividerHeight = dp(8)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (activity.resources.displayMetrics.heightPixels * 0.45).toInt())
        })
        dialog.setContentView(body)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.BOTTOM)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            protectContent()
        }
        dialog.show()
    }

    private fun header(app: AppUsage) = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(ImageView(activity).apply {
            runCatching { setImageDrawable(activity.packageManager.getApplicationIcon(app.packageName)) }
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(12) }
        })
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(activity).apply {
                text = rows.labels.of(app.packageName)
                textSize = 20f
                typeface = activity.resources.getFont(R.font.space_grotesk)
                fontVariationSettings = "'wght' 600"
                setTextColor(activity.getColor(R.color.ink))
            })
            addView(TextView(activity).apply {
                text = rows.appSummary(app)
                textSize = 13f
                setTextColor(activity.getColor(R.color.ink_soft))
            })
        })
    }

    private fun button(label: String, enabled: Boolean, danger: Boolean = false, onClick: () -> Unit) = TextView(activity).apply {
        text = label
        textSize = 13f
        gravity = Gravity.CENTER
        fontVariationSettings = "'wght' 600"
        setPadding(0, dp(11), 0, dp(11))
        setBackgroundResource(R.drawable.search_box)
        setTextColor(activity.getColor(if (!enabled) R.color.line else if (danger) R.color.pink else R.color.accent))
        isEnabled = enabled
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
        setOnClickListener { onClick() }
    }

    private fun dp(v: Int) = Widgets.dp(activity, v)
}
