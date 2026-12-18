package com.ababilx.guard.collect

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import com.ababilx.guard.summary.SendJob
import com.ababilx.guard.summary.SummaryReceiver
import com.ababilx.guard.summary.WebhookStore
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Everything Guard does on its own: collect every 15 min, report once a day at the chosen time. */
object Schedules {

    private const val COLLECT_JOB = 1
    private const val SEND_JOB = 2

    fun ensureAll(context: Context) {
        scheduleCollect(context)
        scheduleDailyReport(context)
    }

    private fun scheduleCollect(context: Context) {
        val jobs = context.getSystemService(JobScheduler::class.java)
        if (jobs.getPendingJob(COLLECT_JOB) != null) return
        jobs.schedule(
            JobInfo.Builder(COLLECT_JOB, ComponentName(context, CollectJob::class.java))
                .setPeriodic(15 * 60 * 1000L)
                .setPersisted(true)
                .build(),
        )
    }

    fun scheduleDailyReport(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        // At the time chosen on the Daily report page (default 23:58).
        val at = WebhookStore(context).options().nextSend(ZonedDateTime.now(ZoneId.systemDefault())).toInstant().toEpochMilli()
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, SummaryReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }

    /** A report that failed for network reasons is retried once the phone is online. */
    fun scheduleResend(context: Context, day: LocalDate) {
        val extras = PersistableBundle().apply { putString(SendJob.DAY, day.toString()) }
        context.getSystemService(JobScheduler::class.java).schedule(
            JobInfo.Builder(SEND_JOB, ComponentName(context, SendJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setBackoffCriteria(60_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                .setPersisted(true)
                .setExtras(extras)
                .build(),
        )
    }
}
