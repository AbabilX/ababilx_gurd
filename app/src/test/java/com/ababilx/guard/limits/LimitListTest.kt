package com.ababilx.guard.limits

import org.junit.Assert.assertEquals
import org.junit.Test

class LimitListTest {

    private val min = 60_000L
    private val now = 1_000_000_000L
    private val names = mapOf("yt" to "YouTube", "fb" to "Facebook", "tt" to "TikTok", "ig" to "Instagram")

    @Test
    fun lockedFirstThenLeastTimeLeftThenName() {
        val limits = listOf(
            AppLimit("yt", 60, 0), AppLimit("fb", 30, now + 5 * min), AppLimit("tt", 30, 0), AppLimit("ig", 120, 0),
        )
        val used = mapOf("yt" to 50 * min, "tt" to 0L, "ig" to 10 * min)

        val rows = LimitList.rows(limits, used, now) { names[it] ?: it }

        assertEquals(listOf("fb", "yt", "tt", "ig"), rows.map { it.pkg })
    }

    @Test
    fun readableLines() {
        val rows = LimitList.rows(
            listOf(AppLimit("yt", 60, 0), AppLimit("fb", 30, now + 5 * min), AppLimit("tt", 90, now + min, extensions = 3, extendedUntil = now + 2 * min)),
            mapOf("yt" to 20 * min), now,
        ) { names[it] ?: it }.associateBy { it.pkg }

        assertEquals("1h 00m a day · 40m left", rows.getValue("yt").line)
        assertEquals(false, rows.getValue("yt").locked)
        assertEquals("Locked", rows.getValue("fb").line)
        assertEquals(true, rows.getValue("fb").locked)
        assertEquals("Extra time · 2m left", rows.getValue("tt").line)
    }
}
