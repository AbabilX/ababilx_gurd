package com.ababilx.guard.log

/** One time an app used (or was refused) one kind of personal data. */
data class AccessEvent(
    val packageName: String,
    val op: String,
    val category: Category,
    val timeMillis: Long,
    val appState: String,
    val rejected: Boolean,
    val count: Int,
) {
    val inBackground: Boolean get() = AppState.isBackground(appState)
}
