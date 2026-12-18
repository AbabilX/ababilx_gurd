package com.ababilx.guard.summary

import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportOptionsTest {

    private val zone = ZoneId.of("Asia/Dhaka")
    private val day = LocalDate.of(2026, 12, 18)
    private val at9 = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
    private val events = listOf(AccessEvent("a.app", "CAMERA", Category.CAMERA, at9, "bg", false, 1))
    private val counts = DayCounts(calls = 4, notificationsByApp = mapOf("chat" to 9), screenTime = mapOf("video" to 3_600_000L))

    private fun build(o: ReportOptions) = DailySummary.build(day, events, zone, counts, o) { it }

    @Test
    fun everythingByDefault() {
        val text = build(ReportOptions())
        assertTrue(text.contains("| a.app | Camera |"))
        assertTrue(text.contains("Screen time: 1h 00m"))
        assertTrue(text.contains("Calls: 4"))
        assertTrue(text.contains("| chat | 9 |"))
    }

    @Test
    fun unchosenSectionsAreLeftOut() {
        val text = build(ReportOptions(apps = false, screenTime = false, calls = false, notifications = true))
        assertFalse(text.contains("a.app"))
        assertFalse(text.contains("Screen time"))
        assertFalse(text.contains("Calls:"))
        assertTrue(text.contains("| chat | 9 |"))
    }

    @Test
    fun nothingChosenMeansNothingToSend() {
        assertTrue(ReportOptions(apps = false, screenTime = false, calls = false, notifications = false).sendsNothing)
        assertFalse(ReportOptions().sendsNothing)
    }

    @Test
    fun nextSendTimeIsTodayOrTomorrow() {
        val o = ReportOptions(time = LocalTime.of(8, 30))
        val before = ZonedDateTime.of(day.atTime(7, 0), zone)
        val after = ZonedDateTime.of(day.atTime(9, 0), zone)
        assertEquals(ZonedDateTime.of(day.atTime(8, 30), zone), o.nextSend(before))
        assertEquals(ZonedDateTime.of(day.plusDays(1).atTime(8, 30), zone), o.nextSend(after))
    }

    @Test
    fun morningReportCoversYesterdayEveningCoversToday() {
        assertEquals(day.minusDays(1), ReportOptions(time = LocalTime.of(8, 0)).dayFor(ZonedDateTime.of(day.atTime(8, 0), zone)))
        assertEquals(day, ReportOptions(time = LocalTime.of(23, 58)).dayFor(ZonedDateTime.of(day.atTime(23, 58), zone)))
    }

    @Test
    fun summaryLineForSettings() {
        assertEquals("Apps, screen time, calls, notifications · 23:58", ReportOptions().describe())
        assertEquals("Screen time · 08:05", ReportOptions(apps = false, calls = false, notifications = false, time = LocalTime.of(8, 5)).describe())
        assertEquals("Nothing chosen", ReportOptions(false, false, false, false).describe())
    }
}
