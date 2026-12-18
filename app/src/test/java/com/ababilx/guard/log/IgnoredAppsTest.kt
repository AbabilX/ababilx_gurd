package com.ababilx.guard.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IgnoredAppsTest {

    @Test
    fun ignoresAbabilxAppsAndEye() {
        assertTrue(IgnoredApps.isIgnored("com.ababilx.app"))
        assertTrue(IgnoredApps.isIgnored("com.ababilx.app.local"))
        assertTrue(IgnoredApps.isIgnored("com.ababilx.routinescrapper"))
        assertTrue(IgnoredApps.isIgnored("com.ababilx.guard"))
    }

    @Test
    fun lookalikeNamesAreNotIgnored() {
        assertFalse(IgnoredApps.isIgnored("com.ababilxfake.app"))
        assertFalse(IgnoredApps.isIgnored("evil.com.ababilx.app"))
        assertFalse(IgnoredApps.isIgnored("com.whatsapp"))
    }

    @Test
    fun filterDropsIgnoredEvents() {
        val keep = AccessEvent("com.whatsapp", "CAMERA", Category.CAMERA, 1, "top", false, 1)
        val drop = AccessEvent("com.ababilx.app", "CAMERA", Category.CAMERA, 1, "top", false, 1)

        assertEquals(listOf(keep), IgnoredApps.filter(listOf(keep, drop)))
    }
}
