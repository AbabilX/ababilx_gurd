package com.ababilx.guard.ui

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration

/**
 * Light or Black. Guard keeps the choice itself (default Black) and tells Android to draw
 * this app in it; the colours come from values/ (light) and values-night/ (black).
 */
enum class ThemeChoice(val label: String, val nightMode: Int) {
    LIGHT("Light", 1), // UiModeManager.MODE_NIGHT_NO
    BLACK("Black", 2); // UiModeManager.MODE_NIGHT_YES

    companion object {
        private const val PREFS = "peek_look"
        private const val KEY = "theme"

        fun fromNightMode(mode: Int): ThemeChoice = if (mode == LIGHT.nightMode) LIGHT else BLACK

        fun current(context: Context): ThemeChoice =
            fromNightMode(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, BLACK.nightMode))

        /** Saves and applies at once: Android redraws the open screens in the new colours. */
        fun apply(context: Context, choice: ThemeChoice) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, choice.nightMode).apply()
            context.getSystemService(UiModeManager::class.java).setApplicationNightMode(choice.nightMode)
        }

        /** Call before drawing: if the screen is not in the chosen theme yet, switch it. */
        fun ensure(activity: Activity) {
            val wantDark = current(activity) == BLACK
            val isDark = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            if (wantDark != isDark) apply(activity, current(activity))
        }
    }
}
