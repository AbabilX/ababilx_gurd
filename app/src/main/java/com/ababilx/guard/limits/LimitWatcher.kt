package com.ababilx.guard.limits

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import com.ababilx.guard.collect.Collectors
import com.ababilx.guard.log.UsageEvent

/**
 * Every 1.5 s: which app is on screen? If it has a limit that is used up (or a running lock),
 * cover it with the block screen. Screen time is re-read at most every 20 s, so a limit
 * bites within about 20 s of being reached.
 */
class LimitWatcher(private val context: Context, private val worker: Handler) {

    private val usage = context.getSystemService(UsageStatsManager::class.java)
    private val store = LimitStore(context)
    private var screenTime: Map<String, Long> = emptyMap()
    private var screenTimeAt = 0L
    /** Recent open/close events; filled once from history, then only new ones are read. */
    private val recent = ArrayDeque<UsageEvent>()
    private var readUntil = 0L
    private val tick = object : Runnable {
        override fun run() {
            runCatching { check() }
            worker.postDelayed(this, CHECK_MS)
        }
    }

    fun start() = worker.post(tick)

    private fun check() {
        val limits = store.all()
        if (limits.isEmpty()) return
        val now = System.currentTimeMillis()
        val pkg = onScreen(now) ?: return
        val limit = limits[pkg] ?: return
        if (now - screenTimeAt > SCREEN_TIME_MS) {
            screenTime = Collectors.screenTimeToday(context)
            screenTimeAt = now
        }
        when (val s = LimitRules.state(limit.minutes, screenTime[pkg] ?: 0, limit.lockedUntil, now, limit.extendedUntil)) {
            is LimitState.Locked -> {
                if (s.justNow) store.lock(pkg, s.until)
                context.startActivity(
                    Intent(context, BlockActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        .putExtra(BlockActivity.PKG, pkg)
                        .putExtra(BlockActivity.UNTIL, s.until)
                        .putExtra(BlockActivity.EXTENSIONS_LEFT, LimitRules.extensionsLeft(if (s.justNow) 0 else limit.extensions)),
                )
            }
            else -> Unit
        }
    }

    private fun onScreen(now: Long): String? {
        val from = if (readUntil == 0L) now - WINDOW_MS else readUntil
        val events = usage.queryEvents(from, now) ?: return OnScreen.from(recent.toList())
        val e = UsageEvents.Event()
        while (events.getNextEvent(e)) {
            if (e.timeStamp < readUntil) continue
            if (e.eventType == UsageEvent.OPENED || e.eventType == UsageEvent.CLOSED || e.eventType == UsageEvent.SCREEN_OFF) {
                recent.addLast(UsageEvent(e.packageName.orEmpty(), e.className.orEmpty(), e.eventType, e.timeStamp))
                if (recent.size > KEEP) recent.removeFirst()
            }
        }
        readUntil = now
        return OnScreen.from(recent.toList())
    }

    private companion object {
        const val CHECK_MS = 1_500L
        const val SCREEN_TIME_MS = 20_000L
        // Long enough to see the event that put the current app on screen.
        const val WINDOW_MS = 6 * 60 * 60 * 1000L
        const val KEEP = 200
    }
}
