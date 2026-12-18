package com.ababilx.guard.notify

/** Decides which notifications are worth saving. */
object NotificationFilter {

    const val MAX_TEXT = 2_000
    private const val SAME_WINDOW_MS = 60_000L
    private const val OWN_PACKAGE = "com.ababilx.guard"

    /** Skips Guard itself, empty ones, music/progress bars, and "3 new messages" group headers. */
    fun keep(pkg: String, title: String, text: String, ongoing: Boolean, groupSummary: Boolean): Boolean =
        pkg != OWN_PACKAGE && !ongoing && !groupSummary && (title.isNotBlank() || text.isNotBlank())

    fun clip(text: String): String = text.take(MAX_TEXT)

    /** Apps often re-post the same notification; within a minute it counts once. */
    fun dedupKey(pkg: String, title: String, text: String, timeMillis: Long): String =
        "$pkg|$title|$text|${timeMillis / SAME_WINDOW_MS}"
}
