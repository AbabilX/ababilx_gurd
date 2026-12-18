package com.ababilx.guard.log

/** Our own apps: their accesses are not logged as tracking. */
object IgnoredApps {

    private const val EYE = "com.ababilx.guard"
    private const val ABABILX_PREFIX = "com.ababilx."

    fun isIgnored(pkg: String): Boolean = pkg == EYE || pkg.startsWith(ABABILX_PREFIX)

    fun filter(events: List<AccessEvent>): List<AccessEvent> = events.filterNot { isIgnored(it.packageName) }
}
