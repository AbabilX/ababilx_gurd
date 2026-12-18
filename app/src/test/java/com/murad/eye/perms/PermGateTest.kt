package com.murad.eye.perms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermGateTest {

    private fun all(granted: Boolean) = Perm.entries.associateWith { granted }

    @Test
    fun continueOnlyWhenEveryPermissionIsGranted() {
        assertTrue(PermGate.canContinue(all(true)))
        assertFalse(PermGate.canContinue(all(false)))
        assertFalse(PermGate.canContinue(all(true) + (Perm.USAGE_ACCESS to false)))
    }

    @Test
    fun aPermissionWeHaveNoAnswerForCountsAsMissing() {
        assertFalse(PermGate.canContinue(all(true) - Perm.CALL_LOG))
        assertEquals(listOf(Perm.CALL_LOG), PermGate.missing(all(true) - Perm.CALL_LOG))
    }

    @Test
    fun missingKeepsTheScreenOrder() {
        val states = all(true) + (Perm.SYSTEM_LOG to false) + (Perm.NOTIFICATIONS to false)
        assertEquals(listOf(Perm.NOTIFICATIONS, Perm.SYSTEM_LOG), PermGate.missing(states))
    }

    @Test
    fun progressLine() {
        assertEquals("0 of 8 allowed", PermGate.progress(all(false)))
        assertEquals("All 8 allowed", PermGate.progress(all(true)))
    }

    @Test
    fun theComputerCommandGrantsExactlyWhatThePhoneCannot() {
        val cmd = PermGate.adbCommand("com.murad.eye")
        assertTrue(cmd.contains("pm grant com.murad.eye android.permission.DUMP"))
        assertTrue(cmd.contains("pm grant com.murad.eye android.permission.PACKAGE_USAGE_STATS"))
        assertFalse(cmd.contains(";") && cmd.contains("rm "))
    }
}
