package com.ababilx.guard.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.widget.RemoteViews
import com.ababilx.guard.R
import com.ababilx.guard.collect.Collectors
import com.ababilx.guard.limits.LimitWatcher
import com.ababilx.guard.log.RunningApps
import com.ababilx.guard.log.ScreenTime
import com.ababilx.guard.store.EyeDb
import com.ababilx.guard.store.Stores
import com.ababilx.guard.ui.AppLabels
import com.ababilx.guard.ui.MainActivity
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Always-on mini dashboard in the notification panel: how many apps run now, today's
 * background uses, and a graph by hour. Refreshes every 2 minutes. Being a foreground
 * service also keeps Guard alive in the background.
 */
class DashboardService : Service() {

    private val thread = HandlerThread("peek-dashboard").apply { start() }
    private val worker = Handler(thread.looper)
    private val tick = object : Runnable {
        override fun run() {
            runCatching { show(build()) }
            worker.postDelayed(this, REFRESH_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        channel()
        startForeground(ID, placeholder(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        worker.post(tick)
        // Time limits share this always-on service: it is what keeps watching.
        LimitWatcher(this, worker).start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        worker.removeCallbacksAndMessages(null)
        thread.quitSafely()
        super.onDestroy()
    }

    private fun build(): Notification {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val from = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val events = Stores(EyeDb.get(this)).accessSince(from, limit = 50_000)
        val hours = RunningApps.backgroundByHour(events, today, zone)
        val peekers = events.filter { it.inBackground && !it.rejected }.map { it.packageName }.toSet().size
        val running = Collectors.visibleRunning(this, events.map { it.packageName }.toSet()).size
        val screen = runCatching { Collectors.screenTimeToday(this) }.getOrDefault(emptyMap())
        val screenTotal = screen.values.sum()
        val topScreen = screen.maxByOrNull { it.value }?.let { (pkg, ms) -> "${AppLabels(this).of(pkg)} ${ScreenTime.format(ms)}" }.orEmpty()

        val small = RemoteViews(packageName, R.layout.dash_small)
        val big = RemoteViews(packageName, R.layout.dash_big)
        for (v in listOf(small, big)) {
            v.setTextViewText(R.id.dashCount, running.toString())
            v.setTextViewText(R.id.dashTitle, "${DashText.headline(running)} · ${ScreenTime.format(screenTotal)} screen")
            v.setTextViewText(R.id.dashLine, DashText.today(hours.sum(), peekers))
        }
        val width = (resources.displayMetrics.widthPixels * 0.8).toInt()
        big.setImageViewBitmap(R.id.dashGraph, DashGraph.draw(hours, LocalTime.now(zone).hour, width, (72 * resources.displayMetrics.density).toInt()))
        big.setTextViewText(R.id.dashPeak, DashText.peak(hours))
        big.setTextViewText(R.id.dashScreen, DashText.screen(screenTotal, topScreen))
        return base()
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(small)
            .setCustomBigContentView(big)
            .build()
    }

    private fun show(n: Notification) = getSystemService(NotificationManager::class.java).notify(ID, n)

    private fun placeholder(): Notification = base().setContentTitle("AbabilX Guard").setContentText("Watching…").build()

    /** Lock screen sees only "AbabilX Guard is watching", never apps or numbers. */
    private fun base(): Notification.Builder {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val public = Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_stat_peek).setContentTitle(DashText.lockScreen()).build()
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_peek)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setContentIntent(open)
    }

    private fun channel() {
        // Normal importance so it shows as a full card (Low folds it into "Silent"), but no sound or buzz.
        val ch = NotificationChannel(CHANNEL, "Dashboard", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Always-on summary of running apps"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.deleteNotificationChannel("dashboard") // first version was Low; a channel's importance cannot change
        nm.createNotificationChannel(ch)
    }

    companion object {
        private const val ID = 7
        private const val CHANNEL = "dashboard_v2"
        private const val REFRESH_MS = 2 * 60 * 1000L

        fun start(context: Context) {
            runCatching { context.startForegroundService(Intent(context, DashboardService::class.java)) }
        }
    }
}
