package com.ababilx.guard.adb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SelfGrantRulesTest {

    @Test
    fun pairingCodeIsSixDigits() {
        assertEquals("482913", SelfGrantRules.code("482913"))
        assertEquals("482913", SelfGrantRules.code(" 482 913 "))
        assertNull(SelfGrantRules.code("48291"))
        assertNull(SelfGrantRules.code("4829134"))
        assertNull(SelfGrantRules.code("48a913"))
        assertNull(SelfGrantRules.code(""))
    }

    @Test
    fun commandGrantsExactlyTheTwoPermissionsAndMarksSuccess() {
        val cmd = SelfGrantRules.command("com.ababilx.guard")
        assertEquals(
            "pm grant com.ababilx.guard android.permission.DUMP && " +
                "pm grant com.ababilx.guard android.permission.PACKAGE_USAGE_STATS && echo GUARD_GRANTED",
            cmd,
        )
    }

    @Test
    fun aPackageNameThatCouldInjectShellIsRefused() {
        assertNull(SelfGrantRules.commandOrNull("com.ababilx.guard; rm -rf /"))
        assertNull(SelfGrantRules.commandOrNull("com.ababilx.guard && reboot"))
        assertNull(SelfGrantRules.commandOrNull("\$(id)"))
    }

    @Test
    fun successOnlyWhenTheMarkerComesBack() {
        assertTrue(SelfGrantRules.succeeded("GUARD_GRANTED\n"))
        assertFalse(SelfGrantRules.succeeded("Exception occurred while executing 'grant'"))
        assertFalse(SelfGrantRules.succeeded(""))
    }
}
