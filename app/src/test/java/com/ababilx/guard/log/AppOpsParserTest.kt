package com.ababilx.guard.log

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppOpsParserTest {

    private val zone = ZoneId.of("Asia/Dhaka")

    private fun millis(text: String): Long =
        LocalDateTime.parse(text.replace(' ', 'T')).atZone(zone).toInstant().toEpochMilli()

    private val perPackageDump = """
        Uid u0a357:
            Package com.whatsapp:
              COARSE_LOCATION (allow):
                null=[
                  Access: [top-s] 2026-12-16 22:37:53.863 (-1d18h40m15s309ms)
                  Reject: [bg-s]2026-12-16 23:02:17.928 (-1d18h15m51s244ms)
                ]
              VIBRATE (allow):
                null=[
                  Access: [top-s] 2026-12-17 23:23:04.511 (-17h55m4s661ms) duration=+33ms
                ]
              READ_CONTACTS (allow):
                null=[
                  Access: [bg-s] 2026-12-18 17:04:27.531 (-13m41s641ms)
                ]
            Package com.truecaller:
              READ_CALL_LOG (allow):
                null=[
                  Access: [fgsvc-s] 2026-12-18 09:00:00.000 (-8h)
                ]
    """.trimIndent()

    private val hourlyTable = """
        ----Location, Microphone, and Camera App Ops (Last 1 Hour)----

        UID|PACKAGE_NAME|DEVICE_ID|OP_NAME|ATTRIBUTION_TAG|ACCESS_TIME|ACCESS_COUNTS|REJECT_COUNTS|DURATION|UID_STATE|OP_FLAGS|ATTRIBUTION_CHAIN_ID|ATTRIBUTION_FLAGS
        10150|com.google.android.as|default:0|CAMERA|null|2026-12-18 17:17:42.394|1|0|0|fg|s|-1|0
        10976|com.grabtaxi.passenger|default:0|FINE_LOCATION|null|2026-12-18 17:06:05.115|0|6|0|cch|s|-1|0
        10163|com.google.android.apps.maps|default:0|VIBRATE|null|2026-12-18 17:07:54.755|3|0|0|bg|s|-1|0
    """.trimIndent()

    @Test
    fun readsTrackedOpsFromPerPackageSection() {
        val events = AppOpsParser.parse(perPackageDump, zone)

        assertEquals(4, events.size)
        val contacts = events.single { it.op == "READ_CONTACTS" }
        assertEquals("com.whatsapp", contacts.packageName)
        assertEquals(Category.CONTACTS, contacts.category)
        assertEquals(millis("2026-12-18 17:04:27.531"), contacts.timeMillis)
        assertTrue(contacts.inBackground)
        assertFalse(contacts.rejected)
    }

    @Test
    fun readsRejectLineWithoutSpaceAfterState() {
        val events = AppOpsParser.parse(perPackageDump, zone)

        val reject = events.single { it.rejected }
        assertEquals("COARSE_LOCATION", reject.op)
        assertEquals("bg", reject.appState)
        assertEquals(millis("2026-12-16 23:02:17.928"), reject.timeMillis)
    }

    @Test
    fun skipsOpsWeDoNotTrack() {
        val events = AppOpsParser.parse(perPackageDump, zone)

        assertTrue(events.none { it.op == "VIBRATE" })
    }

    @Test
    fun packageChangesBetweenSections() {
        val events = AppOpsParser.parse(perPackageDump, zone)

        val callLog = events.single { it.op == "READ_CALL_LOG" }
        assertEquals("com.truecaller", callLog.packageName)
        assertTrue(callLog.inBackground)
    }

    @Test
    fun readsHourlyTableWithCounts() {
        val events = AppOpsParser.parse(hourlyTable, zone)

        assertEquals(2, events.size)
        val camera = events.single { it.op == "CAMERA" }
        assertEquals("com.google.android.as", camera.packageName)
        assertEquals(1, camera.count)
        assertFalse(camera.rejected)

        val blocked = events.single { it.op == "FINE_LOCATION" }
        assertTrue(blocked.rejected)
        assertEquals(6, blocked.count)
        assertTrue(blocked.inBackground)
    }

    @Test
    fun garbageInputGivesNoEvents() {
        assertTrue(AppOpsParser.parse("", zone).isEmpty())
        assertTrue(AppOpsParser.parse("Permission Denial: can't dump AppOps", zone).isEmpty())
        assertTrue(AppOpsParser.parse("Access: [top-s] not-a-date", zone).isEmpty())
        assertTrue(AppOpsParser.parse("1|2|3|CAMERA|x|bad|1|0|0|fg", zone).isEmpty())
    }
}
