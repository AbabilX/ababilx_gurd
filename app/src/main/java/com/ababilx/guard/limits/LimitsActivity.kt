package com.ababilx.guard.limits

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.ababilx.guard.R
import com.ababilx.guard.collect.Collectors
import com.ababilx.guard.log.ScreenTime
import com.ababilx.guard.ui.AppLabels
import com.ababilx.guard.ui.PageKit
import com.ababilx.guard.ui.Row
import com.ababilx.guard.ui.RowAdapter
import com.ababilx.guard.ui.ThemeChoice
import com.ababilx.guard.ui.keepClearOfSystemBars
import com.ababilx.guard.ui.protectContent
import java.util.concurrent.Executors

/** Time limits in one place: every limited app (locked first), tap to change, "+ Add a limit" to pick a new app. */
class LimitsActivity : Activity() {

    private val ui by lazy { PageKit(this) }
    private val labels by lazy { AppLabels(this) }
    private val adapter = RowAdapter()
    private val loader = Executors.newSingleThreadExecutor()
    private val empty by lazy { ui.text("No limits yet. Add one to keep an app in check.", 14f, R.color.ink_soft).apply { gravity = Gravity.CENTER } }
    private var screenTime: Map<String, Long> = emptyMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeChoice.ensure(this)
        window.protectContent()
        val list = ListView(this).apply {
            adapter = this@LimitsActivity.adapter
            divider = null
            dividerHeight = ui.dp(8)
            setOnItemClickListener { _, _, pos, _ -> this@LimitsActivity.adapter.getItem(pos).key?.let(::edit) }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(12))
            addView(ui.brand())
            addView(ui.title("Time limits"))
            addView(ui.text("Use an app past its limit and it locks for 24 hours. The lock screen allows +5 minutes, 10 times.", 13f, R.color.ink_soft), ui.gapAbove(4))
            addView(primaryButton("+ Add a limit") { pickApp() }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(52)).apply { topMargin = ui.dp(14) })
            addView(empty, ui.gapAbove(32))
            addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = ui.dp(12) })
        }
        setContentView(root)
        keepClearOfSystemBars(root)
    }

    override fun onResume() {
        super.onResume()
        render()
        loader.execute {
            val st = runCatching { Collectors.screenTimeToday(applicationContext) }.getOrDefault(emptyMap())
            runOnUiThread { screenTime = st; render() }
        }
    }

    override fun onDestroy() { loader.shutdown(); super.onDestroy() }

    private fun render() {
        val rows = LimitList.rows(LimitStore(this).all().values.toList(), screenTime, System.currentTimeMillis(), labels::of)
        adapter.show(rows.map { Row(R.drawable.ic_clock, it.name, it.line, badge = if (it.locked) "locked" else "", alert = it.locked, key = it.pkg, appIcon = it.pkg) })
        empty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    /** Bottom sheet with the app and its limit choices. */
    private fun edit(pkg: String) {
        val section = LimitSection(this, pkg, screenTime[pkg] ?: 0)
        sheet(ui.title(labels.of(pkg)).apply { textSize = 22f }, section.view).setOnDismissListener { render() }
    }

    /** Searchable list of apps on the phone that can be limited. */
    private fun pickApp() {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName }.distinct().filter(LimitRules::canLimit)
            .sortedBy { labels.of(it).lowercase() }
        val pickAdapter = RowAdapter()
        lateinit var dialog: Dialog
        fun show(query: String) = pickAdapter.show(
            apps.filter { query.isBlank() || labels.of(it).contains(query, ignoreCase = true) }
                .map { Row(R.drawable.nav_apps, labels.of(it), ScreenTime.formatToday(screenTime[it]), key = it, appIcon = it) },
        )
        val search = EditText(this).apply {
            hint = "Search apps"; isSingleLine = true; textSize = 14f
            setTextColor(getColor(R.color.ink)); setHintTextColor(getColor(R.color.ink_soft))
            setBackgroundResource(R.drawable.search_box); setPadding(ui.dp(14), 0, ui.dp(14), 0)
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) = show(s?.toString().orEmpty())
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            })
        }
        val list = ListView(this).apply {
            adapter = pickAdapter; divider = null; dividerHeight = ui.dp(8)
            setOnItemClickListener { _, _, pos, _ -> pickAdapter.getItem(pos).key?.let { dialog.dismiss(); edit(it) } }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (resources.displayMetrics.heightPixels * 0.55).toInt())
        }
        show("")
        dialog = sheet(ui.title("Pick an app").apply { textSize = 22f }, search.also { it.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(46)) }, list)
    }

    private fun sheet(vararg views: View): Dialog = Dialog(this).apply {
        setContentView(LinearLayout(this@LimitsActivity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.sheet)
            setPadding(ui.dp(20), ui.dp(20), ui.dp(20), ui.dp(24))
            views.forEachIndexed { i, v -> addView(v, (v.layoutParams as? LinearLayout.LayoutParams ?: ui.gapAbove(0)).apply { if (i > 0) topMargin = ui.dp(12) }) }
        })
        window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.BOTTOM)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            protectContent()
        }
        show()
    }

    private fun primaryButton(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label; textSize = 16f; gravity = Gravity.CENTER
        fontVariationSettings = "'wght' 600"
        setBackgroundResource(R.drawable.pill_on)
        setTextColor(getColor(R.color.on_accent))
        setOnClickListener { onClick() }
    }
}
