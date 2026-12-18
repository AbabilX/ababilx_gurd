package com.murad.eye.ui

import android.app.Activity
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.murad.eye.R
import com.murad.eye.summary.AbabilxWebhook
import com.murad.eye.summary.WebhookSender
import com.murad.eye.summary.WebhookStore
import java.util.concurrent.Executors

/** Settings: where the 23:58 report goes (AbabilX webhooks only), and how long data is kept. */
class SettingsPage(private val activity: Activity) {

    private val store = WebhookStore(activity)
    private val profileLine = TextView(activity).apply { textSize = 14f; setTextColor(activity.getColor(R.color.ink_soft)) }
    private val permissionList = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val sender = Executors.newSingleThreadExecutor()
    private val status = text("", 13f, R.color.ink_soft)
    private val input = EditText(activity).apply {
        hint = "https://….ababilx.com/hooks/chat/…"
        textSize = 13f
        inputType = InputType.TYPE_TEXT_VARIATION_URI or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        setTextColor(activity.getColor(R.color.ink))
        setHintTextColor(activity.getColor(R.color.ink_soft))
        setBackgroundResource(R.drawable.search_box)
        setPadding(dp(14), dp(12), dp(14), dp(12))
    }

    val view: View = ScrollView(activity).apply {
        isVerticalScrollBarEnabled = false
        clipToPadding = false
        // 12dp below the header; bottom room for the capsule bar.
        setPadding(dp(18), dp(14), dp(18), dp(110))
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(PageKit(activity).brand())
            addView(PageKit(activity).title("Settings").apply { setPadding(0, 0, 0, dp(12)) })
            addView(card(
                text("Daily report · 23:58", 17f, R.color.ink, heading = true),
                status,
                text("Paste a webhook link from AbabilX. Links from any other site are refused.", 13f, R.color.ink_soft),
                input,
                buttons(),
            ))
            addView(card(
                text("You", 17f, R.color.ink, heading = true),
                profileLine,
                Widgets.chip(activity, "Edit profile", false) { activity.startActivity(android.content.Intent(activity, ProfileActivity::class.java)) },
            ))
            addView(card(
                text("Permissions", 17f, R.color.ink, heading = true),
                text("What Guard uses. To change one, use Android settings; Guard asks again if one is turned off.", 13f, R.color.ink_soft),
                permissionList,
            ))
            addView(card(
                text("Look", 17f, R.color.ink, heading = true),
                text("Black uses true black, which saves battery on OLED screens. Off = Light.", 13f, R.color.ink_soft),
                themeSwitch(),
            ))
            addView(card(
                text("Privacy", 17f, R.color.ink, heading = true),
                text("Everything stays on this phone, encrypted. History older than 30 days is deleted. The report sends counts only, never message text, names or numbers.", 13f, R.color.ink_soft),
            ))
        })
    }


    fun refresh() {
        val profile = com.murad.eye.profile.ProfileStore(activity)
        profileLine.text = listOf(profile.name.ifEmpty { "No name" }, if (profile.age > 0) "${profile.age} years" else "").filter { it.isNotEmpty() }.joinToString(" · ")
        permissionList.removeAllViews()
        com.murad.eye.perms.PermChecks.states(activity).forEach { (perm, granted) ->
            // Read-only, greyed out: this list explains, it does not switch anything.
            permissionList.addView(text("${if (granted) "✓" else "✕"}  ${perm.title} — ${perm.why}", 13f, R.color.ink_soft).apply {
                alpha = 0.6f
                setPadding(0, dp(6), 0, dp(6))
            })
        }
        val url = store.current()
        status.text = if (url == null) "Off — no report is sent." else "On → ${AbabilxWebhook.masked(url)}"
    }

    private fun save() {
        if (store.save(input.text.toString())) {
            input.setText("")
            refresh()
            say("Saved")
        } else {
            say("That is not an AbabilX webhook link")
        }
    }

    private fun sendTest() {
        val url = store.current() ?: return say("Turn the report on first")
        sender.execute {
            val code = WebhookSender.send(url, "🛡 AbabilX Guard test — your daily report will arrive here at 23:58.", "peek-test-${System.currentTimeMillis()}")
            activity.runOnUiThread { say(if (code in 200..299) "Test sent ✓" else "Could not send (${if (code == -1) "no connection" else code})") }
        }
    }

    /** One on/off switch: on = Black, off = Light. The screen redraws in the new colours at once. */
    private fun themeSwitch() = android.widget.Switch(activity).apply {
        text = "Black theme"
        textSize = 15f
        setTextColor(activity.getColor(R.color.ink))
        isChecked = ThemeChoice.current(activity) == ThemeChoice.BLACK
        thumbTintList = android.content.res.ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(activity.getColor(R.color.accent), activity.getColor(R.color.ink_soft)),
        )
        trackTintList = android.content.res.ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(activity.getColor(R.color.accent_soft), activity.getColor(R.color.line)),
        )
        setOnCheckedChangeListener { _, on -> ThemeChoice.apply(activity, if (on) ThemeChoice.BLACK else ThemeChoice.LIGHT) }
    }

    /** Three equal buttons across the card, so nothing runs off the edge. */
    private fun buttons() = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        listOf(
            Triple("Save", true) { save() },
            Triple("Send test", false) { sendTest() },
            Triple("Turn off", false) { store.turnOff(); refresh(); say("Report off") },
        ).forEachIndexed { i, (label, primary, action) ->
            addView(Widgets.chip(activity, label, primary, action).apply {
                gravity = android.view.Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { if (i > 0) marginStart = dp(8) }
            })
        }
    }

    private fun card(vararg children: View) = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.card)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(12) }
        // Space only between children: the card's own padding is the edge.
        children.forEachIndexed { i, child ->
            addView(child)
            if (i > 0) (child.layoutParams as LinearLayout.LayoutParams).topMargin = dp(if (child is LinearLayout) 14 else 8)
        }
    }

    private fun text(value: String, size: Float, color: Int, heading: Boolean = false) = TextView(activity).apply {
        text = value
        textSize = size
        setTextColor(activity.getColor(color))
        if (heading) {
            typeface = activity.resources.getFont(R.font.space_grotesk)
            fontVariationSettings = "'wght' 600"
        }
    }

    private fun say(text: String) = Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()

    fun close() = sender.shutdown()

    private fun dp(v: Int) = Widgets.dp(activity, v)
}
