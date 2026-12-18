package com.ababilx.guard.summary

import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailySummaryTest {

    private val zone = ZoneId.of("Asia/Dhaka")
    private val day = LocalDate.of(2026, 12, 18)

    private fun at(hour: Int, minute: Int): Long =
        day.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun event(
        pkg: String,
        op: String,
        time: Long,
        state: String = "top",
        rejected: Boolean = false,
        count: Int = 1,
    ) = AccessEvent(pkg, op, Category.forOp(op)!!, time, state, rejected, count)

    private val labels = mapOf("com.whatsapp" to "WhatsApp")

    @Test
    fun groupsByAppAndCategoryWithBackgroundCount() {
        val events = listOf(
            event("com.whatsapp", "FINE_LOCATION", at(9, 0)),
            event("com.whatsapp", "COARSE_LOCATION", at(21, 30), state = "bg"),
            event("com.whatsapp", "READ_CONTACTS", at(10, 0)),
        )

        val text = DailySummary.build(day, events, zone, DayCounts()) { labels[it] ?: it }

        assertTrue(text.contains("| WhatsApp | Location | 2 | 1 | 21:30 |"))
        assertTrue(text.contains("| WhatsApp | Contacts | 1 | 0 | 10:00 |"))
    }

    @Test
    fun backgroundRowsComeFirst() {
        val events = listOf(
            event("a.app", "CAMERA", at(8, 0)),
            event("b.app", "RECORD_AUDIO", at(8, 0), state = "bg"),
        )

        val text = DailySummary.build(day, events, zone, DayCounts()) { it }

        assertTrue(text.indexOf("b.app") < text.indexOf("a.app"))
    }

    @Test
    fun onlyCountsThatDayAndSkipsRejected() {
        val yesterday = at(1, 0) - 24 * 60 * 60 * 1000L
        val events = listOf(
            event("a.app", "CAMERA", yesterday),
            event("a.app", "CAMERA", at(12, 0), rejected = true),
        )

        val text = DailySummary.build(day, events, zone, DayCounts()) { it }

        assertFalse(text.contains("| a.app |"))
        assertTrue(text.contains("No app used"))
    }

    @Test
    fun pipesInAppNamesCannotBreakTheTable() {
        val events = listOf(event("evil.app", "CAMERA", at(12, 0)))

        val text = DailySummary.build(day, events, zone, DayCounts()) { "Bad | Name\nX" }

        assertTrue(text.contains("| Bad / Name X | Camera |"))
    }

    @Test
    fun longTablesAreCut() {
        val events = (1..80).map { event("app$it", "CAMERA", at(12, 0)) }

        val text = DailySummary.build(day, events, zone, DayCounts()) { it }

        assertEquals(DailySummary.MAX_ROWS, text.lines().count { it.startsWith("| app") })
        assertTrue(text.contains("and 20 more"))
    }

    @Test
    fun countsOnlyNeverContentForCallsAndNotifications() {
        val counts = DayCounts(calls = 12, notificationsByApp = mapOf("com.whatsapp" to 80))

        val text = DailySummary.build(day, emptyList(), zone, counts) { labels[it] ?: it }

        assertTrue(text.contains("Calls: 12"))
        assertTrue(text.contains("| WhatsApp | 80 |"))
    }

    @Test
    fun screenTimeSectionWithTotalAndBiggestApps() {
        val counts = DayCounts(screenTime = mapOf("com.whatsapp" to 185 * 60_000L, "b.app" to 12 * 60_000L))

        val text = DailySummary.build(day, emptyList(), zone, counts) { labels[it] ?: it }

        assertTrue(text.contains("Screen time: 3h 17m"))
        assertTrue(text.indexOf("| WhatsApp | 3h 05m |") < text.indexOf("| b.app | 12m |"))
    }

    @Test
    fun eventIdIsStablePerDay() {
        assertEquals("eye-daily-2026-12-18", DailySummary.eventId(day))
    }
}
