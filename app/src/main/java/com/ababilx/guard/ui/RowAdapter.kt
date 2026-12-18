package com.ababilx.guard.ui

import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import com.ababilx.guard.R

/** Draws day headers and [Row] cards. */
class RowAdapter : BaseAdapter() {

    private var rows: List<Row> = emptyList()
    private val appIcons = HashMap<String, Drawable?>()

    fun show(newRows: List<Row>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun getCount() = rows.size
    override fun getItem(position: Int) = rows[position]
    override fun getItemId(position: Int) = position.toLong()
    override fun getViewTypeCount() = 2
    override fun getItemViewType(position: Int) = if (rows[position].header) 1 else 0
    override fun isEnabled(position: Int) = rows[position].key != null

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val row = rows[position]
        val inflater = LayoutInflater.from(parent.context)
        if (row.header) {
            val view = convertView ?: inflater.inflate(R.layout.item_header, parent, false)
            (view as TextView).text = row.title
            return view
        }
        val view = convertView ?: inflater.inflate(R.layout.item_row, parent, false)
        val ctx = parent.context
        showIcon(view.findViewById(R.id.icon), row)
        view.findViewById<TextView>(R.id.title).text = row.title
        view.findViewById<TextView>(R.id.body).text = row.body
        view.findViewById<TextView>(R.id.badge).apply {
            visibility = if (row.badge.isEmpty()) View.GONE else View.VISIBLE
            text = row.badge
            setBackgroundResource(R.drawable.pill)
            // Red = running/peeking in the background, green = open on screen, grey = anything else.
            backgroundTintList = ctx.getColorStateList(if (row.alert) R.color.pink_soft else if (row.good) R.color.accent_soft else R.color.mint_soft)
            setTextColor(ctx.getColor(if (row.alert) R.color.pink else if (row.good) R.color.accent else R.color.mint))
        }
        return view
    }

    /** The app's own icon when the row is about an app, otherwise a tinted Hugeicons glyph. */
    private fun showIcon(image: ImageView, row: Row) {
        val ctx = image.context
        val app = row.appIcon?.let { pkg ->
            appIcons.getOrPut(pkg) { runCatching { ctx.packageManager.getApplicationIcon(pkg) }.getOrNull() }
        }
        if (app != null) {
            image.setImageDrawable(app)
            image.imageTintList = null
            image.setPadding(0, 0, 0, 0)
            image.background = null
        } else {
            image.setImageResource(row.icon)
            image.imageTintList = ColorStateList.valueOf(ctx.getColor(if (row.alert) R.color.pink else R.color.ink))
            val pad = Widgets.dp(ctx, 11)
            image.setPadding(pad, pad, pad, pad)
            image.setBackgroundResource(R.drawable.pill)
        }
    }
}
