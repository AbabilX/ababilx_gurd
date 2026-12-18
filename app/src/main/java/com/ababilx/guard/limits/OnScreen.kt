package com.ababilx.guard.limits

import com.ababilx.guard.log.UsageEvent

/** Which app is on screen now, from the last few seconds of Android's usage events. */
object OnScreen {

    fun from(events: List<UsageEvent>): String? {
        val open = LinkedHashMap<String, MutableSet<String>>() // app -> its open screens, oldest app first
        var last: String? = null
        for (e in events.sortedBy { it.timeMillis }) {
            when (e.type) {
                UsageEvent.OPENED -> { open.getOrPut(e.packageName) { mutableSetOf() } += e.screen; last = e.packageName }
                UsageEvent.CLOSED -> {
                    open[e.packageName]?.remove(e.screen)
                    if (open[e.packageName]?.isEmpty() == true) open.remove(e.packageName)
                }
                UsageEvent.SCREEN_OFF -> { open.clear(); last = null }
            }
        }
        return last?.takeIf { it in open }
    }
}
