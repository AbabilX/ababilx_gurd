package com.murad.eye.collect

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import com.murad.eye.summary.SendJob
import com.murad.eye.summary.SummaryReceiver
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Everything Guard does on its own: collect every 15 min, report at 23:58. */
object Schedules {

    private const val COLLECT_JOB = 1
    private const val SEND_JOB = 2
    private val REPORT_TIME: LocalTime = LocalTime.of(23, 58)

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

    /** Next 23:58 from now, in the phone's time zone. */
    fun nextReportTime(now: ZonedDateTime): ZonedDateTime {
        val today = now.with(REPORT_TIME).withSecond(0).withNano(0)
        return if (now.isBefore(today)) today else today.plusDays(1)
    }

    fun scheduleDailyReport(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val at = nextReportTime(ZonedDateTime.now(ZoneId.systemDefault())).toInstant().toEpochMilli()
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
