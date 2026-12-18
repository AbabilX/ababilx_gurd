package com.ababilx.guard.load

import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.AppOpsParser
import com.ababilx.guard.log.Category
import com.ababilx.guard.log.IgnoredApps
import com.ababilx.guard.summary.DailySummary
import com.ababilx.guard.summary.DayCounts
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Load test. Runs only with EYE_LOAD=1:
 *   EYE_LOAD=1 ./gradlew :app:testDebugUnitTest --tests '*ParserLoadTest*'
 * The real dump on the phone is ~97k lines from ~420 apps; this uses ~10x that.
 */
class ParserLoadTest {

    private val zone = ZoneId.of("Asia/Dhaka")
    private val apps = 4_000
    private val trackedOps = listOf("FINE_LOCATION", "RECORD_AUDIO", "CAMERA", "READ_CONTACTS", "READ_SMS", "READ_CALL_LOG", "READ_CLIPBOARD", "ACCESS_NOTIFICATIONS")
    private val noiseOps = listOf("VIBRATE", "WAKE_LOCK", "WRITE_CLIPBOARD", "POST_NOTIFICATION")
    private val states = listOf("top", "fg", "fgsvc", "bg", "cch")

    private fun pkg(i: Int) = if (i % 50 == 0) "com.ababilx.app$i" else "com.example.app$i"

    /** Independent of IgnoredApps, so a broken ignore list is caught. */
    private fun ours(p: String) = p.startsWith("com.ababilx.")

    /** Builds a dump shaped like the phone's, and returns it with the number of events it must yield. */
    private fun bigDump(): Pair<String, Int> {
        val sb = StringBuilder()
        var expected = 0
        for (i in 0 until apps) {
            sb.append("  Uid u0a$i:\n    Package ${pkg(i)}:\n")
            for (op in trackedOps + noiseOps) {
                sb.append("      $op (allow): \n        null=[\n")
                states.forEachIndexed { s, state ->
                    val minute = (i + s) % 60
                    sb.append("          Access: [$state-s] 2026-12-18 10:${"%02d".format(minute)}:00.000 (-1h)\n")
                    sb.append("          Reject: [$state-s]2026-12-18 11:${"%02d".format(minute)}:00.000 (-1h)\n")
                    if (op in trackedOps && !ours(pkg(i))) expected += 2
                }
                sb.append("        ]\n")
            }
        }
        sb.append("UID|PACKAGE_NAME|DEVICE_ID|OP_NAME|ATTRIBUTION_TAG|ACCESS_TIME|ACCESS_COUNTS|REJECT_COUNTS|DURATION|UID_STATE|OP_FLAGS|ATTRIBUTION_CHAIN_ID|ATTRIBUTION_FLAGS\n")
        for (i in 0 until 50_000) {
            val p = pkg(i % apps)
            sb.append("1|$p|default:0|CAMERA|null|2026-12-18 12:00:00.000|3|1|0|bg|s|-1|0\n")
            if (!ours(p)) expected += 2
        }
        sb.append("Uid garbage line | with | pipes\nAccess: [top-s] broken\n")
        return sb.toString() to expected
    }

    @Test
    fun parsesTenTimesTheRealDump() {
        assumeTrue(System.getenv("EYE_LOAD") == "1")
        val (dump, expected) = bigDump()
        val lines = dump.count { it == '\n' }

        val times = (1..5).map {
            val start = System.nanoTime()
            val events = IgnoredApps.filter(AppOpsParser.parse(dump, zone))
            assertEquals(expected, events.size)
            assertTrue(events.none { ours(it.packageName) })
            (System.nanoTime() - start) / 1_000_000
        }.sorted()

        println("LOAD parser: $lines lines, $expected events, ms min=${times.first()} median=${times[2]} max=${times.last()}")
        assertTrue("parse too slow: ${times[2]} ms", times[2] < 10_000)
    }

    @Test
    fun summaryOfTwoHundredThousandEvents() {
        assumeTrue(System.getenv("EYE_LOAD") == "1")
        val day = LocalDate.of(2026, 12, 18)
        val base = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val events = (0 until 200_000).map { n ->
            val cat = Category.entries[n % Category.entries.size]
            AccessEvent("com.example.app${n % 3_000}", cat.ops.first(), cat, base + (n % 86_400) * 1000L, if (n % 3 == 0) "bg" else "top", n % 11 == 0, 1)
        }
        val counts = DayCounts(calls = 500, notificationsByApp = (0 until 1_000).associate { "com.example.app$it" to it })

        val start = System.nanoTime()
        val text = DailySummary.build(day, events, zone, counts) { "App ${it.takeLast(6)}" }
        val ms = (System.nanoTime() - start) / 1_000_000

        val bytes = text.toByteArray().size
        println("LOAD summary: 200000 events -> $bytes bytes in $ms ms")
        assertTrue("webhook limit is 64 KiB, got $bytes", bytes < 60 * 1024)
        assertEquals(DailySummary.MAX_ROWS, text.lines().count { it.startsWith("| App ") && !it.startsWith("| App | What") && it.count { c -> c == '|' } == 6 })
        assertTrue(ms < 10_000)
    }
}
