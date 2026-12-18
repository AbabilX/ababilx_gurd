package com.ababilx.guard.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import com.ababilx.guard.R
import com.ababilx.guard.collect.Collectors
import com.ababilx.guard.collect.Schedules
import com.ababilx.guard.lock.Session
import com.ababilx.guard.log.Category
import com.ababilx.guard.notify.DashboardService
import com.ababilx.guard.profile.SetupGate
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.Executors

/** Four swipeable pages (Home, Running, Alerts, Settings) and the capsule bar. Opens behind the PIN lock. */
class MainActivity : Activity() {

    private val loader = Executors.newSingleThreadExecutor()
    private val zone = ZoneId.systemDefault()
    private lateinit var labels: AppLabels
    private lateinit var rows: Rows
    private lateinit var home: HomePage
    private lateinit var running: ListScreen
    private lateinit var alerts: ListScreen
    private lateinit var settings: SettingsPage
    private lateinit var radar: RadarSweep
    private lateinit var pager: SwipePager
    private var library = lastLibrary ?: Library()
    private var runningFilters = Filters()
    private var alertFilters = Filters()
    private var showCalls = false
    private var apps: List<AppUsage> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeChoice.ensure(this)
        window.protectContent()
        setContentView(R.layout.activity_main)
        keepClearOfSystemBars(findViewById(R.id.root))
        labels = AppLabels(this)
        rows = Rows(labels)
        home = HomePage(this) { pkg -> openApp(pkg) }
        running = ListScreen(this, "Running", "Nothing here yet.", listOf("Apps", "Calls"), withFilterButton = true,
            onSearch = { runningFilters = runningFilters.copy(search = it); render() },
            onFilter = { FilterSheet(this) { runningFilters = it; render() }.show(runningFilters) },
            onSwitch = { showCalls = it == 1; render() })
        alerts = ListScreen(this, "Alerts", "No notifications match.", withFilterButton = false,
            onSearch = { alertFilters = alertFilters.copy(search = it); render() }, onFilter = {})
        settings = SettingsPage(this)
        radar = RadarSweep(home.radar)
        running.list.list.setOnItemClickListener { _, _, position, _ ->
            running.list.adapter.getItem(position).key?.let(::openApp)
        }
        pager = SwipePager(this)
        listOf(home.view, running.view, alerts.view, settings.view).forEach(pager::addPage)
        findViewById<FrameLayout>(R.id.pagerHost).addView(pager)
        val capsule = CapsuleBar(this, listOf(
            NavTab(R.drawable.nav_home, "Home"), NavTab(R.drawable.nav_apps, "Running"),
            NavTab(R.drawable.nav_alerts, "Alerts"), NavTab(R.drawable.nav_settings, "Settings"),
        )) { pager.goTo(it) }
        findViewById<FrameLayout>(R.id.capsuleHost).addView(capsule)
        pager.onScrollPosition = capsule::setPosition
        Schedules.ensureAll(this)
        DashboardService.start(this)
    }

    override fun onResume() {
        super.onResume()
        // Setup first (profile, PIN, every permission); also when a permission was turned off later.
        if (!SetupGate.done(this)) {
            startActivity(Intent(this, SetupActivity::class.java))
            return
        }
        if (!Session.isUnlocked(System.currentTimeMillis())) {
            library = Library()
            render()
            startActivity(Intent(this, LockActivity::class.java))
            return
        }
        settings.refresh()
        refresh()
    }

    override fun onStop() {
        super.onStop()
        Session.onLeave(System.currentTimeMillis())
    }

    override fun onDestroy() {
        loader.shutdown()
        settings.close()
        super.onDestroy()
    }

    @Deprecated("Activity API")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        refresh()
    }

    private fun openApp(pkg: String) {
        val app = apps.firstOrNull { it.packageName == pkg }
            ?: AppUsage.group(library.access.filter { it.packageName == pkg }, library.running.filterKeys { it == pkg }).firstOrNull()
            ?: AppUsage(pkg, 0, 0, 0, 0, emptyList(), emptyList()) // e.g. only screen time so far
        AppSheet(this, rows).show(app, library.screenTime[pkg] ?: 0)
    }

    /** Draws what is already saved at once, then rescans Android's logs and draws again. */
    private fun refresh() {
        radar.start()
        if (lastLibrary != null) render()
        loader.execute {
            show(Library.load(applicationContext, labels), done = false)
            runCatching { Collectors.runAll(applicationContext) }
            show(Library.load(applicationContext, labels), done = true)
        }
    }

    private fun show(loaded: Library, done: Boolean) {
        lastLibrary = loaded
        runOnUiThread {
            if (done) radar.stop()
            if (!isFinishing) { library = loaded; render() }
        }
    }

    /** Draws every page at once, so swiping never waits. */
    private fun render() {
        val now = System.currentTimeMillis()
        val today = LocalDate.now(zone)
        home.render(library, labels, zone)
        apps = AppUsage.group(library.access.filter { runningFilters.matches(it, now, labels::of) }, library.running)
        running.list.show(
            if (showCalls) DayGroups.withHeaders(library.calls.filter { runningFilters.matchesCall(it, now) }, { it.time }, zone, today, Row::header, rows::call)
            else apps.map(rows::app),
        )
        running.setFilterCount(runningFilters.activeCount)
        alerts.list.show(DayGroups.withHeaders(library.notifications.filter { alertFilters.matchesNotification(it, now, labels::of) }, { it.time }, zone, today, Row::header, rows::notification))
        renderChips()
    }

    private fun renderChips() {
        val bar = running.list.chips
        bar.removeAllViews()
        if (showCalls) {
            CallKind.entries.forEach { k -> bar.addView(Widgets.chip(this, k.label, runningFilters.callKind == k) { runningFilters = runningFilters.copy(callKind = k); render() }) }
        } else {
            bar.addView(Widgets.chip(this, "All", runningFilters.category == null) { runningFilters = runningFilters.copy(category = null); render() })
            Category.entries.forEach { c -> bar.addView(Widgets.chip(this, c.label, runningFilters.category == c) { runningFilters = runningFilters.copy(category = c); render() }) }
        }
        alerts.list.chips.removeAllViews()
        Range.entries.forEach { r -> alerts.list.chips.addView(Widgets.chip(this, r.label, alertFilters.range == r) { alertFilters = alertFilters.copy(range = r); render() }) }
    }

    private companion object {
        /** Survives the screen being rebuilt (e.g. a theme switch), so nothing flashes empty. */
        var lastLibrary: Library? = null
    }
}
