package com.ababilx.guard.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.LinearInterpolator

/** Spins the header radar while Guard is scanning; it settles when the scan is done. */
class RadarSweep(private val view: View) {

    private val spin = ObjectAnimator.ofFloat(view, View.ROTATION, 0f, 360f).apply {
        duration = 1_600
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
    }

    fun start() {
        if (!spin.isRunning) spin.start()
    }

    fun stop() {
        spin.cancel()
        view.animate().rotation(0f).setDuration(300).start()
    }
}
