package com.ababilx.guard.ui

import android.view.View
import android.view.WindowInsets

/**
 * Android 15+ draws apps edge to edge: under the status bar and the navigation bar.
 * Pads [view] by those bars (plus its own padding) so nothing hides behind them.
 */
fun keepClearOfSystemBars(view: View) {
    val start = view.paddingStart
    val top = view.paddingTop
    val end = view.paddingEnd
    val bottom = view.paddingBottom
    view.setOnApplyWindowInsetsListener { v, insets ->
        val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        v.setPaddingRelative(start + bars.left, top + bars.top, end + bars.right, bottom + bars.bottom)
        insets
    }
    view.requestApplyInsets()
}
