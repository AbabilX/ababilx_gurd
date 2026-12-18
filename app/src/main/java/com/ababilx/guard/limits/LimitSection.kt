package com.ababilx.guard.limits

import android.app.Activity
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.ababilx.guard.R
import com.ababilx.guard.log.ScreenTime
import com.ababilx.guard.ui.PageKit
import com.ababilx.guard.ui.Widgets
import java.text.DateFormat
import java.util.Date

/** "Daily limit" block inside an app's sheet: what is left, and chips to set or remove the limit. */
class LimitSection(private val activity: Activity, private val pkg: String, private val usedTodayMs: Long) {

    private val ui = PageKit(activity)
    private val store = LimitStore(activity)
    private val status = ui.text("", 13f, R.color.ink_soft)
    private val chips = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }

    val view = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        addView(ui.heading("Daily limit"))
        addView(status, ui.gapAbove(2))
        addView(HorizontalScrollView(activity).apply { isHorizontalScrollBarEnabled = false; addView(chips) }, ui.gapAbove(8))
    }

    init { render() }

    private fun render() {
        val now = System.currentTimeMillis()
        val limit = store.get(pkg)
        status.text = when (val s = LimitRules.state(limit?.minutes ?: 0, usedTodayMs, limit?.lockedUntil ?: 0, now, limit?.extendedUntil ?: 0)) {
            LimitState.NoLimit -> if (LimitRules.canLimit(pkg)) "No limit. Used ${ScreenTime.format(usedTodayMs)} today." else "This app can't be limited."
            is LimitState.Open -> if ((limit?.lockedUntil ?: 0) > now) "Extra time: ${ScreenTime.format(s.leftMs)} left (${LimitRules.extensionsLeft(limit!!.extensions)} of 10 extensions left)."
                else "${ScreenTime.format(s.leftMs)} left today of ${ScreenTime.format(limit!!.minutes * 60_000L)}. Then locked for 24 hours."
            is LimitState.Locked -> "Locked until ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(s.until))}."
        }
        chips.removeAllViews()
        if (!LimitRules.canLimit(pkg)) return
        // "Off for good" only means something once there is a limit to turn off.
        OPTIONS.filter { (_, minutes) -> minutes > 0 || limit != null }.forEach { (label, minutes) ->
            chips.addView(Widgets.chip(activity, label, limit?.minutes == minutes) { choose(minutes) })
        }
    }

    private fun choose(minutes: Int) {
        if (store.set(pkg, minutes, System.currentTimeMillis())) render()
        else Toast.makeText(activity, "While locked, the limit can only get shorter or be turned Off", Toast.LENGTH_LONG).show()
    }

    private companion object {
        val OPTIONS = listOf("15 min" to 15, "30 min" to 30, "1 h" to 60, "2 h" to 120, "3 h" to 180, "Off for good" to 0)
    }
}
