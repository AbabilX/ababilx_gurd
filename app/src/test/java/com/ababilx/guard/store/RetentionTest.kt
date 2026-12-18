package com.ababilx.guard.store

import com.ababilx.guard.notify.NotificationFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetentionTest {

    @Test
    fun cutoffIsThirtyDaysBack() {
        val now = 100L * 24 * 60 * 60 * 1000
        assertEquals(now - 30L * 24 * 60 * 60 * 1000, Retention.cutoff(now))
    }

    @Test
    fun skipsEyeItselfAndEmptyOrOngoingNotifications() {
        assertFalse(NotificationFilter.keep("com.ababilx.guard", "t", "x", ongoing = false, groupSummary = false))
        assertFalse(NotificationFilter.keep("com.whatsapp", "", "", ongoing = false, groupSummary = false))
        assertFalse(NotificationFilter.keep("com.spotify.music", "Song", "Artist", ongoing = true, groupSummary = false))
        assertFalse(NotificationFilter.keep("com.whatsapp", "2 new", "x", ongoing = false, groupSummary = true))
        assertTrue(NotificationFilter.keep("com.whatsapp", "Ali", "hi", ongoing = false, groupSummary = false))
    }

    @Test
    fun longTextIsTrimmed() {
        val long = "a".repeat(10_000)
        assertEquals(NotificationFilter.MAX_TEXT, NotificationFilter.clip(long).length)
        assertEquals("short", NotificationFilter.clip("short"))
    }

    @Test
    fun sameNotificationPostedTwiceIsOneRow() {
        val a = NotificationFilter.dedupKey("com.whatsapp", "Ali", "hi", 1_000L)
        val b = NotificationFilter.dedupKey("com.whatsapp", "Ali", "hi", 1_500L)
        val c = NotificationFilter.dedupKey("com.whatsapp", "Ali", "hi", 70_000L)
        assertEquals(a, b)
        assertTrue(a != c)
    }
}
