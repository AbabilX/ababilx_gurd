package com.ababilx.guard.summary

import android.app.job.JobParameters
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ababilx.guard.collect.Schedules
import java.time.LocalDate

/** Fires at the chosen time: set tomorrow's alarm, then send (yesterday for a morning send, today otherwise). */
class SummaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        Thread {
            try {
                Schedules.scheduleDailyReport(app)
                val options = WebhookStore(app).options()
                SummaryRunner.sendDay(app, options.dayFor(java.time.ZonedDateTime.now()))
            } finally {
                pending.finish()
            }
        }.start()
    }
}

/** Retries a report that could not be sent (no network, server error). */
class SendJob : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        val day = params.extras.getString(DAY)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return false
        Thread {
            val done = runCatching { SummaryRunner.sendDay(applicationContext, day) }.getOrDefault(false)
            jobFinished(params, !done)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    companion object {
        const val DAY = "day"
    }
}
