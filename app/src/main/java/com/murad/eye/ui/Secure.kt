package com.murad.eye.ui

import android.view.Window
import android.view.WindowManager
import com.murad.eye.BuildConfig

/**
 * Blocks screenshots and the recent-apps preview. Only test builds (com.murad.eye.debug)
 * skip it, so their screens can be checked with screenshots; the real app always blocks.
 */
fun Window.protectContent() {
    if (!BuildConfig.DEBUG) addFlags(WindowManager.LayoutParams.FLAG_SECURE)
}
