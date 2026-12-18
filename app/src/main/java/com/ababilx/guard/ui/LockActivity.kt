package com.ababilx.guard.ui

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.ababilx.guard.R
import com.ababilx.guard.lock.PinStore
import com.ababilx.guard.lock.Session

/** First run: pick a 4-digit PIN (typed twice). After that: enter it to open Eye. */
class LockActivity : Activity() {

    private lateinit var pins: PinStore
    private lateinit var title: TextView
    private lateinit var hint: TextView
    private lateinit var dots: LinearLayout
    private val typed = StringBuilder()
    private var firstChoice: String? = null
    private val main = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeChoice.ensure(this)
        window.protectContent()
        setContentView(R.layout.activity_lock)
        keepClearOfSystemBars(findViewById(R.id.lockRoot))
        pins = PinStore(this)
        title = findViewById(R.id.lockTitle)
        hint = findViewById(R.id.lockHint)
        dots = findViewById(R.id.dots)
        buildDots()
        buildKeypad(findViewById(R.id.keypad))
        showIntro()
    }

    private fun showIntro() {
        if (pins.hasPin()) say("Welcome back", "Enter your PIN") else say("Make a PIN", "Pick 4 digits only you know")
    }

    private fun say(top: String, bottom: String) { title.text = top; hint.text = bottom }

    private fun buildDots() {
        repeat(4) {
            dots.addView(View(this).apply {
                setBackgroundResource(R.drawable.dot)
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply { setMargins(dp(10), 0, dp(10), 0) }
            })
        }
    }

    private fun refreshDots() {
        for (i in 0 until dots.childCount) {
            dots.getChildAt(i).setBackgroundResource(if (i < typed.length) R.drawable.dot_on else R.drawable.dot)
        }
    }

    private fun buildKeypad(grid: GridLayout) {
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "⌫").forEach { key ->
            grid.addView(Button(this).apply {
                text = key
                textSize = 24f
                setTextColor(getColor(R.color.ink))
                gravity = Gravity.CENTER
                stateListAnimator = null
                if (key.isEmpty()) visibility = View.INVISIBLE else setBackgroundResource(R.drawable.key)
                layoutParams = GridLayout.LayoutParams().apply {
                    width = dp(72); height = dp(72); setMargins(dp(10), dp(8), dp(10), dp(8))
                }
                setOnClickListener { onKey(key) }
            })
        }
    }

    private fun onKey(key: String) {
        if (key == "⌫") { if (typed.isNotEmpty()) typed.deleteCharAt(typed.length - 1); refreshDots(); return }
        if (typed.length >= 4) return
        typed.append(key)
        refreshDots()
        if (typed.length == 4) main.postDelayed({ onFourDigits(typed.toString()) }, 120)
    }

    private fun onFourDigits(pin: String) {
        typed.clear()
        refreshDots()
        if (!pins.hasPin()) return choosePin(pin)
        val now = System.currentTimeMillis()
        val wait = pins.waitLeft(now)
        when {
            wait > 0 -> say("Slow down 🐢", "Try again in ${(wait + 999) / 1000} s")
            pins.check(pin, now) -> { Session.unlock(); finish() }
            else -> {
                val next = pins.waitLeft(now)
                say("Not quite 🙈", if (next > 0) "Too many tries. Wait ${(next + 999) / 1000} s" else "Wrong PIN, try again")
            }
        }
    }

    private fun choosePin(pin: String) {
        val first = firstChoice
        when {
            first == null -> { firstChoice = pin; say("One more time", "Type the same PIN again") }
            first == pin -> { pins.setPin(pin); Session.unlock(); finish() }
            else -> { firstChoice = null; say("They didn't match", "Pick 4 digits again") }
        }
    }

    /** Back on the lock screen leaves the app instead of slipping past the lock. */
    @Deprecated("Activity API")
    override fun onBackPressed() { finishAffinity() }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
