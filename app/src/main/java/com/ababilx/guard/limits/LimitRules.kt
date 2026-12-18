package com.ababilx.guard.limits

/** Where an app stands against its daily limit. */
sealed class LimitState {
    object NoLimit : LimitState()
    data class Open(val leftMs: Long) : LimitState()
    /** [justNow] = the limit was reached this moment, so the 24-hour lock starts now. */
    data class Locked(val until: Long, val justNow: Boolean) : LimitState()
}

/** Daily time limits: reach the limit and the app is locked for 24 hours. Pure, so it is tested off the phone. */
object LimitRules {

    const val LOCK_MS = 24L * 60 * 60 * 1000
    private const val MIN_MINUTES = 5
    private const val MAX_MINUTES = 12 * 60

    /** Never lockable: Guard itself, and parts of the phone needed to call for help or fix settings. */
    private val neverLimit = setOf(
        "com.ababilx.guard", "com.android.settings", "com.android.systemui", "com.android.phone",
        "com.google.android.dialer", "com.android.dialer", "com.android.emergency",
    )

    fun canLimit(pkg: String): Boolean = pkg !in neverLimit

    fun validMinutes(minutes: Int): Boolean = minutes in MIN_MINUTES..MAX_MINUTES

    fun state(limitMinutes: Int, usedMs: Long, lockedUntil: Long, now: Long): LimitState {
        if (limitMinutes <= 0) return LimitState.NoLimit
        // A running lock always wins, even after screen time resets at midnight.
        if (lockedUntil > now) return LimitState.Locked(lockedUntil, justNow = false)
        val left = limitMinutes * 60_000L - usedMs
        return if (left > 0) LimitState.Open(left) else LimitState.Locked(now + LOCK_MS, justNow = true)
    }

    /** While an app is locked its limit may only get tighter: no removing it, no raising it. */
    fun canChange(currentMinutes: Int, newMinutes: Int, lockedUntil: Long, now: Long): Boolean {
        if (lockedUntil <= now) return true
        return newMinutes in 1..currentMinutes
    }
}
