package com.ababilx.guard.adb

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ababilx.guard.R
import io.github.muntashirakon.adb.android.AdbMdns

/**
 * Phone-only setup of the system access log. Android's pairing-code box closes when you switch
 * apps, so the code is typed into a notification instead, right over the Settings screen.
 * The pairing port is found by itself (the phone announces it on the local network).
 */
object PairingFlow {

    private const val CHANNEL = "pairing"
    private const val ID = 9
    private const val KEY_CODE = "code"
    @Volatile private var port = 0
    private var mdns: AdbMdns? = null

    fun start(context: Context) {
        val app = context.applicationContext
        channel(app)
        show(app, "Looking for the pairing code screen…", "In Wireless debugging, tap “Pair device with pairing code”.", askCode = false)
        mdns?.stop()
        mdns = AdbMdns(app, AdbMdns.SERVICE_TYPE_TLS_PAIRING) { _, found ->
            if (found > 0 && found != port) {
                port = found
                show(app, "Type the 6-digit pairing code", "Reply to this notification with the code shown in Settings.", askCode = true)
            }
        }.also { it.start() }
    }

    /** Called with what the person typed into the notification. */
    internal fun onCode(context: Context, typed: String) {
        val code = SelfGrantRules.code(typed) ?: return show(context, "That's not a 6-digit code", "Reply again with the code from Settings.", askCode = true)
        val p = port
        if (p <= 0) return show(context, "Pairing screen not found", "Open “Pair device with pairing code” again.", askCode = false)
        show(context, "Setting up…", "Pairing with this phone.", askCode = false)
        Thread {
            when (val r = SelfGrant.run(context, p, code)) {
                SelfGrant.Result.Done -> {
                    mdns?.stop(); mdns = null
                    show(context, "Done ✓ System access log is on", "You can turn Wireless debugging off now.", askCode = false, done = true)
                }
                is SelfGrant.Result.Failed -> show(context, "Couldn't finish", r.why, askCode = true)
            }
        }.start()
    }

    private fun show(context: Context, title: String, text: String, askCode: Boolean, done: Boolean = false) {
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_peek)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setOnlyAlertOnce(!askCode)
            .setAutoCancel(done)
            .setOngoing(!done)
        if (askCode) {
            val reply = PendingIntent.getBroadcast(
                context, 0, Intent(context, PairingReceiver::class.java),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val input = RemoteInput.Builder(KEY_CODE).setLabel("Pairing code").build()
            builder.addAction(Notification.Action.Builder(null, "Enter code", reply).addRemoteInput(input).build())
        }
        context.getSystemService(NotificationManager::class.java).notify(ID, builder.build())
    }

    private fun channel(context: Context) {
        // High importance: it must pop up over the Settings screen.
        val ch = NotificationChannel(CHANNEL, "Phone setup", NotificationManager.IMPORTANCE_HIGH).apply { setSound(null, null) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    internal fun codeFrom(intent: Intent): String? = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_CODE)?.toString()
}

/** Receives the code typed into the pairing notification. Not exported: only our own notification reaches it. */
class PairingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PairingFlow.codeFrom(intent)?.let { PairingFlow.onCode(context.applicationContext, it) }
    }
}
