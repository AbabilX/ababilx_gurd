package com.ababilx.guard.summary

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** What the daily report includes, and when it is sent. Chosen on the Daily report page. */
data class ReportOptions(
    val apps: Boolean = true,
    val screenTime: Boolean = true,
    val calls: Boolean = true,
    val notifications: Boolean = true,
    val time: LocalTime = LocalTime.of(23, 58),
) {
    val sendsNothing: Boolean get() = !apps && !screenTime && !calls && !notifications

    /** The next moment to send, from [now]: today at [time], or tomorrow if that has passed. */
    fun nextSend(now: ZonedDateTime): ZonedDateTime {
        val today = now.with(time).withSecond(0).withNano(0)
        return if (now.isBefore(today)) today else today.plusDays(1)
    }

    /** A morning send reports the whole day before; from noon on it reports today so far. */
    fun dayFor(sendAt: ZonedDateTime): LocalDate =
        if (time.isBefore(LocalTime.NOON)) sendAt.toLocalDate().minusDays(1) else sendAt.toLocalDate()

    fun describe(): String {
        val parts = listOfNotNull(
            "apps".takeIf { apps }, "screen time".takeIf { screenTime },
            "calls".takeIf { calls }, "notifications".takeIf { notifications },
        )
        if (parts.isEmpty()) return "Nothing chosen"
        return parts.joinToString(", ").replaceFirstChar { it.uppercase() } + " · %02d:%02d".format(time.hour, time.minute)
    }
}
