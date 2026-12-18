package com.ababilx.guard.perms

/** Every permission AbabilX Guard needs, in the order the setup screen asks for them. */
enum class Perm(val title: String, val why: String) {
    NOTIFICATIONS("Notifications", "Shows the live dashboard in your notification panel."),
    CALL_LOG("Call log", "Keeps a copy of your calls, even ones you delete."),
    NOTIFICATION_ACCESS("Notification access", "Saves every notification you get, encrypted, on this phone."),
    USAGE_ACCESS("Usage access", "Counts screen time for each app."),
    EXACT_ALARMS("Alarms", "Sends the daily report at exactly 23:58."),
    BATTERY("Run in background", "Lets Guard keep watching when the screen is off."),
    OVERLAY("Display over other apps", "Lets Guard cover an app whose daily time limit is used up."),
    SYSTEM_LOG("System access log", "Shows which app used your location, mic, camera and more. Set up once through Wireless debugging."),
}

/** Decides whether setup may finish. Pure, so it is tested off the phone. */
object PermGate {

    fun missing(states: Map<Perm, Boolean>): List<Perm> = Perm.entries.filter { states[it] != true }

    fun canContinue(states: Map<Perm, Boolean>): Boolean = missing(states).isEmpty()

    fun progress(states: Map<Perm, Boolean>): String {
        val done = Perm.entries.size - missing(states).size
        return if (done == Perm.entries.size) "All $done allowed" else "$done of ${Perm.entries.size} allowed"
    }

    /** The one-time command for the two permissions only a computer can grant. */
    fun adbCommand(pkg: String): String =
        "adb shell pm grant $pkg android.permission.DUMP && adb shell pm grant $pkg android.permission.PACKAGE_USAGE_STATS"
}
