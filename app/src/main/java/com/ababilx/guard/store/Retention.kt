package com.ababilx.guard.store

/** Guard keeps 30 days, so the vault never grows without end. */
object Retention {
    private const val DAYS = 30L
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun cutoff(nowMillis: Long): Long = nowMillis - DAYS * DAY_MS
}
