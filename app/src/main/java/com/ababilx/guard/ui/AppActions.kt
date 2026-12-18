package com.ababilx.guard.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

/**
 * Open / Force stop / Uninstall for one app.
 * Android lets only system apps force-stop others, so Force stop opens the app's
 * App info page, where Android's own Force stop button is.
 */
class AppActions(private val activity: Activity, private val pkg: String) {

    private val pm = activity.packageManager

    fun canOpen(): Boolean = pm.getLaunchIntentForPackage(pkg) != null

    /** System apps (Play services, Phone…) cannot be removed; their updates can, from App info. */
    fun canUninstall(): Boolean = try {
        pm.getApplicationInfo(pkg, 0).flags and ApplicationInfo.FLAG_SYSTEM == 0
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    fun open() {
        val intent = pm.getLaunchIntentForPackage(pkg) ?: return say("This app has no screen to open")
        activity.startActivity(intent)
    }

    fun forceStop() {
        activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
        say("Tap Force stop on this page")
    }

    fun uninstall() {
        if (!canUninstall()) return say("Android does not let you remove this app")
        activity.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
    }

    private fun say(text: String) = Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()
}
