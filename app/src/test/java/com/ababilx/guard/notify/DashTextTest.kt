package com.ababilx.guard.notify

import org.junit.Assert.assertEquals
import org.junit.Test

class DashTextTest {

    @Test
    fun headline() {
        assertEquals("No apps running", DashText.headline(0))
        assertEquals("1 app running", DashText.headline(1))
        assertEquals("7 apps running", DashText.headline(7))
    }

    @Test
    fun todayLine() {
        assertEquals("Nothing peeked from the background today", DashText.today(0, 0))
        assertEquals("1 background use today · 1 app", DashText.today(1, 1))
        assertEquals("1,624 background uses today · 15 apps", DashText.today(1624, 15))
    }

    @Test
    fun busiestHourLine() {
        assertEquals("", DashText.peak(IntArray(24)))
        val hours = IntArray(24).also { it[9] = 40; it[21] = 12 }
        assertEquals("Busiest: 09:00 (40)", DashText.peak(hours))
    }

    @Test
    fun screenLine() {
        assertEquals("Screen time 0m", DashText.screen(0, ""))
        assertEquals("Screen time 3h 05m · most: YouTube 1h 10m", DashText.screen(185 * 60_000L, "YouTube 1h 10m"))
    }

    @Test
    fun lockScreenTextNeverNamesApps() {
        assertEquals("AbabilX Guard is watching", DashText.lockScreen())
    }
}
