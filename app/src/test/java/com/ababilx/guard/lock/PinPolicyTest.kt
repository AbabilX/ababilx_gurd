package com.ababilx.guard.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinPolicyTest {

    @Test
    fun onlyFourDigitsAreValid() {
        assertTrue(PinPolicy.isValidPin("0427"))
        assertFalse(PinPolicy.isValidPin("123"))
        assertFalse(PinPolicy.isValidPin("12345"))
        assertFalse(PinPolicy.isValidPin("12a4"))
        assertFalse(PinPolicy.isValidPin("١٢٣٤")) // Arabic-Indic digits are not 0-9
    }

    @Test
    fun noWaitBeforeFiveMisses() {
        assertEquals(0L, PinPolicy.lockoutMillis(0))
        assertEquals(0L, PinPolicy.lockoutMillis(4))
    }

    @Test
    fun waitDoublesAfterEachFurtherMiss() {
        assertEquals(30_000L, PinPolicy.lockoutMillis(5))
        assertEquals(60_000L, PinPolicy.lockoutMillis(6))
        assertEquals(120_000L, PinPolicy.lockoutMillis(7))
    }

    @Test
    fun waitIsCappedAtOneHour() {
        assertEquals(3_600_000L, PinPolicy.lockoutMillis(50))
        assertEquals(3_600_000L, PinPolicy.lockoutMillis(Int.MAX_VALUE))
    }

    @Test
    fun hashMatchesOnlyTheSamePin() {
        val salt = PinHash.newSalt()
        val hash = PinHash.hash("0427", salt)

        assertTrue(PinHash.matches("0427", salt, hash))
        assertFalse(PinHash.matches("0428", salt, hash))
    }

    @Test
    fun sameSaltNeverReused() {
        assertNotEquals(PinHash.newSalt().toList(), PinHash.newSalt().toList())
    }

    @Test
    fun hashDependsOnSalt() {
        val a = PinHash.hash("0427", PinHash.newSalt())
        val b = PinHash.hash("0427", PinHash.newSalt())
        assertNotEquals(a.toList(), b.toList())
    }
}
