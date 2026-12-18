package com.ababilx.guard.log

/** The kinds of personal data Guard watches, and the Android app-op names behind each. */
enum class Category(val label: String, val ops: Set<String>) {
    LOCATION("Location", setOf("FINE_LOCATION", "COARSE_LOCATION")),
    MICROPHONE("Microphone", setOf("RECORD_AUDIO")),
    CAMERA("Camera", setOf("CAMERA")),
    CONTACTS("Contacts", setOf("READ_CONTACTS")),
    SMS("SMS", setOf("READ_SMS", "RECEIVE_SMS")),
    CALL_LOG("Call log", setOf("READ_CALL_LOG")),
    CLIPBOARD("Clipboard", setOf("READ_CLIPBOARD")),
    NOTIFICATIONS("Notifications", setOf("ACCESS_NOTIFICATIONS"));

    companion object {
        fun forOp(op: String): Category? = entries.firstOrNull { op in it.ops }
    }
}

/** Android's short names for where an app was when it used something. */
object AppState {
    // fgsvc = foreground service: running with a notification, often with the screen off.
    private val background = setOf("fgsvc", "bg", "cch")

    fun isBackground(state: String): Boolean = state in background

    fun describe(state: String): String = when (state) {
        "top" -> "while open"
        "fg" -> "while visible"
        "fgsvc" -> "in background (with notification)"
        "bg" -> "in background"
        "cch" -> "in background (idle)"
        else -> state
    }
}
