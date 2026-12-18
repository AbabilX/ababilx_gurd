package com.ababilx.guard.summary

import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import com.ababilx.guard.log.ScreenTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Totals for one day that are safe to send: numbers only, never content. */
data class DayCounts(
    val calls: Int = 0,
    val notificationsByApp: Map<String, Int> = emptyMap(),
    /** Milliseconds on screen per app. */
    val screenTime: Map<String, Long> = emptyMap(),
)

/** Turns one day of accesses into the markdown message posted to the webhook. */
object DailySummary {

    const val MAX_ROWS = 60
    private const val MAX_NOTIFICATION_ROWS = 15
    private val clock = DateTimeFormatter.ofPattern("HH:mm")

    private data class Row(val app: String, val category: Category, val uses: Int, val inBackground: Int, val last: Long)

    fun eventId(day: LocalDate): String = "eye-daily-$day"

    fun build(
        day: LocalDate,
        events: List<AccessEvent>,
        zone: ZoneId,
        counts: DayCounts,
        options: ReportOptions = ReportOptions(),
        label: (String) -> String,
    ): String {
        val out = StringBuilder()
        out.appendLine("**🛡 AbabilX Guard — daily report, $day**").appendLine()
        // Only the sections the person chose on the Daily report page.
        if (options.calls) out.appendLine("Calls: ${counts.calls}").appendLine()
        if (options.screenTime) appendScreenTime(out, counts.screenTime, label)
        if (options.apps) appendAccessTable(out, rowsFor(day, events, zone), zone, label)
        if (options.notifications) appendNotificationTable(out, counts.notificationsByApp, label)
        return out.toString().trimEnd()
    }

    private fun rowsFor(day: LocalDate, events: List<AccessEvent>, zone: ZoneId): List<Row> =
        events
            .filter { !it.rejected && Instant.ofEpochMilli(it.timeMillis).atZone(zone).toLocalDate() == day }
            .groupBy { it.packageName to it.category }
            .map { (key, list) ->
                Row(key.first, key.second, list.sumOf { it.count }, list.filter { it.inBackground }.sumOf { it.count }, list.maxOf { it.timeMillis })
            }
            .sortedWith(compareByDescending<Row> { it.inBackground }.thenByDescending { it.uses })

    private fun appendAccessTable(out: StringBuilder, rows: List<Row>, zone: ZoneId, label: (String) -> String) {
        if (rows.isEmpty()) {
            out.appendLine("No app used your location, mic, camera, contacts, SMS, call log, clipboard or notifications today.")
            return
        }
        out.appendLine("| App | What | Times | In background | Last |")
        out.appendLine("|---|---|---|---|---|")
        rows.take(MAX_ROWS).forEach { r ->
            val last = Instant.ofEpochMilli(r.last).atZone(zone).format(clock)
            out.appendLine("| ${cell(label(r.app))} | ${r.category.label} | ${r.uses} | ${r.inBackground} | $last |")
        }
        if (rows.size > MAX_ROWS) out.appendLine().appendLine("…and ${rows.size - MAX_ROWS} more")
    }

    private fun appendNotificationTable(out: StringBuilder, byApp: Map<String, Int>, label: (String) -> String) {
        if (byApp.isEmpty()) return
        out.appendLine().appendLine("**Notifications received**").appendLine()
        out.appendLine("| App | Count |")
        out.appendLine("|---|---|")
        byApp.entries.sortedByDescending { it.value }.take(MAX_NOTIFICATION_ROWS).forEach {
            out.appendLine("| ${cell(label(it.key))} | ${it.value} |")
        }
    }

    private fun appendScreenTime(out: StringBuilder, byApp: Map<String, Long>, label: (String) -> String) {
        if (byApp.isEmpty()) return
        out.appendLine("Screen time: ${ScreenTime.format(byApp.values.sum())}").appendLine()
        out.appendLine("| App | Time |")
        out.appendLine("|---|---|")
        byApp.entries.sortedByDescending { it.value }.take(MAX_NOTIFICATION_ROWS).forEach {
            out.appendLine("| ${cell(label(it.key))} | ${ScreenTime.format(it.value)} |")
        }
        out.appendLine()
    }

    /** App names come from other apps: keep them from breaking the table. */
    private fun cell(text: String): String =
        text.replace('|', '/').replace(Regex("""\s+"""), " ").trim().take(40)
}
