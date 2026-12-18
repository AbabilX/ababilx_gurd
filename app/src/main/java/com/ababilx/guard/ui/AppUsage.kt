package com.ababilx.guard.ui

import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import com.ababilx.guard.log.RunState

/** Everything one app did, for the per-app list and its bottom sheet. [running] = null when not running now. */
data class AppUsage(
    val packageName: String,
    val uses: Int,
    val backgroundUses: Int,
    val blocked: Int,
    val lastTime: Long,
    val categories: List<Category>,
    val events: List<AccessEvent>,
    val running: RunState? = null,
) {
    companion object {
        /**
         * One row per app. Order: running in the background, running on screen, then apps that
         * used something in the background, then the busiest. A running app shows even with no use yet.
         */
        fun group(events: List<AccessEvent>, running: Map<String, RunState> = emptyMap()): List<AppUsage> {
            val byApp = events.groupBy { it.packageName }
            val packages = byApp.keys + running.keys
            return packages.map { pkg -> build(pkg, byApp[pkg].orEmpty(), running[pkg]) }
                .sortedWith(
                    compareBy<AppUsage> { rank(it.running) }
                        .thenByDescending { it.backgroundUses > 0 }
                        .thenByDescending { it.uses },
                )
        }

        private fun rank(state: RunState?) = when (state) {
            RunState.BACKGROUND -> 0
            RunState.ON_SCREEN -> 1
            null -> 2
        }

        private fun build(pkg: String, list: List<AccessEvent>, running: RunState?): AppUsage {
            val allowed = list.filter { !it.rejected }
            return AppUsage(
                packageName = pkg,
                uses = allowed.sumOf { it.count },
                backgroundUses = allowed.filter { it.inBackground }.sumOf { it.count },
                blocked = list.filter { it.rejected }.sumOf { it.count },
                lastTime = list.maxOfOrNull { it.timeMillis } ?: 0L,
                categories = list.groupBy { it.category }.entries.sortedByDescending { (_, e) -> e.sumOf { it.count } }.map { it.key },
                events = list.sortedByDescending { it.timeMillis },
                running = running,
            )
        }
    }
}
