package com.ababilx.guard.notify

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.ababilx.guard.store.EyeDb
import com.ababilx.guard.store.NotificationRecord
import com.ababilx.guard.store.Stores
import java.util.concurrent.Executors

/** Android hands every new notification here once you allow "Notification access" for Eye. */
class NotificationCatcher : NotificationListenerService() {

    private val writer = Executors.newSingleThreadExecutor()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty()
        val ongoing = sbn.isOngoing
        val groupSummary = sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
        if (!NotificationFilter.keep(sbn.packageName, title, text, ongoing, groupSummary)) return

        val record = NotificationRecord(
            time = sbn.postTime,
            pkg = sbn.packageName,
            title = NotificationFilter.clip(title),
            text = NotificationFilter.clip(text),
        )
        val key = NotificationFilter.dedupKey(record.pkg, record.title, record.text, record.time)
        writer.execute { Stores(EyeDb.get(this)).saveNotification(record, key) }
    }

    override fun onDestroy() {
        writer.shutdown()
        super.onDestroy()
    }
}
