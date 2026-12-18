package com.ababilx.guard.ui

import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import com.ababilx.guard.R
import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.AppState
import com.ababilx.guard.log.RunState
import com.ababilx.guard.store.CallRecord
import com.ababilx.guard.store.NotificationRecord
import java.text.DateFormat
import java.util.Date

/** What one card in the list shows. */
/** [key] is set on rows that open something when tapped (an app's package name). */
data class Row(val icon: Int, val title: String, val body: String, val badge: String = "", val alert: Boolean = false, val header: Boolean = false, val key: String? = null, val appIcon: String? = null, val good: Boolean = false) {
    companion object {
        fun header(text: String) = Row(0, text, "", header = true)
    }
}

/** App names from package names, cached. */
class AppLabels(private val context: Context) {
    // Filled on the loader thread, read on the main thread.
    private val cache = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun of(pkg: String): String = cache.getOrPut(pkg) {
        try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            pkg
        }
    }
}

/** Turns saved records into cards. */
class Rows(val labels: AppLabels) {

    private val time = DateFormat.getTimeInstance(DateFormat.SHORT)

    /** Day is in the header above, so a card shows the time only. */
    private fun whenText(millis: Long): String = time.format(Date(millis))

    fun tracking(e: AccessEvent): Row {
        val app = labels.of(e.packageName)
        val verb = if (e.rejected) "tried to use" else "used"
        val times = if (e.count > 1) " · ${e.count}×" else ""
        return Row(
            icon = CategoryIcons.of(e.category),
            title = "$app $verb ${e.category.label}",
            body = "${whenText(e.timeMillis)} · ${AppState.describe(e.appState)}$times",
            badge = when { e.rejected -> "blocked"; e.inBackground -> "background"; else -> "" },
            alert = e.inBackground && !e.rejected,
        )
    }

    /** "1,240 uses · 300 in background · last 21:30" */
    fun appSummary(a: AppUsage): String {
        val parts = mutableListOf("${"%,d".format(a.uses)} uses")
        if (a.backgroundUses > 0) parts += "${"%,d".format(a.backgroundUses)} in background"
        if (a.blocked > 0) parts += "${"%,d".format(a.blocked)} blocked"
        if (a.lastTime > 0) parts += "last ${whenText(a.lastTime)}"
        return parts.joinToString(" · ")
    }

    /** One app on the home list: its real icon, what it used, totals; tap for details. */
    fun app(a: AppUsage): Row = Row(
        icon = a.categories.firstOrNull()?.let(CategoryIcons::of) ?: R.drawable.nav_apps,
        appIcon = a.packageName,
        title = labels.of(a.packageName),
        body = listOfNotNull(a.categories.joinToString(" · ") { it.label }.ifEmpty { null }, appSummary(a)).joinToString("\n"),
        badge = when (a.running) {
            RunState.BACKGROUND -> "running"
            RunState.ON_SCREEN -> "open"
            null -> if (a.backgroundUses > 0) "background" else ""
        },
        alert = a.running == RunState.BACKGROUND || (a.running == null && a.backgroundUses > 0),
        good = a.running == RunState.ON_SCREEN,
        key = a.packageName,
    )

    fun call(c: CallRecord): Row {
        val (icon, kind) = when (c.type) {
            CallLog.Calls.INCOMING_TYPE -> R.drawable.ic_call_in to "Incoming"
            CallLog.Calls.OUTGOING_TYPE -> R.drawable.ic_call_out to "Outgoing"
            CallLog.Calls.MISSED_TYPE -> R.drawable.ic_call_missed to "Missed"
            CallLog.Calls.REJECTED_TYPE -> R.drawable.ic_call_blocked to "Declined"
            CallLog.Calls.BLOCKED_TYPE -> R.drawable.ic_call_blocked to "Blocked"
            else -> R.drawable.nav_calls to "Call"
        }
        val who = c.name.ifBlank { c.number.ifBlank { "Unknown number" } }
        val length = if (c.durationSec > 0) " · ${c.durationSec / 60}m ${c.durationSec % 60}s" else ""
        val number = if (c.name.isNotBlank() && c.number.isNotBlank()) " · ${c.number}" else ""
        return Row(icon, who, "${whenText(c.time)} · $kind$length$number", badge = if (c.type == CallLog.Calls.MISSED_TYPE) "missed" else "", alert = c.type == CallLog.Calls.MISSED_TYPE)
    }

    fun notification(n: NotificationRecord): Row =
        Row(R.drawable.ic_notification, "${labels.of(n.pkg)} · ${whenText(n.time)}", listOf(n.title, n.text).filter { it.isNotBlank() }.joinToString("\n"), appIcon = n.pkg)
}
