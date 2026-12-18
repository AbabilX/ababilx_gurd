package com.ababilx.guard.limits

import com.ababilx.guard.log.ScreenTime

/** One line on the Time limits page and the Home card. */
data class LimitRow(val pkg: String, val name: String, val line: String, val locked: Boolean, val leftMs: Long)

/** Turns saved limits into rows: locked apps first, then least time left, then by name. Pure. */
object LimitList {

    fun rows(limits: List<AppLimit>, usedToday: Map<String, Long>, now: Long, label: (String) -> String): List<LimitRow> =
        limits.map { l ->
            val state = LimitRules.state(l.minutes, usedToday[l.pkg] ?: 0, l.lockedUntil, now, l.extendedUntil)
            val locked = state is LimitState.Locked
            val left = (state as? LimitState.Open)?.leftMs ?: 0L
            val line = when {
                locked -> "Locked"
                l.lockedUntil > now -> "Extra time · ${ScreenTime.format(left)} left"
                else -> "${ScreenTime.format(l.minutes * 60_000L)} a day · ${ScreenTime.format(left)} left"
            }
            LimitRow(l.pkg, label(l.pkg), line, locked, left)
        }.sortedWith(compareByDescending<LimitRow> { it.locked }.thenBy { it.leftMs }.thenBy { it.name.lowercase() })
}
