package com.ababilx.guard.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.ababilx.guard.R
import com.ababilx.guard.lock.PinStore
import com.ababilx.guard.perms.Perm
import com.ababilx.guard.perms.PermChecks
import com.ababilx.guard.perms.PermGate
import com.ababilx.guard.profile.ProfileStore

/**
 * First-run setup: make a PIN, then allow every permission. Continue stays locked until
 * all are allowed. Guard also comes back here whenever a permission is turned off later.
 */
class SetupActivity : Activity() {

    private val ui by lazy { PageKit(this) }
    private val list by lazy { LinearLayout(this).apply { orientation = LinearLayout.VERTICAL } }
    private val progress by lazy { ui.text("", 13f, R.color.ink_soft) }
    private val next by lazy { TextView(this) }
    private val main = Handler(Looper.getMainLooper())
    private val recheck = object : Runnable {
        override fun run() { render(); main.postDelayed(this, 1_500) } // picks up the computer step too
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeChoice.ensure(this)
        window.protectContent()
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(ui.brand())
            addView(ui.title("Set up Guard"))
            addView(ui.text("Profile ✓   PIN ✓   Now allow everything below", 13f, R.color.ink_soft), ui.gapAbove(4))
            addView(progress, ui.gapAbove(4))
            addView(list, ui.gapAbove(12))
        }
        val root = FrameLayout(this).apply {
            addView(ScrollView(this@SetupActivity).apply {
                clipToPadding = false
                setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(100))
                addView(body)
            })
            addView(next, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(54), Gravity.BOTTOM).apply { setMargins(ui.dp(18), 0, ui.dp(18), ui.dp(18)) })
        }
        next.apply {
            text = "Continue"
            gravity = Gravity.CENTER
            textSize = 16f
            fontVariationSettings = "'wght' 600"
            setOnClickListener { if (PermChecks.allGranted(this@SetupActivity)) finish() }
        }
        setContentView(root)
        keepClearOfSystemBars(root)
    }

    override fun onResume() {
        super.onResume()
        // Order: profile, then PIN, then permissions. Each screen returns here when done.
        if (!ProfileStore(this).isDone()) { startActivity(Intent(this, ProfileActivity::class.java)); return }
        if (!PinStore(this).hasPin()) { startActivity(Intent(this, LockActivity::class.java)); return }
        main.post(recheck)
    }

    override fun onPause() {
        main.removeCallbacks(recheck)
        super.onPause()
    }

    /** Back leaves the app: there is nothing to go back to until setup is done. */
    @Deprecated("Activity API")
    override fun onBackPressed() { finishAffinity() }

    private fun render() {
        val states = PermChecks.states(this)
        progress.text = PermGate.progress(states)
        val ready = PermGate.canContinue(states)
        next.isEnabled = ready
        next.setBackgroundResource(if (ready) R.drawable.pill_on else R.drawable.pill)
        next.setTextColor(getColor(if (ready) R.color.on_accent else R.color.ink_soft))
        next.text = if (ready) "Continue" else "Allow everything to continue"
        list.removeAllViews()
        Perm.entries.forEach { perm -> list.addView(row(perm, states[perm] == true), ui.gapAbove(8)) }
    }

    private fun row(perm: Perm, granted: Boolean): View {
        val action = TextView(this).apply {
            text = if (granted) "Allowed" else if (perm == Perm.SYSTEM_LOG) "Set up" else "Allow"
            textSize = 13f
            setPadding(ui.dp(14), ui.dp(8), ui.dp(14), ui.dp(8))
            setBackgroundResource(if (granted) R.drawable.pill else R.drawable.pill_on)
            setTextColor(getColor(if (granted) R.color.accent else R.color.on_accent))
            if (!granted) setOnClickListener { if (perm == Perm.SYSTEM_LOG) setUpOnPhone() else PermChecks.ask(this@SetupActivity, perm) }
        }
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(ui.heading(perm.title).apply { textSize = 15f })
            addView(ui.text(perm.why, 12f, R.color.ink_soft))
            if (perm == Perm.SYSTEM_LOG && !granted) {
                addView(ui.text("On this phone: tap Set up, turn on Wireless debugging, tap “Pair device with pairing code”, then type the code into Guard's notification.", 12f, R.color.ink), ui.gapAbove(8))
                addView(ui.text("Or from a computer (tap to copy):", 11f, R.color.ink_soft), ui.gapAbove(8))
                addView(ui.text(PermGate.adbCommand(packageName), 11f, R.color.ink).apply {
                    setOnClickListener { copyCommand() }
                    typeface = Typeface.MONOSPACE
                    setTextIsSelectable(true)
                    setBackgroundResource(R.drawable.search_box)
                    setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8))
                }, ui.gapAbove(8))
            }
        }
        return ui.card(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(android.widget.ImageView(this@SetupActivity).apply {
                setImageResource(if (granted) R.drawable.ic_check else PermChecks.icon(perm))
                imageTintList = getColorStateList(if (granted) R.color.accent else R.color.ink)
            }, LinearLayout.LayoutParams(ui.dp(24), ui.dp(24)).apply { marginEnd = ui.dp(14) })
            addView(details, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(action, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = ui.dp(10) })
        })
    }

    /** Starts the on-phone flow and opens Developer options, where Wireless debugging lives. */
    private fun setUpOnPhone() {
        com.ababilx.guard.adb.PairingFlow.start(this)
        runCatching { startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
            .onFailure { Toast.makeText(this, "Turn on Developer options first: Settings → About phone → tap Build number 7 times.", Toast.LENGTH_LONG).show() }
    }

    private fun copyCommand() {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("adb", PermGate.adbCommand(packageName)))
        Toast.makeText(this, "Copied. Run it on a computer with this phone connected.", Toast.LENGTH_LONG).show()
    }

    @Deprecated("Activity API")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) = render()
}
