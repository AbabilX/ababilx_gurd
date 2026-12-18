package com.ababilx.guard.limits

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LimitRulesTest {

    private val min = 60_000L
    private val now = 1_000_000_000L
    private val day = 24 * 60 * min

    @Test
    fun underTheLimitShowsTimeLeft() {
        val s = LimitRules.state(limitMinutes = 60, usedMs = 20 * min, lockedUntil = 0, now = now)
        assertEquals(LimitState.Open(40 * min), s)
    }

    @Test
    fun reachingTheLimitLocksFor24Hours() {
        val s = LimitRules.state(60, 60 * min, 0, now)
        assertEquals(LimitState.Locked(now + day, justNow = true), s)
    }

    @Test
    fun aLockLastsItsFull24HoursEvenAfterMidnight() {
        // Screen time resets at midnight; the lock must not.
        val s = LimitRules.state(60, usedMs = 0, lockedUntil = now + 5 * min, now = now)
        assertEquals(LimitState.Locked(now + 5 * min, justNow = false), s)
    }

    @Test
    fun afterTheLockEndsItOpensAgain() {
        val s = LimitRules.state(60, usedMs = 5 * min, lockedUntil = now - 1, now = now)
        assertEquals(LimitState.Open(55 * min), s)
    }

    @Test
    fun noLimitNeverLocks() {
        assertEquals(LimitState.NoLimit, LimitRules.state(0, 10 * day, 0, now))
    }

    @Test
    fun aLockedAppsLimitCannotBeRemovedOrRaised() {
        val locked = now + day
        assertFalse(LimitRules.canChange(currentMinutes = 60, newMinutes = 0, lockedUntil = locked, now = now))
        assertFalse(LimitRules.canChange(60, 120, locked, now))
        assertTrue("tightening is always fine", LimitRules.canChange(60, 30, locked, now))
        assertTrue(LimitRules.canChange(60, 0, lockedUntil = 0, now = now))
    }

    @Test
    fun onlySensibleLimits() {
        assertTrue(LimitRules.validMinutes(15)); assertTrue(LimitRules.validMinutes(12 * 60))
        assertFalse(LimitRules.validMinutes(4)); assertFalse(LimitRules.validMinutes(25 * 60)); assertFalse(LimitRules.validMinutes(-1))
    }

    @Test
    fun guardAndThePhoneItselfCanNeverBeLimited() {
        assertFalse(LimitRules.canLimit("com.ababilx.guard"))
        assertFalse(LimitRules.canLimit("com.android.settings"))
        assertFalse(LimitRules.canLimit("com.android.systemui"))
        assertFalse(LimitRules.canLimit("com.google.android.dialer"))
        assertTrue(LimitRules.canLimit("com.google.android.youtube"))
    }
}
