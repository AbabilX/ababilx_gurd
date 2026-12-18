package com.ababilx.guard.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryTest {

    @Test
    fun mapsTrackedOps() {
        assertEquals(Category.LOCATION, Category.forOp("FINE_LOCATION"))
        assertEquals(Category.LOCATION, Category.forOp("COARSE_LOCATION"))
        assertEquals(Category.MICROPHONE, Category.forOp("RECORD_AUDIO"))
        assertEquals(Category.CAMERA, Category.forOp("CAMERA"))
        assertEquals(Category.CONTACTS, Category.forOp("READ_CONTACTS"))
        assertEquals(Category.SMS, Category.forOp("READ_SMS"))
        assertEquals(Category.SMS, Category.forOp("RECEIVE_SMS"))
        assertEquals(Category.CALL_LOG, Category.forOp("READ_CALL_LOG"))
        assertEquals(Category.CLIPBOARD, Category.forOp("READ_CLIPBOARD"))
        assertEquals(Category.NOTIFICATIONS, Category.forOp("ACCESS_NOTIFICATIONS"))
    }

    @Test
    fun ignoresOtherOps() {
        assertNull(Category.forOp("VIBRATE"))
        assertNull(Category.forOp("WRITE_CLIPBOARD"))
        assertNull(Category.forOp(""))
    }

    @Test
    fun backgroundStates() {
        assertFalse(AppState.isBackground("top"))
        assertFalse(AppState.isBackground("fg"))
        assertTrue(AppState.isBackground("fgsvc"))
        assertTrue(AppState.isBackground("bg"))
        assertTrue(AppState.isBackground("cch"))
    }
}
