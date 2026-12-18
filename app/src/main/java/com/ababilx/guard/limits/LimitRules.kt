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
    /** "+5 minutes" on the Time's up screen, at most 10 times per lock. */
    const val EXTENSION_MS = 5L * 60 * 1000
    const val MAX_EXTENSIONS = 10
    private const val MIN_MINUTES = 5
    private const val MAX_MINUTES = 12 * 60

    /** Never lockable: Guard itself, and parts of the phone needed to call for help or fix settings. */
    private val neverLimit = setOf(
        "com.ababilx.guard", "com.android.settings", "com.android.systemui", "com.android.phone",
        "com.google.android.dialer", "com.android.dialer", "com.android.emergency",
    )

    fun canLimit(pkg: String): Boolean = pkg !in neverLimit

    fun validMinutes(minutes: Int): Boolean = minutes in MIN_MINUTES..MAX_MINUTES

    fun state(limitMinutes: Int, usedMs: Long, lockedUntil: Long, now: Long, extendedUntil: Long = 0): LimitState {
        if (limitMinutes <= 0) return LimitState.NoLimit
        // A running lock always wins, even after screen time resets at midnight,
        // except during a "+5 minutes" extension.
        if (lockedUntil > now) {
            return if (extendedUntil > now) LimitState.Open(extendedUntil - now) else LimitState.Locked(lockedUntil, justNow = false)
        }
        val left = limitMinutes * 60_000L - usedMs
        return if (left > 0) LimitState.Open(left) else LimitState.Locked(now + LOCK_MS, justNow = true)
    }

    /** Off (0) is always allowed. While an app is locked its limit can otherwise only get tighter. */
    fun canChange(currentMinutes: Int, newMinutes: Int, lockedUntil: Long, now: Long): Boolean {
        if (newMinutes == 0 || lockedUntil <= now) return true
        return newMinutes in 1..currentMinutes
    }

    fun canExtend(used: Int): Boolean = used < MAX_EXTENSIONS

    fun extensionsLeft(used: Int): Int = (MAX_EXTENSIONS - used).coerceAtLeast(0)
}
