package com.ababilx.guard.load

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import com.ababilx.guard.notify.NotificationFilter
import com.ababilx.guard.store.CallRecord
import com.ababilx.guard.store.EyeDb
import com.ababilx.guard.store.NotificationRecord
import com.ababilx.guard.store.Stores
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real SQLite + real Keystore on the phone. Runs in the test build (com.ababilx.guard.debug),
 * never in the installed Eye. Run with:
 *   am instrument -w -e class com.ababilx.guard.load.DbLoadTest com.ababilx.guard.debug.test/androidx.test.runner.AndroidJUnitRunner
 * Numbers are 30x a heavy month for one phone.
 */
@RunWith(AndroidJUnit4::class)
class DbLoadTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var db: EyeDb
    private lateinit var stores: Stores
    private val now = System.currentTimeMillis()
    private val day = 24L * 60 * 60 * 1000

    @Before
    fun fresh() {
        db = EyeDb.get(context)
        // Empty the tables; never delete the file under an open connection.
        listOf("access", "calls", "notifications").forEach { db.writableDatabase.execSQL("DELETE FROM $it") }
        stores = Stores(db)
    }

    private fun ms(start: Long) = (System.nanoTime() - start) / 1_000_000
    private fun report(line: String) = Log.i("EyeLoad", line).also { println("EyeLoad $line") }
    private fun count(table: String) = db.readableDatabase.rawQuery("SELECT COUNT(*) FROM $table", null).use { it.moveToFirst(); it.getInt(0) }

    @Test
    fun hundredThousandAccessEventsSavedOnceAndPrunedAt30Days() {
        val events = (0 until 100_000).map { n ->
            val cat = Category.entries[n % Category.entries.size]
            // Half are older than 30 days and must be pruned.
            AccessEvent("com.example.app${n % 400}", cat.ops.first(), cat, now - (n % 60) * day - n, if (n % 2 == 0) "bg" else "top", n % 7 == 0, 1)
        }
        var t = System.nanoTime()
        events.chunked(5_000).forEach(stores::saveAccess)
        report("access insert 100000: ${ms(t)} ms")
        assertEquals(100_000, count("access"))

        t = System.nanoTime()
        events.chunked(5_000).forEach(stores::saveAccess)
        report("access re-insert (dedup) 100000: ${ms(t)} ms")
        assertEquals(100_000, count("access"))

        t = System.nanoTime()
        val page = stores.accessSince(now - 30 * day)
        report("access read newest page (${page.size} rows): ${ms(t)} ms")
        assertEquals(2_000, page.size)
        assertTrue(page.zipWithNext().all { (a, b) -> a.timeMillis >= b.timeMillis })

        t = System.nanoTime()
        db.prune(now)
        val left = count("access")
        report("prune: ${ms(t)} ms, ${100_000 - left} removed, $left kept")
        val expectedLeft = events.count { it.timeMillis >= now - 30 * day }
        assertEquals(expectedLeft, left)
    }

    @Test
    fun twentyThousandEncryptedNotificationsWithFourWritersAndAReader() {
        val writers = Executors.newFixedThreadPool(4)
        val t = System.nanoTime()
        repeat(4) { w ->
            writers.execute {
                for (i in 0 until 5_000) {
                    val n = w * 5_000 + i
                    val r = NotificationRecord(now - n * 1000L, "com.chat$w", "Friend $n", "Message number $n with some text 🙂 " + "x".repeat(n % 300))
                    stores.saveNotification(r, NotificationFilter.dedupKey(r.pkg, r.title, r.text, r.time))
                    if (i % 500 == 0) report("writer $w at $i after ${ms(t)} ms")
                }
            }
        }
        var reads = 0
        while (!writers.isTerminated) {
            assertTrue(stores.notifications(300).all { it.text.startsWith("Message number") })
            reads++
            writers.shutdown()
            writers.awaitTermination(50, TimeUnit.MILLISECONDS)
        }
        report("notifications insert 20000 (4 threads, $reads reads during): ${ms(t)} ms")
        assertEquals(20_000, count("notifications"))

        val r0 = NotificationRecord(now, "com.chat0", "Friend 0", "Message number 0 with some text 🙂 ")
        stores.saveNotification(r0, NotificationFilter.dedupKey(r0.pkg, r0.title, r0.text, r0.time))
        assertEquals("same notification again is not saved twice", 20_000, count("notifications"))

        val t2 = System.nanoTime()
        val shown = stores.notifications(300)
        report("notifications read+decrypt 300: ${ms(t2)} ms")
        assertEquals(300, shown.size)
        assertTrue(shown.first().title.startsWith("Friend"))

        val raw = db.readableDatabase.rawQuery("SELECT text FROM notifications LIMIT 1", null).use { it.moveToFirst(); String(it.getBlob(0), Charsets.ISO_8859_1) }
        assertTrue("text must be stored encrypted", !raw.contains("Message number"))
    }

    @Test
    fun tenThousandCallsSavedOnce() {
        val calls = (1..10_000).map { CallRecord(it.toLong(), now - it * 60_000L, 1 + it % 3, (it % 600).toLong(), "+8801712${"%06d".format(it)}", "Person $it") }
        val t = System.nanoTime()
        stores.saveCalls(calls)
        stores.saveCalls(calls)
        report("calls insert 10000 (+ repeat): ${ms(t)} ms")
        assertEquals(10_000, count("calls"))
        assertEquals(10_000L, stores.newestCallId())
        val t2 = System.nanoTime()
        val shown = stores.calls(300)
        report("calls read+decrypt 300: ${ms(t2)} ms")
        assertEquals("newest call first", "+8801712000001", shown.first().number)
        val size = context.getDatabasePath("eye.db").length() / 1024
        report("db file size: $size KiB")
    }
}
