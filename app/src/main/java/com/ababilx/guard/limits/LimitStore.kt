package com.ababilx.guard.limits

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.ababilx.guard.store.EyeDb

data class AppLimit(val pkg: String, val minutes: Int, val lockedUntil: Long)

/** Saved daily limits and running locks. Every write goes through [LimitRules]. */
class LimitStore(context: Context) {

    private val db = EyeDb.get(context)

    fun all(): Map<String, AppLimit> =
        db.readableDatabase.rawQuery("SELECT pkg, minutes, locked_until FROM app_limits", null).use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), AppLimit(c.getString(0), c.getInt(1), c.getLong(2))) }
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
        }, SQLiteDatabase.CONFLICT_REPLACE)
        return true
    }

    fun lock(pkg: String, until: Long) {
        db.writableDatabase.update("app_limits", ContentValues().apply { put("locked_until", until) }, "pkg = ?", arrayOf(pkg))
    }
}
