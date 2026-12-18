package com.ababilx.guard.store

import android.content.ContentValues
import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import java.security.MessageDigest

data class CallRecord(val id: Long, val time: Long, val type: Int, val durationSec: Long, val number: String, val name: String)
data class NotificationRecord(val time: Long, val pkg: String, val title: String, val text: String)

/** Reads and writes the three tables. Text that could be private goes through [Vault]. */
class Stores(private val db: EyeDb) {

    fun saveAccess(events: List<AccessEvent>) = inTransaction {
        events.forEach { e ->
            db.writableDatabase.insert("access", null, ContentValues().apply {
                put("pkg", e.packageName); put("op", e.op); put("category", e.category.name)
                put("time", e.timeMillis); put("state", e.appState)
                put("rejected", if (e.rejected) 1 else 0); put("count", e.count)
            })
        }
    }

    fun accessSince(fromMillis: Long, toMillis: Long = Long.MAX_VALUE, limit: Int = 2_000): List<AccessEvent> =
        db.readableDatabase.query(
            "access", null, "time >= ? AND time < ?", arrayOf(fromMillis.toString(), toMillis.toString()),
            null, null, "time DESC", limit.toString(),
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val category = runCatching { Category.valueOf(c.getString(2)) }.getOrNull() ?: continue
                    add(AccessEvent(c.getString(0), c.getString(1), category, c.getLong(3), c.getString(4), c.getInt(5) == 1, c.getInt(6)))
                }
            }
        }

    fun saveCalls(calls: List<CallRecord>) = inTransaction {
        calls.forEach { r ->
            db.writableDatabase.insert("calls", null, ContentValues().apply {
                put("call_id", r.id); put("time", r.time); put("type", r.type); put("duration", r.durationSec)
                put("number", Vault.seal(r.number)); put("name", Vault.seal(r.name))
            })
        }
    }

    fun newestCallId(): Long =
        db.readableDatabase.rawQuery("SELECT COALESCE(MAX(call_id), 0) FROM calls", null).use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0
        }

    fun calls(limit: Int = 300): List<CallRecord> =
        db.readableDatabase.query("calls", null, null, null, null, null, "time DESC", limit.toString()).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(CallRecord(c.getLong(0), c.getLong(1), c.getInt(2), c.getLong(3), Vault.open(c.getBlob(4)), Vault.open(c.getBlob(5))))
                }
            }
        }

    fun callCount(fromMillis: Long, toMillis: Long): Int = count("calls", fromMillis, toMillis)

    fun saveNotification(r: NotificationRecord, dedupKey: String) {
        db.writableDatabase.insert("notifications", null, ContentValues().apply {
            put("dedup", sha256(dedupKey)); put("time", r.time); put("pkg", r.pkg)
            put("title", Vault.seal(r.title)); put("text", Vault.seal(r.text))
        })
    }

    fun notifications(limit: Int = 300): List<NotificationRecord> =
        db.readableDatabase.query("notifications", arrayOf("time", "pkg", "title", "text"), null, null, null, null, "time DESC", limit.toString())
            .use { c ->
                buildList { while (c.moveToNext()) add(NotificationRecord(c.getLong(0), c.getString(1), Vault.open(c.getBlob(2)), Vault.open(c.getBlob(3)))) }
            }

    fun notificationCountsByApp(fromMillis: Long, toMillis: Long): Map<String, Int> =
        db.readableDatabase.rawQuery(
            "SELECT pkg, COUNT(*) FROM notifications WHERE time >= ? AND time < ? GROUP BY pkg",
            arrayOf(fromMillis.toString(), toMillis.toString()),
        ).use { c -> buildMap { while (c.moveToNext()) put(c.getString(0), c.getInt(1)) } }

    /** Saves a day's screen time (replaces that day's earlier numbers for these apps). */
    fun saveScreenTime(day: String, perApp: Map<String, Long>) = inTransaction {
        perApp.forEach { (pkg, ms) ->
            db.writableDatabase.insertWithOnConflict("screen_time", null, ContentValues().apply {
                put("day", day); put("pkg", pkg); put("ms", ms)
            }, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun screenTime(day: String): Map<String, Long> =
        db.readableDatabase.rawQuery("SELECT pkg, ms FROM screen_time WHERE day = ?", arrayOf(day))
            .use { c -> buildMap { while (c.moveToNext()) put(c.getString(0), c.getLong(1)) } }

    private fun count(table: String, from: Long, to: Long): Int =
        db.readableDatabase.rawQuery("SELECT COUNT(*) FROM $table WHERE time >= ? AND time < ?", arrayOf(from.toString(), to.toString()))
            .use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    private fun inTransaction(block: () -> Unit) {
        val w = db.writableDatabase
        w.beginTransaction()
        try { block(); w.setTransactionSuccessful() } finally { w.endTransaction() }
    }

    /** The dedup key holds message text: store only its hash. */
    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
}
