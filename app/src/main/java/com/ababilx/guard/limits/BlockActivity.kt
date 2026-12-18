package com.ababilx.guard.limits

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.ababilx.guard.R
import com.ababilx.guard.ui.AppLabels
import com.ababilx.guard.ui.PageKit
import com.ababilx.guard.ui.ThemeChoice
import com.ababilx.guard.ui.keepClearOfSystemBars
import java.text.DateFormat
import java.util.Date

/** Covers an app whose daily time is used up. The only way out is the home screen. */
class BlockActivity : Activity() {

    private val ui by lazy { PageKit(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeChoice.ensure(this)
        show(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        show(intent)
    }

    override fun onResume() {
        super.onResume()
        // Lock already over (e.g. the screen sat here past the end): nothing to cover.
        if (intent.getLongExtra(UNTIL, 0) <= System.currentTimeMillis()) finish()
    }

    private fun show(intent: Intent) {
        val pkg = intent.getStringExtra(PKG).orEmpty()
        val until = intent.getLongExtra(UNTIL, 0)
        val name = AppLabels(this).of(pkg)
        val whenText = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(until))
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(ui.dp(32), ui.dp(32), ui.dp(32), ui.dp(32))
            addView(ImageView(this@BlockActivity).apply {
                runCatching { setImageDrawable(packageManager.getApplicationIcon(pkg)) }
                alpha = 0.5f
            }, LinearLayout.LayoutParams(ui.dp(72), ui.dp(72)))
            addView(ui.title("Time's up").apply { gravity = Gravity.CENTER }, ui.gapAbove(20))
            addView(ui.text("$name reached its daily limit and is locked until\n$whenText.", 15f, R.color.ink_soft).apply { gravity = Gravity.CENTER }, ui.gapAbove(8))
            addView(TextView(this@BlockActivity).apply {
                text = "Go home"
                textSize = 16f
                gravity = Gravity.CENTER
                fontVariationSettings = "'wght' 600"
                setBackgroundResource(R.drawable.pill_on)
                setTextColor(getColor(R.color.on_accent))
                setOnClickListener { goHome() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(54)).apply { topMargin = ui.dp(32) })
            addView(extendButton(pkg, intent.getIntExtra(EXTENSIONS_LEFT, 0)), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(54)).apply { topMargin = ui.dp(10) })
            addView(ui.brand().apply { gravity = Gravity.CENTER }, ui.gapAbove(24))
        }
        setContentView(root)
        keepClearOfSystemBars(root)
    }

    /** "+5 minutes", at most 10 times per lock; then it is greyed out. */
    private fun extendButton(pkg: String, left: Int) = TextView(this).apply {
        text = if (left > 0) "+5 minutes · $left left" else "No extra time left"
        textSize = 15f
        gravity = Gravity.CENTER
        setBackgroundResource(R.drawable.search_box)
        setTextColor(getColor(if (left > 0) R.color.ink else R.color.ink_soft))
        isEnabled = left > 0
        setOnClickListener {
            val remaining = LimitStore(this@BlockActivity).extend(pkg, System.currentTimeMillis())
            if (remaining < 0) { text = "No extra time left"; isEnabled = false; return@setOnClickListener }
            android.widget.Toast.makeText(this@BlockActivity, "5 more minutes · $remaining left", android.widget.Toast.LENGTH_SHORT).show()
            finish() // the app underneath is usable again for 5 minutes
        }
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    /** Back must not reveal the locked app underneath. */
    @Deprecated("Activity API")
    override fun onBackPressed() = goHome()

    companion object {
        const val PKG = "pkg"
        const val UNTIL = "until"
        const val EXTENSIONS_LEFT = "extensions_left"
    }
}
