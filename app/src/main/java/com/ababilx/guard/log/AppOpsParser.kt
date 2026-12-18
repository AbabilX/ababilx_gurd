package com.ababilx.guard.log

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Reads the text of `dumpsys appops` and returns the accesses Eye cares about.
 *
 * The dump has two useful parts:
 *  1. Per package, per op: the last access / refusal for each app state, e.g.
 *       Package com.whatsapp:
 *         READ_CONTACTS (allow):
 *             Access: [bg-s] 2026-12-18 17:04:27.531 (-13m41s)
 *  2. A pipe table of the last hour for location, mic and camera, with counts.
 */
object AppOpsParser {

    private val timeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
    private val packageLine = Regex("""^\s*Package (\S+):\s*$""")
    private val opLine = Regex("""^\s*([A-Z_]+) \(.*\):\s*$""")
    private val accessLine =
        Regex("""^\s*(Access|Reject): \[([a-z]+)-[a-z]*\]\s*(\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}\.\d{3})""")

    fun parse(dump: String, zone: ZoneId): List<AccessEvent> {
        val events = mutableListOf<AccessEvent>()
        var pkg: String? = null
        var op: String? = null
        for (line in dump.lineSequence()) {
            packageLine.find(line)?.let { pkg = it.groupValues[1]; op = null; return@let }
            opLine.find(line)?.let { op = it.groupValues[1] }
            accessLine.find(line)?.let { match ->
                perPackageEvent(pkg, op, match, zone)?.let(events::add)
            }
            if (line.count { it == '|' } >= 9) tableEvents(line, zone).let(events::addAll)
        }
        return events
    }

    private fun perPackageEvent(pkg: String?, op: String?, match: MatchResult, zone: ZoneId): AccessEvent? {
        if (pkg == null || op == null) return null
        val category = Category.forOp(op) ?: return null
        val time = toMillis(match.groupValues[3], zone) ?: return null
        val rejected = match.groupValues[1] == "Reject"
        return AccessEvent(pkg, op, category, time, match.groupValues[2], rejected, count = 1)
    }

    /** UID|PACKAGE|DEVICE|OP|TAG|TIME|ACCESS_COUNTS|REJECT_COUNTS|DURATION|UID_STATE|... */
    private fun tableEvents(line: String, zone: ZoneId): List<AccessEvent> {
        val f = line.trim().split('|')
        if (f.size < 10) return emptyList()
        val category = Category.forOp(f[3]) ?: return emptyList()
        val time = toMillis(f[5], zone) ?: return emptyList()
        val accesses = f[6].toIntOrNull() ?: return emptyList()
        val rejects = f[7].toIntOrNull() ?: return emptyList()
        val state = f[9]
        return buildList {
            if (accesses > 0) add(AccessEvent(f[1], f[3], category, time, state, false, accesses))
            if (rejects > 0) add(AccessEvent(f[1], f[3], category, time, state, true, rejects))
        }
    }

    private fun toMillis(text: String, zone: ZoneId): Long? = try {
        LocalDateTime.parse(text, timeFormat).atZone(zone).toInstant().toEpochMilli()
    } catch (e: DateTimeParseException) {
        null
    }
}
