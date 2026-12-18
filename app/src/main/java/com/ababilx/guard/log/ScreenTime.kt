package com.ababilx.guard.log

/** One "app screen opened / closed / screen off" moment from Android's usage history. */
data class UsageEvent(val packageName: String, val screen: String, val type: Int, val timeMillis: Long) {
    companion object {
        const val OPENED = 1 // UsageEvents.Event.ACTIVITY_RESUMED
        const val CLOSED = 2 // UsageEvents.Event.ACTIVITY_PAUSED
        const val SCREEN_OFF = 16 // UsageEvents.Event.SCREEN_NON_INTERACTIVE
    }
}

/** How long each app was on screen, worked out from open/close moments. Pure, so it is tested off the phone. */
object ScreenTime {

    fun perApp(events: List<UsageEvent>, dayStart: Long, now: Long): Map<String, Long> {
        val total = HashMap<String, Long>()
        val openScreens = HashMap<String, MutableSet<String>>() // app -> its screens open right now
        val since = HashMap<String, Long>() // app -> when it came on screen
        val seen = HashSet<String>()

        fun stop(pkg: String, at: Long) {
            val from = since.remove(pkg) ?: return
            total[pkg] = (total[pkg] ?: 0L) + (at - from).coerceAtLeast(0)
        }

        for (e in events.sortedBy { it.timeMillis }) {
            when (e.type) {
                UsageEvent.OPENED -> {
                    seen += e.packageName
                    val screens = openScreens.getOrPut(e.packageName) { mutableSetOf() }
                    if (screens.isEmpty()) since[e.packageName] = e.timeMillis
                    screens += e.screen
                }
                UsageEvent.CLOSED -> {
                    // First thing we hear is a close: it was already open when the day began.
                    if (e.packageName !in seen) since[e.packageName] = dayStart
                    seen += e.packageName
                    val screens = openScreens.getOrPut(e.packageName) { mutableSetOf() }
                    screens -= e.screen
                    if (screens.isEmpty()) stop(e.packageName, e.timeMillis)
                }
                UsageEvent.SCREEN_OFF -> {
                    since.keys.toList().forEach { stop(it, e.timeMillis) }
                    openScreens.values.forEach { it.clear() }
                }
            }
        }
        since.keys.toList().forEach { stop(it, now) }
        return total.filterValues { it > 0 }
    }

    /** "12m today", or "Not used today". */
    fun formatToday(ms: Long?): String = if (ms == null || ms <= 0) "Not used today" else "${format(ms)} today"

    fun format(ms: Long): String {
        val minutes = ms / 60_000
        return when {
            ms in 1 until 60_000 -> "${ms / 1000}s"
            minutes < 60 -> "${minutes}m"
            else -> "%dh %02dm".format(minutes / 60, minutes % 60)
        }
    }
}
