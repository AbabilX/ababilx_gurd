package com.ababilx.guard.notify

import com.ababilx.guard.log.ScreenTime

/** Words for the notification dashboard. Pure, so it is tested without a phone. */
object DashText {

    fun headline(running: Int): String = when (running) {
        0 -> "No apps running"
        1 -> "1 app running"
        else -> "$running apps running"
    }

    fun today(backgroundUses: Int, apps: Int): String {
        if (backgroundUses == 0) return "Nothing peeked from the background today"
        val uses = if (backgroundUses == 1) "1 background use today" else "${"%,d".format(backgroundUses)} background uses today"
        return "$uses · ${if (apps == 1) "1 app" else "$apps apps"}"
    }

    fun peak(hours: IntArray): String {
        val max = hours.maxOrNull() ?: 0
        if (max == 0) return ""
        return "Busiest: %02d:00 (%d)".format(hours.indexOf(max), max)
    }

    fun screen(totalMs: Long, topApp: String): String =
        "Screen time ${ScreenTime.format(totalMs)}" + if (topApp.isNotEmpty()) " · most: $topApp" else ""

    /** What the lock screen shows: no app names, no numbers. */
    fun lockScreen(): String = "AbabilX Guard is watching"
}
