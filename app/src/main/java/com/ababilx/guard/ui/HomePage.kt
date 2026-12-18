package com.ababilx.guard.ui

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.ababilx.guard.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Home: greeting, today's numbers, and charts. Tapping a top app opens its sheet. */
class HomePage(private val activity: Activity, private val onApp: (String) -> Unit) {

    private val ui = PageKit(activity)
    private val greeting = ui.title("")
    private val subtitle = ui.text("", 13f, R.color.ink_soft)
    val radar = ImageView(activity).apply { setImageResource(R.drawable.radar); contentDescription = "Radar" }
    private val stats = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
    private val screenTotal = ui.title("")
    private val screenApps = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    /** Round profile photo beside the greeting (hidden when there is none). */
    private val avatar = ImageView(activity).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        outlineProvider = object : android.view.ViewOutlineProvider() {
            override fun getOutline(view: View, outline: android.graphics.Outline) = outline.setOval(0, 0, view.width, view.height)
        }
        clipToOutline = true
        visibility = View.GONE
    }

    private val limitsBox = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val chart = HourChart(activity)
    private val peak = ui.text("", 12f, R.color.ink_soft)
    private val kinds = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val topApps = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

    val view: View = ScrollView(activity).apply {
        isVerticalScrollBarEnabled = false
        clipToPadding = false
        setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(110))
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(headerRow())
            addView(stats, ui.gapAbove(14))
            addView(ui.card(ui.heading("Time limits"), limitsBox,
                Widgets.chip(activity, "+ Add or change limits", true) { openLimits() }), ui.gapAbove(12))
            addView(ui.card(ui.heading("Screen time today"), screenTotal, screenApps), ui.gapAbove(12))
            addView(ui.card(ui.heading("Background uses today"), chart.also { it.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(150)) }, peak), ui.gapAbove(12))
            addView(ui.card(ui.heading("What was used today"), kinds), ui.gapAbove(12))
            addView(ui.card(ui.heading("Top background apps"), topApps), ui.gapAbove(12))
        })
    }

    private fun headerRow() = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(avatar, LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)).apply { marginEnd = ui.dp(12) })
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(ui.brand())
            addView(greeting)
            addView(subtitle)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(radar, LinearLayout.LayoutParams(ui.dp(52), ui.dp(52)))
    }

    fun render(library: Library, labels: AppLabels, zone: ZoneId) {
        val today = LocalDate.now(zone)
        val hour = LocalTime.now(zone).hour
        val profile = com.ababilx.guard.profile.ProfileStore(activity)
        val timeOfDay = when (hour) { in 5..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }
        greeting.text = com.ababilx.guard.profile.ProfileRules.greeting(timeOfDay, profile.name)
        profile.photo()?.let { avatar.setImageBitmap(it); avatar.visibility = View.VISIBLE } ?: run { avatar.visibility = View.GONE }
        val peekers = library.backgroundAppsToday(zone)
        subtitle.text = when (peekers) { 0 -> "No app peeked from the background today."; 1 -> "1 app peeked from the background today."; else -> "$peekers apps peeked from the background today." }
        val (bg, calls, notes) = library.todayStats(zone)
        stats.removeAllViews()
        stats.addView(Widgets.stat(activity, library.runningCount().toString(), "running", warm = false, good = true))
        stats.addView(Widgets.stat(activity, bg.toString(), if (peekers == 1) "1 app" else "$peekers apps", warm = true))
        stats.addView(Widgets.stat(activity, calls.toString(), "calls", warm = false))
        stats.addView(Widgets.stat(activity, notes.toString(), "alerts", warm = false, last = true))

        renderScreenTime(library, labels)
        renderLimits(library, labels)

        val hours = com.ababilx.guard.log.RunningApps.backgroundByHour(library.access, today, zone)
        chart.show(hours, hour)
        peak.text = com.ababilx.guard.notify.DashText.peak(hours).ifEmpty { "Quiet so far today." }

        kinds.removeAllViews()
        val byKind = HomeStats.byCategory(library.access, today, zone)
        if (byKind.isEmpty()) kinds.addView(ui.text("Nothing used yet today.", 13f, R.color.ink_soft))
        val most = byKind.maxOfOrNull { it.second } ?: 1
        byKind.forEach { (cat, n) -> kinds.addView(ui.barRow(CategoryIcons.of(cat), null, cat.label, n, most)) }

        topApps.removeAllViews()
        val peeks = HomeStats.topPeekers(library.access, today, zone, limit = 5)
        if (peeks.isEmpty()) topApps.addView(ui.text("No app used anything in the background today.", 13f, R.color.ink_soft))
        val topMost = peeks.maxOfOrNull { it.second } ?: 1
        peeks.forEach { (pkg, n) ->
            topApps.addView(ui.barRow(0, pkg, labels.of(pkg), n, topMost, alert = true).apply { setOnClickListener { onApp(pkg) } })
        }
    }

    private fun renderScreenTime(library: Library, labels: AppLabels) {
        val total = library.screenTime.values.sum()
        screenTotal.text = com.ababilx.guard.log.ScreenTime.format(total)
        screenApps.removeAllViews()
        if (total == 0L) screenApps.addView(ui.text("No screen time counted yet. Allow usage access if this stays empty.", 13f, R.color.ink_soft))
        val top = library.screenTime.entries.sortedByDescending { it.value }.take(5)
        val most = (top.firstOrNull()?.value ?: 1L).coerceAtLeast(1L)
        top.forEach { (pkg, ms) ->
            // Bars compare in seconds, so long days still fit an Int.
            screenApps.addView(ui.barRow(0, pkg, labels.of(pkg), (ms / 1000).toInt(), (most / 1000).toInt(), valueText = com.ababilx.guard.log.ScreenTime.format(ms)).apply {
                setOnClickListener { onApp(pkg) }
            })
        }
    }

    private fun openLimits() = activity.startActivity(android.content.Intent(activity, com.ababilx.guard.limits.LimitsActivity::class.java))

    /** Up to three limits (locked first); the full list is on the Time limits page. */
    private fun renderLimits(library: Library, labels: AppLabels) {
        limitsBox.removeAllViews()
        val rows = com.ababilx.guard.limits.LimitList.rows(
            com.ababilx.guard.limits.LimitStore(activity).all().values.toList(), library.screenTime, System.currentTimeMillis(), labels::of,
        )
        if (rows.isEmpty()) limitsBox.addView(ui.text("No limits yet. Give an app a daily time and Guard locks it for 24 hours when it's used up.", 13f, R.color.ink_soft))
        rows.take(3).forEach { r ->
            limitsBox.addView(ui.barRow(0, r.pkg, r.name, if (r.locked) 0 else 1, 1, alert = r.locked, valueText = r.line).apply { setOnClickListener { openLimits() } })
        }
    }
}
