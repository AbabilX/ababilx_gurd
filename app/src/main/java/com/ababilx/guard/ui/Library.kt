package com.ababilx.guard.ui

import android.content.Context
import com.ababilx.guard.collect.Collectors
import com.ababilx.guard.log.RunState
import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.store.CallRecord
import com.ababilx.guard.store.EyeDb
import com.ababilx.guard.store.NotificationRecord
import com.ababilx.guard.store.Retention
import com.ababilx.guard.store.Stores
import java.time.LocalDate
import java.time.ZoneId

/** Everything on screen, read once per refresh. Filters then run in memory, so typing feels instant. */
class Library(
    val access: List<AccessEvent> = emptyList(),
    val calls: List<CallRecord> = emptyList(),
    val notifications: List<NotificationRecord> = emptyList(),
    val running: Map<String, RunState> = emptyMap(),
    /** Today's milliseconds on screen per app. */
    val screenTime: Map<String, Long> = emptyMap(),
) {
    /** Today's numbers for the stat cards. */
    fun todayStats(zone: ZoneId): Triple<Int, Int, Int> {
        val start = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val background = access.filter { it.timeMillis >= start && it.inBackground && !it.rejected }.sumOf { it.count }
        val calls = calls.count { it.time >= start }
        val notes = notifications.count { it.time >= start }
        return Triple(background, calls, notes)
    }

    /** Distinct apps that used something in the background today. */
    fun backgroundAppsToday(zone: ZoneId): Int {
        val start = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        return access.filter { it.timeMillis >= start && it.inBackground && !it.rejected }.map { it.packageName }.toSet().size
    }

    fun runningCount(): Int = running.size

    companion object {
        /** Reads the last 30 days (capped) and warms up app names, off the main thread. */
        fun load(context: Context, labels: AppLabels): Library {
            val stores = Stores(EyeDb.get(context))
            val access = stores.accessSince(Retention.cutoff(System.currentTimeMillis()), limit = 10_000)
            val used = access.map { it.packageName }.toSet()
            val running = Collectors.visibleRunning(context, used)
            val screen = stores.screenTime(LocalDate.now().toString())
            val lib = Library(access, stores.calls(3_000), stores.notifications(3_000), running, screen)
            (lib.access.map { it.packageName } + lib.notifications.map { it.pkg } + running.keys + screen.keys).toSet().forEach(labels::of)
            return lib
        }
    }
}
