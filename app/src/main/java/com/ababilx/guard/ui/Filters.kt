package com.ababilx.guard.ui

import android.provider.CallLog
import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import com.ababilx.guard.store.CallRecord
import com.ababilx.guard.store.NotificationRecord

/** How far back to look. */
enum class Range(val label: String, val days: Long) {
    TODAY("24 h", 1), WEEK("7 days", 7), MONTH("30 days", 30);
}

/** Which calls to show. Values are Android's call types. */
enum class CallKind(val label: String, val types: Set<Int>) {
    ALL("All", emptySet()),
    MISSED("Missed", setOf(CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE)),
    INCOMING("Incoming", setOf(CallLog.Calls.INCOMING_TYPE)),
    OUTGOING("Outgoing", setOf(CallLog.Calls.OUTGOING_TYPE)),
}

/** Everything the filter sheet can set. Pure: easy to test, no Android views. */
data class Filters(
    val category: Category? = null,
    val backgroundOnly: Boolean = false,
    val range: Range = Range.MONTH,
    val callKind: CallKind = CallKind.ALL,
    val search: String = "",
) {
    private val day = 24L * 60 * 60 * 1000
    private val query = search.trim().lowercase()

    /** Number shown on the filter button. Search is shown in its own box, so not counted. */
    val activeCount: Int
        get() = listOf(category != null, backgroundOnly, range != Range.MONTH, callKind != CallKind.ALL).count { it }

    private fun inRange(time: Long, now: Long) = time >= now - range.days * day

    private fun found(vararg fields: String) = query.isEmpty() || fields.any { it.lowercase().contains(query) }

    fun matches(e: AccessEvent, now: Long, label: (String) -> String): Boolean =
        inRange(e.timeMillis, now) &&
            (category == null || e.category == category) &&
            (!backgroundOnly || (e.inBackground && !e.rejected)) &&
            found(label(e.packageName), e.packageName)

    fun matchesCall(c: CallRecord, now: Long): Boolean =
        inRange(c.time, now) &&
            (callKind == CallKind.ALL || c.type in callKind.types) &&
            found(c.name, c.number)

    fun matchesNotification(n: NotificationRecord, now: Long, label: (String) -> String): Boolean =
        inRange(n.time, now) && found(label(n.pkg), n.pkg, n.title, n.text)
}
