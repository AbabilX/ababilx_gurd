package com.ababilx.guard.ui

import android.view.Window
import android.view.WindowManager
import com.ababilx.guard.BuildConfig

/**
 * Blocks screenshots and the recent-apps preview. Only test builds (com.ababilx.guard.debug)
 * skip it, so their screens can be checked with screenshots; the real app always blocks.
 */
fun Window.protectContent() {
    if (!BuildConfig.DEBUG) addFlags(WindowManager.LayoutParams.FLAG_SECURE)
}
