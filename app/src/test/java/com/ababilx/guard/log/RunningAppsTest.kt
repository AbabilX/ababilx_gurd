package com.ababilx.guard.log

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunningAppsTest {

    private val lru = """
        ACTIVITY MANAGER LRU PROCESSES (dumpsys activity lru)
          Activities:
          #117: fg       TOP  LCMNFUATI 10489:com.ababilx.guard/u0a1029 act:activities|recents
          #116: cch      LAST --------- 30094:com.ababilx.app/u0a1004 act:activities|recents
          #115: prcl     BFGS ---NFUATI 4553:com.truecaller/u0a906 act:activities|recents
          #113: vis      FGS  ---NFUATI 6663:com.nothing.cardservice/u0a200 act:client
          #112: cch  + 5 CEM  -------T- 6959:com.google.android.webview:sandboxed_process0:org.chromium.X:0/u0a143i986
          #110: cch      CAC  -------T- 31429:com.android.settings/1000 act:activities|recents
          #50: fg       TOP  LCMNFUATI 1000:com.whatsapp/u0a357 act:activities|recents
          #49: svcb     SVC  --------- 1001:com.whatsapp:push/u0a357
          #48: prcp + 1 IMPB -------TI 17549:com.google.android.inputmethod.latin/u0a165 act:treated
          #47: psvc     PER  LCMNFUATI 28061:com.android.bluetooth/1002
        garbage line
    """.trimIndent()

    @Test
    fun cachedAndIsolatedProcessesAreNotRunning() {
        val running = RunningApps.parse(lru)
        assertFalse("com.ababilx.app" in running)
        assertFalse("com.android.settings" in running)
        assertFalse("com.google.android.webview" in running)
    }

    @Test
    fun onScreenVersusBackground() {
        val running = RunningApps.parse(lru)
        assertEquals(RunState.ON_SCREEN, running["com.ababilx.guard"])
        assertEquals(RunState.BACKGROUND, running["com.truecaller"])
        assertEquals(RunState.BACKGROUND, running["com.nothing.cardservice"])
        assertEquals(RunState.BACKGROUND, running["com.google.android.inputmethod.latin"])
    }

    @Test
    fun onScreenWinsWhenOneAppHasSeveralProcesses() {
        assertEquals(RunState.ON_SCREEN, RunningApps.parse(lru)["com.whatsapp"])
    }

    @Test
    fun alwaysOnSystemProcessesAreLeftOut() {
        assertFalse("com.android.bluetooth" in RunningApps.parse(lru))
    }

    @Test
    fun emptyOrDeniedOutputGivesNothing() {
        assertTrue(RunningApps.parse("").isEmpty())
        assertTrue(RunningApps.parse("Permission Denial: can't dump ActivityManager").isEmpty())
    }

    @Test
    fun hourBucketsCountBackgroundUsesOfOneDay() {
        val zone = ZoneId.of("Asia/Dhaka")
        val day = LocalDate.of(2026, 12, 18)
        fun at(h: Int) = day.atTime(h, 30).atZone(zone).toInstant().toEpochMilli()
        val events = listOf(
            AccessEvent("a", "CAMERA", Category.CAMERA, at(9), "bg", false, 3),
            AccessEvent("a", "CAMERA", Category.CAMERA, at(9), "top", false, 5),
            AccessEvent("b", "CAMERA", Category.CAMERA, at(23), "cch", false, 2),
            AccessEvent("b", "CAMERA", Category.CAMERA, at(23), "bg", true, 9),
            AccessEvent("c", "CAMERA", Category.CAMERA, at(10) - 24 * 3_600_000L, "bg", false, 7),
        )

        val buckets = RunningApps.backgroundByHour(events, day, zone)

        assertEquals(24, buckets.size)
        assertEquals(3, buckets[9])
        assertEquals(2, buckets[23])
        assertEquals(5, buckets.sum())
    }
}
