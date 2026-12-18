package com.ababilx.guard.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeChoiceTest {

    // Android's UiModeManager values: MODE_NIGHT_AUTO = 0, MODE_NIGHT_NO = 1, MODE_NIGHT_YES = 2.
    @Test
    fun mapsAndroidNightModes() {
        assertEquals(ThemeChoice.LIGHT, ThemeChoice.fromNightMode(1))
        assertEquals(ThemeChoice.BLACK, ThemeChoice.fromNightMode(2))
    }

    @Test
    fun anythingElseMeansBlackTheDefault() {
        assertEquals(ThemeChoice.BLACK, ThemeChoice.fromNightMode(0))
        assertEquals(ThemeChoice.BLACK, ThemeChoice.fromNightMode(99))
    }

    @Test
    fun eachChoiceHasItsNightMode() {
        assertEquals(1, ThemeChoice.LIGHT.nightMode)
        assertEquals(2, ThemeChoice.BLACK.nightMode)
    }
}
