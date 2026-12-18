package com.ababilx.guard.collect

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import com.ababilx.guard.log.AppOpsParser
import com.ababilx.guard.log.IgnoredApps
import com.ababilx.guard.log.RunState
import com.ababilx.guard.log.RunningApps
import com.ababilx.guard.log.ScreenTime
import com.ababilx.guard.log.UsageEvent
import com.ababilx.guard.store.CallRecord
import com.ababilx.guard.store.EyeDb
import com.ababilx.guard.store.Stores
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** One pass: copy new accesses and new calls into Guard's database, then drop old rows. */
object Collectors {

    private const val DUMP_TIMEOUT_SEC = 30L

    fun runAll(context: Context) {
        val db = EyeDb.get(context)
        val stores = Stores(db)
        collectAccess(context, stores)
        collectCalls(context, stores)
        collectScreenTime(context, stores)
        db.prune(System.currentTimeMillis())
    }

    fun hasDumpPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.DUMP) == PackageManager.PERMISSION_GRANTED

    /** Which apps run right now (Android's process list). Empty without DUMP. */
    fun runningApps(context: Context): Map<String, RunState> {
        if (!hasDumpPermission(context)) return emptyMap()
        return RunningApps.parse(dump("activity", "lru"))
    }

    /**
     * Running apps worth showing: ones people installed, or any app that used something
     * ([used]); silent parts of Android itself are left out. Home and the notification use this.
     */
    fun visibleRunning(context: Context, used: Set<String>): Map<String, RunState> =
        runningApps(context).filterKeys { (it in used || !isSystem(context, it)) && !IgnoredApps.isIgnored(it) }

    private fun isSystem(context: Context, pkg: String): Boolean = try {
        context.packageManager.getApplicationInfo(pkg, 0).flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
    } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
        true
    }

    private fun dump(vararg args: String): String {
        val process = ProcessBuilder(listOf("/system/bin/dumpsys") + args).redirectErrorStream(true).start()
        val text = process.inputStream.bufferedReader().use { it.readText() }
        if (!process.waitFor(DUMP_TIMEOUT_SEC, TimeUnit.SECONDS)) process.destroy()
        return text
    }

    /** Reads Android's own access log. Needs DUMP, granted once over adb. */
    private fun collectAccess(context: Context, stores: Stores) {
        if (!hasDumpPermission(context)) return
        val text = dump("appops")
        stores.saveAccess(IgnoredApps.filter(AppOpsParser.parse(text, ZoneId.systemDefault())))
    }

    /** Today's screen time per app, from Android's usage history (needs usage access). */
    fun screenTimeToday(context: Context): Map<String, Long> {
        val zone = ZoneId.systemDefault()
        val start = java.time.LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val now = System.currentTimeMillis()
        val usage = context.getSystemService(android.app.usage.UsageStatsManager::class.java)
        val events = usage.queryEvents(start, now) ?: return emptyMap()
        val list = ArrayList<UsageEvent>()
        val e = android.app.usage.UsageEvents.Event()
        while (events.getNextEvent(e)) {
            if (e.eventType == UsageEvent.OPENED || e.eventType == UsageEvent.CLOSED || e.eventType == UsageEvent.SCREEN_OFF) {
                list += UsageEvent(e.packageName.orEmpty(), e.className.orEmpty(), e.eventType, e.timeStamp)
            }
        }
        return ScreenTime.perApp(list, start, now).filterKeys { !IgnoredApps.isIgnored(it) }
    }

    private fun collectScreenTime(context: Context, stores: Stores) {
        stores.saveScreenTime(java.time.LocalDate.now().toString(), screenTimeToday(context))
    }

    /** Copies calls newer than the last one saved, so deleted calls stay in Guard. */
    private fun collectCalls(context: Context, stores: Stores) {
        if (context.checkSelfPermission(Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return
        val projection = arrayOf(
            CallLog.Calls._ID, CallLog.Calls.DATE, CallLog.Calls.TYPE,
            CallLog.Calls.DURATION, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME,
        )
        val newest = stores.newestCallId()
        val rows = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI, projection, "${CallLog.Calls._ID} > ?", arrayOf(newest.toString()),
            "${CallLog.Calls._ID} ASC",
        )?.use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(CallRecord(c.getLong(0), c.getLong(1), c.getInt(2), c.getLong(3), c.getString(4).orEmpty(), c.getString(5).orEmpty()))
                }
            }
        }.orEmpty()
        stores.saveCalls(rows)
    }
}
