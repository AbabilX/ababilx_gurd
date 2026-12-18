package com.ababilx.guard.ui

import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Numbers behind the Home charts, for one day. Blocked tries never count as uses. */
object HomeStats {

    private fun onDay(e: AccessEvent, day: LocalDate, zone: ZoneId) =
        !e.rejected && Instant.ofEpochMilli(e.timeMillis).atZone(zone).toLocalDate() == day

    /** Every use that day, per kind of data, biggest first. */
    fun byCategory(events: List<AccessEvent>, day: LocalDate, zone: ZoneId): List<Pair<Category, Int>> =
        events.filter { onDay(it, day, zone) }
            .groupBy { it.category }
            .map { (cat, list) -> cat to list.sumOf { it.count } }
            .sortedByDescending { it.second }

    /** Apps with the most background uses that day. */
    fun topPeekers(events: List<AccessEvent>, day: LocalDate, zone: ZoneId, limit: Int): List<Pair<String, Int>> =
        events.filter { onDay(it, day, zone) && it.inBackground }
            .groupBy { it.packageName }
            .map { (pkg, list) -> pkg to list.sumOf { it.count } }
            .sortedByDescending { it.second }
            .take(limit)
}
