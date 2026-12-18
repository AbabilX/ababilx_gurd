package com.ababilx.guard.ui

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class DayGroupsTest {

    private val zone = ZoneId.of("Asia/Dhaka")
    private val today = LocalDate.of(2026, 12, 18)
    private fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun labels() {
        assertEquals("Today", DayGroups.label(today, today))
        assertEquals("Yesterday", DayGroups.label(today.minusDays(1), today))
        assertEquals("Tue, 15 Dec", DayGroups.label(LocalDate.of(2026, 12, 15), today))
    }

    @Test
    fun insertsOneHeaderPerDayInOrder() {
        val times = listOf(at(today, 10), at(today, 9), at(today.minusDays(1), 23), at(today.minusDays(3), 8))

        val out = DayGroups.withHeaders(times, { it }, zone, today, { "H:$it" }, { "R:$it" })

        assertEquals(
            listOf("H:Today", "R:${times[0]}", "R:${times[1]}", "H:Yesterday", "R:${times[2]}", "H:Tue, 15 Dec", "R:${times[3]}"),
            out,
        )
    }

    @Test
    fun emptyListGivesNothing() {
        assertEquals(emptyList<String>(), DayGroups.withHeaders(emptyList<Long>(), { it }, zone, today, { it }, { "" }))
    }
}
