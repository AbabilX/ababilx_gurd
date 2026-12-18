package com.ababilx.guard.ui

import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeStatsTest {

    private val zone = ZoneId.of("Asia/Dhaka")
    private val day = LocalDate.of(2026, 12, 18)
    private fun at(h: Int) = day.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()
    private fun e(pkg: String, cat: Category, time: Long, state: String = "bg", rejected: Boolean = false, count: Int = 1) =
        AccessEvent(pkg, cat.ops.first(), cat, time, state, rejected, count)

    private val events = listOf(
        e("maps", Category.LOCATION, at(9), count = 30),
        e("maps", Category.LOCATION, at(10), state = "top", count = 50),
        e("chat", Category.CONTACTS, at(11), count = 5),
        e("chat", Category.MICROPHONE, at(12), count = 2),
        e("spy", Category.CAMERA, at(13), rejected = true, count = 99),
        e("old", Category.SMS, at(9) - 86_400_000L, count = 77),
    )

    @Test
    fun usesTodayByKindBiggestFirstBlockedLeftOut() {
        val kinds = HomeStats.byCategory(events, day, zone)

        assertEquals(listOf(Category.LOCATION to 80, Category.CONTACTS to 5, Category.MICROPHONE to 2), kinds)
    }

    @Test
    fun topAppsByBackgroundUseToday() {
        val top = HomeStats.topPeekers(events, day, zone, limit = 2)

        assertEquals(listOf("maps" to 30, "chat" to 7), top)
    }

    @Test
    fun quietDayGivesEmptyLists() {
        assertEquals(emptyList<Pair<Category, Int>>(), HomeStats.byCategory(emptyList(), day, zone))
        assertEquals(emptyList<Pair<String, Int>>(), HomeStats.topPeekers(emptyList(), day, zone, 5))
    }
}
