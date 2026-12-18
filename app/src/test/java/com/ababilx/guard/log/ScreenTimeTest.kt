package com.ababilx.guard.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTimeTest {

    private val start = 1_000_000L
    private val min = 60_000L
    private fun open(pkg: String, at: Long, screen: String = "Main") = UsageEvent(pkg, screen, UsageEvent.OPENED, at)
    private fun close(pkg: String, at: Long, screen: String = "Main") = UsageEvent(pkg, screen, UsageEvent.CLOSED, at)

    @Test
    fun openThenCloseCounts() {
        val t = ScreenTime.perApp(listOf(open("chat", start + 1 * min), close("chat", start + 11 * min)), start, start + 60 * min)
        assertEquals(10 * min, t["chat"])
    }

    @Test
    fun stillOpenCountsUntilNow() {
        val t = ScreenTime.perApp(listOf(open("chat", start + 50 * min)), start, start + 60 * min)
        assertEquals(10 * min, t["chat"])
    }

    @Test
    fun openBeforeMidnightCountsFromDayStart() {
        val t = ScreenTime.perApp(listOf(close("chat", start + 5 * min)), start, start + 60 * min)
        assertEquals(5 * min, t["chat"])
    }

    @Test
    fun twoScreensOfOneAppDoNotCountTwice() {
        val events = listOf(
            open("chat", start, "List"), open("chat", start + 2 * min, "Thread"),
            close("chat", start + 3 * min, "List"), close("chat", start + 8 * min, "Thread"),
        )
        assertEquals(8 * min, ScreenTime.perApp(events, start, start + 60 * min)["chat"])
    }

    @Test
    fun screenOffEndsEverything() {
        val events = listOf(open("video", start), UsageEvent("", "", UsageEvent.SCREEN_OFF, start + 20 * min), close("video", start + 40 * min))
        assertEquals(20 * min, ScreenTime.perApp(events, start, start + 60 * min)["video"])
    }

    @Test
    fun switchingAppsSplitsTime() {
        val events = listOf(open("a", start), close("a", start + 4 * min), open("b", start + 4 * min), close("b", start + 9 * min))
        val t = ScreenTime.perApp(events, start, start + 60 * min)
        assertEquals(4 * min, t["a"]); assertEquals(5 * min, t["b"])
    }

    @Test
    fun noEventsNoTime() {
        assertTrue(ScreenTime.perApp(emptyList(), start, start + min).isEmpty())
    }

    @Test
    fun readableDurations() {
        assertEquals("0m", ScreenTime.format(0))
        assertEquals("45s", ScreenTime.format(45_000))
        assertEquals("12m", ScreenTime.format(12 * min + 30_000))
        assertEquals("3h 05m", ScreenTime.format(185 * min))
    }

    @Test
    fun todayLine() {
        assertEquals("Not used today", ScreenTime.formatToday(null))
        assertEquals("Not used today", ScreenTime.formatToday(0))
        assertEquals("12m today", ScreenTime.formatToday(12 * min))
    }
}
