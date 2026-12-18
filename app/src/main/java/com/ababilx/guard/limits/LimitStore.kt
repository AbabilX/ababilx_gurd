package com.ababilx.guard.limits

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.ababilx.guard.store.EyeDb

data class AppLimit(val pkg: String, val minutes: Int, val lockedUntil: Long, val extensions: Int = 0, val extendedUntil: Long = 0)

/** Saved daily limits and running locks. Every write goes through [LimitRules]. */
class LimitStore(context: Context) {

    private val db = EyeDb.get(context)

    fun all(): Map<String, AppLimit> =
        db.readableDatabase.rawQuery("SELECT pkg, minutes, locked_until, extensions, extended_until FROM app_limits", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), AppLimit(c.getString(0), c.getInt(1), c.getLong(2), c.getInt(3), c.getLong(4))) }
        }

    fun get(pkg: String): AppLimit? = all()[pkg]

    /** 0 minutes = remove. Refused (false) when the rules say no, e.g. raising a locked app's limit. */
    fun set(pkg: String, minutes: Int, now: Long): Boolean {
        if (!LimitRules.canLimit(pkg)) return false
        val current = get(pkg)
        if (!LimitRules.canChange(current?.minutes ?: 0, minutes, current?.lockedUntil ?: 0, now)) return false
        if (minutes == 0) {
            db.writableDatabase.delete("app_limits", "pkg = ?", arrayOf(pkg))
            return true
        }
        if (!LimitRules.validMinutes(minutes)) return false
        db.writableDatabase.insertWithOnConflict("app_limits", null, ContentValues().apply {
            put("pkg", pkg); put("minutes", minutes); put("locked_until", current?.lockedUntil ?: 0)
            put("extensions", current?.extensions ?: 0); put("extended_until", current?.extendedUntil ?: 0)
        }, SQLiteDatabase.CONFLICT_REPLACE)
        return true
    }

    /** A new 24-hour lock starts with all 10 extensions available again. */
    fun lock(pkg: String, until: Long) {
        db.writableDatabase.update("app_limits", ContentValues().apply {
            put("locked_until", until); put("extensions", 0); put("extended_until", 0)
        }, "pkg = ?", arrayOf(pkg))
    }

    /**
     * "+5 minutes". One guarded UPDATE, so two quick taps can never go past 10.
     * Returns how many are left after this one, or -1 when none were left.
     */
    fun extend(pkg: String, now: Long): Int {
        val changed = db.writableDatabase.compileStatement(
            "UPDATE app_limits SET extensions = extensions + 1, extended_until = ? WHERE pkg = ? AND extensions < ?",
        ).run {
            bindLong(1, now + LimitRules.EXTENSION_MS); bindString(2, pkg); bindLong(3, LimitRules.MAX_EXTENSIONS.toLong())
            executeUpdateDelete()
        }
        if (changed == 0) return -1
        return LimitRules.extensionsLeft(get(pkg)?.extensions ?: LimitRules.MAX_EXTENSIONS)
    }
}
