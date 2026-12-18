package com.ababilx.guard.ui

import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import com.ababilx.guard.store.CallRecord
import com.ababilx.guard.store.NotificationRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltersTest {

    private val now = 100L * 24 * 60 * 60 * 1000
    private val hour = 60L * 60 * 1000
    private val labels = mapOf("com.whatsapp" to "WhatsApp", "com.truecaller" to "Truecaller")
    private val label: (String) -> String = { labels[it] ?: it }

    private fun access(pkg: String, cat: Category, ago: Long, state: String = "top", rejected: Boolean = false) =
        AccessEvent(pkg, cat.ops.first(), cat, now - ago, state, rejected, 1)

    @Test
    fun defaultFilterKeepsEverythingInThirtyDays() {
        val f = Filters()
        assertTrue(f.matches(access("com.whatsapp", Category.CAMERA, hour), now, label))
        assertFalse(f.matches(access("com.whatsapp", Category.CAMERA, 31 * 24 * hour), now, label))
    }

    @Test
    fun categoryFilter() {
        val f = Filters(category = Category.LOCATION)
        assertTrue(f.matches(access("com.whatsapp", Category.LOCATION, hour), now, label))
        assertFalse(f.matches(access("com.whatsapp", Category.CAMERA, hour), now, label))
    }

    @Test
    fun backgroundOnlySkipsForegroundAndBlocked() {
        val f = Filters(backgroundOnly = true)
        assertTrue(f.matches(access("com.whatsapp", Category.CAMERA, hour, state = "bg"), now, label))
        assertFalse(f.matches(access("com.whatsapp", Category.CAMERA, hour, state = "top"), now, label))
        assertFalse(f.matches(access("com.whatsapp", Category.CAMERA, hour, state = "bg", rejected = true), now, label))
    }

    @Test
    fun timeRanges() {
        val today = Filters(range = Range.TODAY)
        assertTrue(today.matches(access("a", Category.CAMERA, hour), now, label))
        assertFalse(today.matches(access("a", Category.CAMERA, 25 * hour), now, label))
        val week = Filters(range = Range.WEEK)
        assertTrue(week.matches(access("a", Category.CAMERA, 6 * 24 * hour), now, label))
        assertFalse(week.matches(access("a", Category.CAMERA, 8 * 24 * hour), now, label))
    }

    @Test
    fun searchMatchesAppNameOrPackageIgnoringCase() {
        assertTrue(Filters(search = "whats").matches(access("com.whatsapp", Category.CAMERA, hour), now, label))
        assertTrue(Filters(search = "COM.TRUE").matches(access("com.truecaller", Category.CAMERA, hour), now, label))
        assertFalse(Filters(search = "zoom").matches(access("com.whatsapp", Category.CAMERA, hour), now, label))
        assertTrue(Filters(search = "  ").matches(access("com.whatsapp", Category.CAMERA, hour), now, label))
    }

    @Test
    fun callFilters() {
        val missed = CallRecord(1, now - hour, 3, 0, "+8801711000000", "Ali")
        val incoming = CallRecord(2, now - hour, 1, 30, "+8801711000001", "")
        assertTrue(Filters(callKind = CallKind.MISSED).matchesCall(missed, now))
        assertFalse(Filters(callKind = CallKind.MISSED).matchesCall(incoming, now))
        assertTrue(Filters(search = "ali").matchesCall(missed, now))
        assertTrue(Filters(search = "000001").matchesCall(incoming, now))
        assertFalse(Filters(search = "bob").matchesCall(incoming, now))
    }

    @Test
    fun notificationSearchLooksInAppTitleAndText() {
        val n = NotificationRecord(now - hour, "com.whatsapp", "Ali", "Your OTP is 1234")
        assertTrue(Filters(search = "otp").matchesNotification(n, now, label))
        assertTrue(Filters(search = "whatsapp").matchesNotification(n, now, label))
        assertTrue(Filters(search = "ali").matchesNotification(n, now, label))
        assertFalse(Filters(search = "bank").matchesNotification(n, now, label))
        assertFalse(Filters(range = Range.TODAY).matchesNotification(n.copy(time = now - 30 * hour), now, label))
    }

    @Test
    fun activeCountForTheFilterBadge() {
        assertEquals(0, Filters().activeCount)
        assertEquals(3, Filters(category = Category.SMS, backgroundOnly = true, range = Range.TODAY).activeCount)
    }
}
