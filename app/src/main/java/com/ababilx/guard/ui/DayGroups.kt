package com.ababilx.guard.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Splits a newest-first list into days, with a small header above each day. */
object DayGroups {

    private val dateFormat = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)

    fun label(day: LocalDate, today: LocalDate): String = when (day) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> day.format(dateFormat)
    }

    fun <T, R> withHeaders(
        items: List<T>,
        timeOf: (T) -> Long,
        zone: ZoneId,
        today: LocalDate,
        header: (String) -> R,
        row: (T) -> R,
    ): List<R> {
        val out = ArrayList<R>(items.size + 8)
        var lastDay: LocalDate? = null
        for (item in items) {
            val day = Instant.ofEpochMilli(timeOf(item)).atZone(zone).toLocalDate()
            if (day != lastDay) {
                out.add(header(label(day, today)))
                lastDay = day
            }
            out.add(row(item))
        }
        return out
    }
}
