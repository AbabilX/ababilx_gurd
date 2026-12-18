package com.ababilx.guard.summary

import android.content.Context
import com.ababilx.guard.collect.Collectors
import com.ababilx.guard.collect.Schedules
import com.ababilx.guard.store.EyeDb
import com.ababilx.guard.store.Stores
import com.ababilx.guard.ui.AppLabels
import java.time.LocalDate
import java.time.ZoneId

/** Builds one day's report and posts it. Safe to repeat: the webhook keeps one post per event id. */
object SummaryRunner {

    /** Returns true when there is nothing left to do (sent, or refused for good). */
    fun sendDay(context: Context, day: LocalDate): Boolean {
        val hook = WebhookStore(context)
        val url = hook.current() ?: return true // reports are off
        val options = hook.options()
        if (options.sendsNothing) return true
        runCatching { Collectors.runAll(context) }
        val zone = ZoneId.systemDefault()
        val from = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val stores = Stores(EyeDb.get(context))
        val counts = DayCounts(stores.callCount(from, to), stores.notificationCountsByApp(from, to), stores.screenTime(day.toString()))
        val labels = AppLabels(context)
        val text = DailySummary.build(day, stores.accessSince(from, to, limit = 200_000), zone, counts, options) { labels.of(it) }

        val status = WebhookSender.send(url, text, DailySummary.eventId(day))
        if (WebhookSender.shouldRetry(status)) {
            Schedules.scheduleResend(context, day)
            return false
        }
        return true
    }
}
