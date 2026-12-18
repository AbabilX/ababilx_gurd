package com.ababilx.guard.adb

/** The small, checkable parts of granting the system access log on the phone itself. */
object SelfGrantRules {

    private const val MARKER = "GUARD_GRANTED"
    private val packageName = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

    /** The 6-digit Wireless debugging pairing code, spaces allowed while typing. */
    fun code(input: String): String? = input.replace(" ", "").takeIf { it.length == 6 && it.all(Char::isDigit) }

    /** The only command Guard ever runs: grant its own two permissions, then print a marker. */
    fun command(pkg: String): String = requireNotNull(commandOrNull(pkg))

    /** Null when [pkg] is not a plain package name (nothing that a shell could read as more commands). */
    fun commandOrNull(pkg: String): String? {
        if (!packageName.matches(pkg)) return null
        return "pm grant $pkg android.permission.DUMP && pm grant $pkg android.permission.PACKAGE_USAGE_STATS && echo $MARKER"
    }

    fun succeeded(output: String): Boolean = output.contains(MARKER)
}
