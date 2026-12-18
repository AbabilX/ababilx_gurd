package com.ababilx.guard.ui

import android.app.Activity
import android.app.Dialog
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.ababilx.guard.R
import com.ababilx.guard.log.Category

/** Bottom sheet with every filter. Calls [onChange] on each tap, so the list updates live. */
class FilterSheet(private val activity: Activity, private val onChange: (Filters) -> Unit) {

    fun show(start: Filters) {
        var current = start
        val dialog = Dialog(activity)
        val body = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.sheet)
            setPadding(dp(22), dp(20), dp(22), dp(28))
        }

        fun rebuild() {
            body.removeAllViews()
            body.addView(title("Filters"))
            body.addView(label("Time"))
            body.addView(row(Range.entries.map { r -> Widgets.chip(activity, r.label, current.range == r) { current = current.copy(range = r); changed(current); rebuild() } }))
            body.addView(label("What was used"))
            val kinds = listOf<Category?>(null) + Category.entries
            kinds.chunked(3).forEach { line ->
                body.addView(row(line.map { c ->
                    val name = c?.label ?: "Everything"
                    Widgets.chip(activity, name, current.category == c) { current = current.copy(category = c); changed(current); rebuild() }
                }))
            }
            body.addView(Switch(activity).apply {
                text = "Only while the app was in the background"
                textSize = 14f
                setTextColor(activity.getColor(R.color.ink))
                isChecked = current.backgroundOnly
                setPadding(0, dp(16), 0, dp(4))
                setOnCheckedChangeListener { _, on -> current = current.copy(backgroundOnly = on); changed(current) }
            })
            body.addView(TextView(activity).apply {
                text = "Clear all"
                textSize = 14f
                setTextColor(activity.getColor(R.color.accent))
                setPadding(0, dp(18), 0, 0)
                setOnClickListener { current = Filters(search = current.search); changed(current); rebuild() }
            })
        }

        rebuild()
        dialog.setContentView(body)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.BOTTOM)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            protectContent()
        }
        dialog.show()
    }

    private fun changed(f: Filters) = onChange(f)

    private fun title(text: String) = TextView(activity).apply {
        this.text = text
        textSize = 22f
        typeface = activity.resources.getFont(R.font.space_grotesk)
        setTextColor(activity.getColor(R.color.ink))
    }

    private fun label(text: String) = TextView(activity).apply {
        this.text = text
        textSize = 13f
        setTextColor(activity.getColor(R.color.ink_soft))
        setPadding(0, dp(16), 0, dp(8))
    }

    private fun row(chips: List<TextView>) = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, 0, 0, dp(6))
        chips.forEach(::addView)
    }

    private fun dp(v: Int) = Widgets.dp(activity, v)
}
