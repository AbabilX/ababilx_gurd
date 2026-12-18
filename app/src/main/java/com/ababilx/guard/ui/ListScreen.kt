package com.ababilx.guard.ui

import android.app.Activity
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.ababilx.guard.R

/**
 * A page with a title, its own search box (and filter button), an optional switch
 * (e.g. Apps | Calls), then a [ListPage]. Used by Running and Alerts.
 */
class ListScreen(
    activity: Activity,
    title: String,
    emptyText: String,
    switchLabels: List<String> = emptyList(),
    withFilterButton: Boolean,
    onSearch: (String) -> Unit,
    onFilter: () -> Unit,
    onSwitch: (Int) -> Unit = {},
) {
    private val ui = PageKit(activity)
    val list = ListPage(activity, emptyText)
    val filterButton = TextView(activity).apply {
        text = "Filters"
        textSize = 14f
        gravity = Gravity.CENTER
        setTextColor(activity.getColor(R.color.ink))
        setBackgroundResource(R.drawable.search_box)
        setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_filter, 0, 0, 0)
        compoundDrawableTintList = activity.getColorStateList(R.color.ink)
        compoundDrawablePadding = ui.dp(8)
        setPadding(ui.dp(14), 0, ui.dp(16), 0)
        setOnClickListener { onFilter() }
        visibility = if (withFilterButton) View.VISIBLE else View.GONE
    }
    private val switch = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        setBackgroundResource(R.drawable.segment_bg)
        setPadding(ui.dp(3), ui.dp(3), ui.dp(3), ui.dp(3))
        visibility = if (switchLabels.isEmpty()) View.GONE else View.VISIBLE
    }
    private var chosen = 0
    private val labels = switchLabels
    private val switchTap = onSwitch

    val view: View = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, ui.dp(14), 0, 0)
        val head = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.dp(18), 0, ui.dp(18), ui.dp(4))
            addView(ui.brand())
            addView(ui.title(title))
            addView(LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(EditText(activity).apply {
                    hint = "Search"
                    textSize = 14f
                    isSingleLine = true
                    setTextColor(activity.getColor(R.color.ink))
                    setHintTextColor(activity.getColor(R.color.ink_soft))
                    setBackgroundResource(R.drawable.search_box)
                    setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_search, 0, 0, 0)
                    compoundDrawableTintList = activity.getColorStateList(R.color.ink_soft)
                    compoundDrawablePadding = ui.dp(10)
                    setPadding(ui.dp(14), 0, ui.dp(14), 0)
                    addTextChangedListener(object : TextWatcher {
                        override fun afterTextChanged(s: Editable?) = onSearch(s?.toString().orEmpty())
                        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                    })
                }, LinearLayout.LayoutParams(0, ui.dp(46), 1f))
                addView(filterButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ui.dp(46)).apply { marginStart = ui.dp(8) })
            }, ui.gapAbove(12))
            addView(switch, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(42)).apply { topMargin = ui.dp(10) })
        }
        addView(head)
        addView(list.view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    }

    init { paintSwitch() }

    fun setFilterCount(active: Int) { filterButton.text = if (active == 0) "Filters" else "Filters · $active" }

    private fun paintSwitch() {
        switch.removeAllViews()
        labels.forEachIndexed { i, label ->
            switch.addView(Widgets.segment(switch.context, label, i == chosen) { chosen = i; paintSwitch(); switchTap(i) })
        }
    }
}
