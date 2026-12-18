package com.ababilx.guard.ui

import android.app.Activity
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.ababilx.guard.R
import com.ababilx.guard.summary.AbabilxWebhook
import com.ababilx.guard.summary.WebhookSender
import com.ababilx.guard.summary.WebhookStore
import java.util.concurrent.Executors

/** Settings: daily report entry, profile, permissions (read-only), theme, privacy. */
class SettingsPage(private val activity: Activity) {

    private val store = WebhookStore(activity)
    private val profileLine = TextView(activity).apply { textSize = 14f; setTextColor(activity.getColor(R.color.ink_soft)) }
    private val permissionList = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val status = text("", 13f, R.color.ink_soft)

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
                text("Daily report", 17f, R.color.ink, heading = true),
                status,
                Widgets.chip(activity, "Choose what and when", true) { activity.startActivity(android.content.Intent(activity, DailyReportActivity::class.java)) },
            ))
            addView(card(
                text("Time limits", 17f, R.color.ink, heading = true),
                text("Daily time per app; used up = locked for 24 hours.", 13f, R.color.ink_soft),
                Widgets.chip(activity, "Open time limits", true) { activity.startActivity(android.content.Intent(activity, com.ababilx.guard.limits.LimitsActivity::class.java)) },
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
        val profile = com.ababilx.guard.profile.ProfileStore(activity)
        profileLine.text = listOf(profile.name.ifEmpty { "No name" }, if (profile.age > 0) "${profile.age} years" else "").filter { it.isNotEmpty() }.joinToString(" · ")
        permissionList.removeAllViews()
        com.ababilx.guard.perms.PermChecks.states(activity).forEach { (perm, granted) ->
            // Read-only, greyed out: this list explains, it does not switch anything.
            permissionList.addView(text("${if (granted) "✓" else "✕"}  ${perm.title} — ${perm.why}", 13f, R.color.ink_soft).apply {
                alpha = 0.6f
                setPadding(0, dp(6), 0, dp(6))
            })
        }
        val url = store.current()
        status.text = if (url == null) "Off — no report is sent." else "On · ${store.options().describe()}"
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

    fun close() = Unit

    private fun dp(v: Int) = Widgets.dp(activity, v)
}
