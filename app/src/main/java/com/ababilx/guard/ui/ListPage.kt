package com.ababilx.guard.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.ababilx.guard.R

/** One swipeable page: a row of quick chips, then a list (or a friendly empty line). */
class ListPage(context: Context, private val emptyText: String) {

    val adapter = RowAdapter()
    val chips = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    val list = ListView(context).apply {
        adapter = this@ListPage.adapter
        divider = null
        dividerHeight = Widgets.dp(context, 8)
        isVerticalScrollBarEnabled = false
        clipToPadding = false
        // Room for the floating capsule bar.
        setPadding(0, Widgets.dp(context, 4), 0, Widgets.dp(context, 104))
    }
    private val empty = TextView(context).apply {
        text = emptyText
        textSize = 15f
        textAlignment = View.TEXT_ALIGNMENT_CENTER
        typeface = context.resources.getFont(R.font.space_grotesk)
        setTextColor(context.getColor(R.color.ink_soft))
        setPadding(0, Widgets.dp(context, 48), 0, 0)
        visibility = View.GONE
    }

    val view: View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(Widgets.dp(context, 18), 0, Widgets.dp(context, 18), 0)
        addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
            setPadding(0, Widgets.dp(context, 4), 0, Widgets.dp(context, 8))
        })
        addView(empty, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    }

    fun show(rows: List<Row>) {
        adapter.show(rows)
        empty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }
}
