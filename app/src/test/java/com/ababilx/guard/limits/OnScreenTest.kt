package com.ababilx.guard.limits

import com.ababilx.guard.log.UsageEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnScreenTest {

    private fun e(pkg: String, type: Int, t: Long, screen: String = "Main") = UsageEvent(pkg, screen, type, t)

    @Test
    fun theLastOpenedAppStillOpenIsOnScreen() {
        val events = listOf(e("a", UsageEvent.OPENED, 1), e("a", UsageEvent.CLOSED, 2), e("b", UsageEvent.OPENED, 3))
        assertEquals("b", OnScreen.from(events))
    }

    @Test
    fun closedOrScreenOffMeansNothing() {
        assertNull(OnScreen.from(listOf(e("a", UsageEvent.OPENED, 1), e("a", UsageEvent.CLOSED, 2))))
        assertNull(OnScreen.from(listOf(e("a", UsageEvent.OPENED, 1), e("", UsageEvent.SCREEN_OFF, 2))))
    }

    @Test
    fun outOfOrderEventsAreSortedByTime() {
        assertEquals("a", OnScreen.from(listOf(e("a", UsageEvent.OPENED, 5), e("b", UsageEvent.CLOSED, 4), e("b", UsageEvent.OPENED, 3))))
    }

    @Test
    fun switchingScreensInsideOneAppKeepsIt() {
        // Android closes one screen a moment after opening the next one of the same app.
        val events = listOf(e("a", UsageEvent.OPENED, 1, "List"), e("a", UsageEvent.OPENED, 2, "Detail"), e("a", UsageEvent.CLOSED, 3, "List"))
        assertEquals("a", OnScreen.from(events))
    }

    @Test
    fun nothingKnown() { assertNull(OnScreen.from(emptyList())) }
}
