package com.ababilx.guard.store

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** One local SQLite file. Unique keys make every save safe to repeat. */
class EyeDb private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "eye.db", null, 4) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE access (
                pkg TEXT NOT NULL, op TEXT NOT NULL, category TEXT NOT NULL,
                time INTEGER NOT NULL, state TEXT NOT NULL,
                rejected INTEGER NOT NULL, count INTEGER NOT NULL,
                UNIQUE (pkg, op, time, state, rejected) ON CONFLICT IGNORE)""",
        )
        db.execSQL("CREATE INDEX access_time ON access (time)")
        db.execSQL(
            """CREATE TABLE calls (
                call_id INTEGER PRIMARY KEY ON CONFLICT IGNORE,
                time INTEGER NOT NULL, type INTEGER NOT NULL, duration INTEGER NOT NULL,
                number BLOB, name BLOB)""",
        )
        db.execSQL("CREATE INDEX calls_time ON calls (time)")
        db.execSQL(
            """CREATE TABLE notifications (
                dedup TEXT NOT NULL UNIQUE ON CONFLICT IGNORE,
                time INTEGER NOT NULL, pkg TEXT NOT NULL, title BLOB, text BLOB)""",
        )
        db.execSQL("CREATE INDEX notifications_time ON notifications (time)")
        createScreenTime(db)
        createLimits(db)
        addExtensions(db)
    }

    /** Version 2 adds screen time, 3 app limits, 4 the "+5 minutes" extensions; older installs keep all their data. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createScreenTime(db)
        if (oldVersion < 3) createLimits(db)
        if (oldVersion < 4) addExtensions(db)
    }

    /** How many "+5 minutes" were used in the current lock, and when the current one ends. */
    private fun addExtensions(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE app_limits ADD COLUMN extensions INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE app_limits ADD COLUMN extended_until INTEGER NOT NULL DEFAULT 0")
    }

    /** One row per limited app: minutes a day, and when its 24-hour lock ends (0 = not locked). */
    private fun createLimits(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS app_limits (pkg TEXT PRIMARY KEY, minutes INTEGER NOT NULL, locked_until INTEGER NOT NULL DEFAULT 0)")
    }

    /** One row per day per app: milliseconds on screen. Rewritten as the day goes on. */
    private fun createScreenTime(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS screen_time (day TEXT NOT NULL, pkg TEXT NOT NULL, ms INTEGER NOT NULL, PRIMARY KEY (day, pkg))")
    }

    /** Deletes everything older than the retention window. */
    fun prune(nowMillis: Long) {
        val cutoff = arrayOf(Retention.cutoff(nowMillis).toString())
        writableDatabase.apply {
            delete("access", "time < ?", cutoff)
            delete("calls", "time < ?", cutoff)
            delete("notifications", "time < ?", cutoff)
            delete("screen_time", "day < ?", arrayOf(java.time.LocalDate.now().minusDays(30).toString()))
        }
    }

    companion object {
        @Volatile private var instance: EyeDb? = null

        fun get(context: Context): EyeDb =
            instance ?: synchronized(this) {
                Vault.init(context)
                instance ?: EyeDb(context).also { instance = it }
            }
    }
}
