package com.ababilx.guard.summary

import android.content.Context
import android.util.Base64
import com.ababilx.guard.BuildConfig
import com.ababilx.guard.store.Vault

/**
 * Where the daily report goes. Set on the Settings page; saved encrypted (the link is a password).
 * Until someone saves one, the link built into the app is used. "Off" means no report at all.
 */
class WebhookStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("peek_webhook", Context.MODE_PRIVATE)

    init { Vault.init(context) }

    /** The link to post to, or null when reports are off or nothing valid is set. */
    fun current(): String? {
        if (prefs.getBoolean(OFF, false)) return null
        val saved = prefs.getString(URL, null)?.let { Vault.open(Base64.decode(it, Base64.NO_WRAP)) }
        return AbabilxWebhook.check(saved ?: BuildConfig.WEBHOOK_URL)
    }

    /** Returns false (and saves nothing) when the link is not an AbabilX webhook. */
    fun save(input: String): Boolean {
        val url = AbabilxWebhook.check(input) ?: return false
        prefs.edit()
            .putString(URL, Base64.encodeToString(Vault.seal(url), Base64.NO_WRAP))
            .putBoolean(OFF, false)
            .apply()
        return true
    }

    /** What to send and when (Daily report page). Defaults: everything, at 23:58. */
    fun options(): ReportOptions = ReportOptions(
        apps = prefs.getBoolean("o_apps", true),
        screenTime = prefs.getBoolean("o_screen", true),
        calls = prefs.getBoolean("o_calls", true),
        notifications = prefs.getBoolean("o_notes", true),
        time = java.time.LocalTime.of(prefs.getInt("o_hour", 23).coerceIn(0, 23), prefs.getInt("o_minute", 58).coerceIn(0, 59)),
    )

    fun saveOptions(o: ReportOptions) {
        prefs.edit()
            .putBoolean("o_apps", o.apps).putBoolean("o_screen", o.screenTime)
            .putBoolean("o_calls", o.calls).putBoolean("o_notes", o.notifications)
            .putInt("o_hour", o.time.hour).putInt("o_minute", o.time.minute)
            .apply()
    }

    fun turnOff() {
        prefs.edit().remove(URL).putBoolean(OFF, true).apply()
    }

    private companion object {
        const val URL = "url"
        const val OFF = "off"
    }
}
