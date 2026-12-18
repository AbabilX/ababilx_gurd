package com.ababilx.guard.ui

import com.ababilx.guard.log.AccessEvent
import com.ababilx.guard.log.Category
import org.junit.Assert.assertEquals
import org.junit.Test

class AppUsageTest {

    private fun e(pkg: String, cat: Category, time: Long, state: String = "top", rejected: Boolean = false, count: Int = 1) =
        AccessEvent(pkg, cat.ops.first(), cat, time, state, rejected, count)

    @Test
    fun oneRowPerAppWithTotals() {
        val events = listOf(
            e("gms", Category.LOCATION, 10, count = 24),
            e("gms", Category.LOCATION, 30, state = "bg", count = 6),
            e("gms", Category.CONTACTS, 20),
            e("chat", Category.CAMERA, 50),
        )

        val apps = AppUsage.group(events)

        assertEquals(2, apps.size)
        val gms = apps.single { it.packageName == "gms" }
        assertEquals(31, gms.uses)
        assertEquals(6, gms.backgroundUses)
        assertEquals(30L, gms.lastTime)
        assertEquals(listOf(Category.LOCATION, Category.CONTACTS), gms.categories)
        assertEquals(3, gms.events.size)
    }

    @Test
    fun blockedTriesAreCountedApartAndNotAsUses() {
        val apps = AppUsage.group(listOf(e("a", Category.SMS, 1), e("a", Category.SMS, 2, rejected = true, count = 4)))

        assertEquals(1, apps.single().uses)
        assertEquals(4, apps.single().blocked)
    }

    @Test
    fun appsWithBackgroundUseComeFirstThenMostUsed() {
        val apps = AppUsage.group(
            listOf(
                e("busy", Category.CAMERA, 1, count = 100),
                e("sneaky", Category.MICROPHONE, 1, state = "bg"),
                e("quiet", Category.CAMERA, 1),
            ),
        )

        assertEquals(listOf("sneaky", "busy", "quiet"), apps.map { it.packageName })
    }

    @Test
    fun eventsInsideAnAppAreNewestFirst() {
        val app = AppUsage.group(listOf(e("a", Category.CAMERA, 1), e("a", Category.CAMERA, 9), e("a", Category.CAMERA, 5))).single()

        assertEquals(listOf(9L, 5L, 1L), app.events.map { it.timeMillis })
    }

    @Test
    fun runningAppsComeFirstBackgroundBeforeOnScreen() {
        val running = mapOf("quiet" to com.ababilx.guard.log.RunState.ON_SCREEN, "spy" to com.ababilx.guard.log.RunState.BACKGROUND)
        val apps = AppUsage.group(
            listOf(e("busy", Category.CAMERA, 1, state = "bg", count = 100), e("quiet", Category.CAMERA, 1), e("spy", Category.CAMERA, 1)),
            running,
        )

        assertEquals(listOf("spy", "quiet", "busy"), apps.map { it.packageName })
        assertEquals(com.ababilx.guard.log.RunState.BACKGROUND, apps.first().running)
        assertEquals(null, apps.last().running)
    }

    @Test
    fun runningAppWithNoUseYetStillShows() {
        val apps = AppUsage.group(emptyList(), mapOf("music" to com.ababilx.guard.log.RunState.BACKGROUND))

        assertEquals("music", apps.single().packageName)
        assertEquals(0, apps.single().uses)
        assertEquals(emptyList<Category>(), apps.single().categories)
    }

    @Test
    fun nothingGivesNothing() {
        assertEquals(emptyList<AppUsage>(), AppUsage.group(emptyList()))
    }
}
