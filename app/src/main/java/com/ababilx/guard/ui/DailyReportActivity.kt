package com.ababilx.guard.ui

import android.app.Activity
import android.app.TimePickerDialog
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.ababilx.guard.R
import com.ababilx.guard.collect.Schedules
import com.ababilx.guard.summary.AbabilxWebhook
import com.ababilx.guard.summary.ReportOptions
import com.ababilx.guard.summary.WebhookSender
import com.ababilx.guard.summary.WebhookStore
import java.time.LocalTime
import java.util.concurrent.Executors

/** Daily report: where it goes (AbabilX webhook only), what it includes, and when it is sent. */
class DailyReportActivity : Activity() {

    private val ui by lazy { PageKit(this) }
    private val store by lazy { WebhookStore(this) }
    private val sender = Executors.newSingleThreadExecutor()
    private val status by lazy { ui.text("", 13f, R.color.ink_soft) }
    private val timeButton by lazy { Widgets.chip(this, "", true) { pickTime() } }
    private lateinit var options: ReportOptions
    private val input by lazy {
        EditText(this).apply {
            hint = "https://….ababilx.com/hooks/chat/…"
            textSize = 13f
            inputType = InputType.TYPE_TEXT_VARIATION_URI or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setTextColor(getColor(R.color.ink)); setHintTextColor(getColor(R.color.ink_soft))
            setBackgroundResource(R.drawable.search_box)
            setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeChoice.ensure(this)
        window.protectContent()
        options = store.options()
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(ui.brand())
            addView(ui.title("Daily report"))
            addView(ui.text("A summary posted to your AbabilX chat once a day. Counts and times only — never message text, names or numbers.", 13f, R.color.ink_soft), ui.gapAbove(4))
            addView(ui.card(ui.heading("Where it goes"), status, input, row(
                Widgets.chip(this@DailyReportActivity, "Save link", true) { saveLink() },
                Widgets.chip(this@DailyReportActivity, "Send test", false) { sendTest() },
                Widgets.chip(this@DailyReportActivity, "Turn off", false) { store.turnOff(); refresh(); toast("Report off") },
            )), ui.gapAbove(16))
            addView(ui.card(ui.heading("What to include"),
                choice("Apps that used your data", options.apps) { options = options.copy(apps = it) },
                choice("Screen time", options.screenTime) { options = options.copy(screenTime = it) },
                choice("Number of calls", options.calls) { options = options.copy(calls = it) },
                choice("Notifications per app", options.notifications) { options = options.copy(notifications = it) },
            ), ui.gapAbove(12))
            addView(ui.card(ui.heading("When"),
                ui.text("Before 12:00 it reports the whole day before; from 12:00 on, the day so far.", 13f, R.color.ink_soft),
                timeButton,
            ), ui.gapAbove(12))
        }
        val root = ScrollView(this).apply { setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(24)); addView(body) }
        setContentView(root)
        keepClearOfSystemBars(root)
        refresh()
    }

    override fun onDestroy() { sender.shutdown(); super.onDestroy() }

    private fun refresh() {
        val url = store.current()
        status.text = if (url == null) "Off — no report is sent." else "On → ${AbabilxWebhook.masked(url)}"
        timeButton.text = "Send at %02d:%02d".format(options.time.hour, options.time.minute)
    }

    /** Every change is saved at once, and the alarm moves with the time. */
    private fun commit() {
        store.saveOptions(options)
        Schedules.scheduleDailyReport(this)
        refresh()
    }

    private fun choice(label: String, on: Boolean, change: (Boolean) -> Unit) = Switch(this).apply {
        text = label
        textSize = 15f
        isChecked = on
        setTextColor(getColor(R.color.ink))
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(getColor(R.color.accent), getColor(R.color.ink_soft)))
        trackTintList = ColorStateList(states, intArrayOf(getColor(R.color.accent_soft), getColor(R.color.line)))
        setOnCheckedChangeListener { _, checked -> change(checked); commit() }
    }

    private fun pickTime() {
        TimePickerDialog(this, { _, h, m -> options = options.copy(time = LocalTime.of(h, m)); commit() }, options.time.hour, options.time.minute, true).show()
    }

    private fun saveLink() {
        if (store.save(input.text.toString())) { input.setText(""); refresh(); toast("Saved") } else toast("That is not an AbabilX webhook link")
    }

    private fun sendTest() {
        val url = store.current() ?: return toast("Save a link first")
        sender.execute {
            val code = WebhookSender.send(url, "🛡 AbabilX Guard test — your daily report will arrive here.", "guard-test-${System.currentTimeMillis()}")
            runOnUiThread { toast(if (code in 200..299) "Test sent ✓" else "Could not send (${if (code == -1) "no connection" else code})") }
        }
    }

    private fun row(vararg chips: TextView) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        chips.forEachIndexed { i, c ->
            c.gravity = Gravity.CENTER
            addView(c, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (i > 0) marginStart = ui.dp(8) })
        }
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
}
