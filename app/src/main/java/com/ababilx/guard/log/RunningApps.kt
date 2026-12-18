package com.ababilx.guard.log

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class RunState { ON_SCREEN, BACKGROUND }

/**
 * Reads `dumpsys activity lru` (Android's list of app processes) and says which apps run now.
 * A line looks like:  #115: prcl  BFGS ---NFUATI 4553:com.truecaller/u0a906 act:...
 * The upper-case word is the process state.
 */
object RunningApps {

    private val line = Regex("""^\s*#\d+:\s+\S+(?:\s+\+\s*\d+)?\s+([A-Z]+)\s+\S+\s+\d+:([^/\s]+)/(\S+)""")

    /** Cached processes are parked in memory, not running. */
    private val cached = setOf("CAC", "CACC", "CEM", "CRE", "LAST", "NONE")

    /** Always-on parts of Android (Bluetooth, phone…): not apps the user chose to run. */
    private val alwaysOn = setOf("PER", "PERU")

    private val onScreen = setOf("TOP", "BTOP")

    fun parse(dump: String): Map<String, RunState> {
        val out = HashMap<String, RunState>()
        for (raw in dump.lineSequence()) {
            val m = line.find(raw) ?: continue
            val (state, process, uid) = m.destructured
            // "u0a143i986" = an isolated sandbox (e.g. a web view renderer), not the app itself.
            if (state in cached || state in alwaysOn || uid.contains('i')) continue
            val pkg = process.substringBefore(':')
            val now = if (state in onScreen) RunState.ON_SCREEN else RunState.BACKGROUND
            if (out[pkg] != RunState.ON_SCREEN) out[pkg] = now
        }
        return out
    }

    /** Background uses (not blocked tries) for each hour 0..23 of [day], for the notification graph. */
    fun backgroundByHour(events: List<AccessEvent>, day: LocalDate, zone: ZoneId): IntArray {
        val hours = IntArray(24)
        for (e in events) {
            if (e.rejected || !e.inBackground) continue
            val at = Instant.ofEpochMilli(e.timeMillis).atZone(zone)
            if (at.toLocalDate() == day) hours[at.hour] += e.count
        }
        return hours
    }
}
