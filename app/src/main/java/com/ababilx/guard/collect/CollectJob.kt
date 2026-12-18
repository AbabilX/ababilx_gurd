package com.ababilx.guard.collect

import android.app.job.JobParameters
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.ababilx.guard.notify.DashboardService

/** Runs every 15 minutes, off the main thread. */
class CollectJob : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        Thread {
            runCatching { Collectors.runAll(applicationContext) }
                .onFailure { Log.w("Eye", "collect failed: ${it.javaClass.simpleName}: ${it.message}") }
            // If Android stopped the dashboard, bring it back.
            DashboardService.start(applicationContext)
            jobFinished(params, false)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true
}

/** After a restart or app update, put the schedules back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                Schedules.ensureAll(context)
                DashboardService.start(context)
            }
        }
    }
}
