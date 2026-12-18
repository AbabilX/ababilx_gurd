package com.ababilx.guard.perms

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import com.ababilx.guard.R
import com.ababilx.guard.notify.NotificationCatcher

/** Asks Android whether each [Perm] is granted, and opens the right place to grant it. */
object PermChecks {

    fun states(context: Context): Map<Perm, Boolean> = Perm.entries.associateWith { granted(context, it) }

    fun allGranted(context: Context): Boolean = PermGate.canContinue(states(context))

    fun granted(context: Context, perm: Perm): Boolean = when (perm) {
        Perm.NOTIFICATIONS -> has(context, Manifest.permission.POST_NOTIFICATIONS)
        Perm.CALL_LOG -> has(context, Manifest.permission.READ_CALL_LOG)
        Perm.NOTIFICATION_ACCESS -> notificationAccess(context)
        Perm.USAGE_ACCESS -> usageAccess(context)
        Perm.EXACT_ALARMS -> context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        Perm.BATTERY -> context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
        Perm.OVERLAY -> Settings.canDrawOverlays(context)
        Perm.SYSTEM_LOG -> has(context, Manifest.permission.DUMP)
    }

    /** Opens the system prompt or settings page for [perm]. SYSTEM_LOG has none: it needs a computer. */
    fun ask(activity: Activity, perm: Perm) {
        val pkg = Uri.parse("package:${activity.packageName}")
        when (perm) {
            Perm.NOTIFICATIONS -> activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            Perm.CALL_LOG -> activity.requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG), 2)
            Perm.NOTIFICATION_ACCESS -> activity.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            Perm.USAGE_ACCESS -> activity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, pkg))
            Perm.EXACT_ALARMS -> activity.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg))
            Perm.BATTERY -> activity.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg))
            Perm.OVERLAY -> activity.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg))
            Perm.SYSTEM_LOG -> Unit
        }
    }

    fun icon(perm: Perm): Int = when (perm) {
        Perm.NOTIFICATIONS -> R.drawable.nav_alerts
        Perm.CALL_LOG -> R.drawable.ic_call_log
        Perm.NOTIFICATION_ACCESS -> R.drawable.ic_notification
        Perm.USAGE_ACCESS -> R.drawable.ic_clock
        Perm.EXACT_ALARMS -> R.drawable.ic_alarm
        Perm.BATTERY -> R.drawable.ic_battery
        Perm.OVERLAY -> R.drawable.ic_shield_key
        Perm.SYSTEM_LOG -> R.drawable.ic_terminal
    }

    private fun has(context: Context, permission: String) =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun notificationAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        val me = ComponentName(context, NotificationCatcher::class.java).flattenToString()
        return enabled.split(':').any { it == me }
    }

    private fun usageAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED ||
            (mode == AppOpsManager.MODE_DEFAULT && has(context, Manifest.permission.PACKAGE_USAGE_STATS))
    }
}
