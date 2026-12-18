package com.ababilx.guard.store

import java.security.SecureRandom
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SealTest {

    private val key = ByteArray(32).also { SecureRandom().nextBytes(it) }

    @Test
    fun roundTrip() {
        val blob = Seal.seal("Your OTP is 1234 🙂", key)
        assertEquals("Your OTP is 1234 🙂", Seal.open(blob, key))
    }

    @Test
    fun blobIsMarkedAndNeverPlainText() {
        val blob = Seal.seal("secret text", key)
        assertTrue(Seal.isSealed(blob))
        assertFalse(String(blob, Charsets.ISO_8859_1).contains("secret"))
    }

    @Test
    fun sameTextTwiceGivesDifferentBlobs() {
        assertFalse(Seal.seal("hi", key).contentEquals(Seal.seal("hi", key)))
    }

    @Test
    fun wrongKeyOrTamperedBlobOpensToNull() {
        val blob = Seal.seal("hi", key)
        val other = ByteArray(32).also { SecureRandom().nextBytes(it) }
        assertNull(Seal.open(blob, other))
        val tampered = blob.copyOf().also { it[it.size - 1] = (it[it.size - 1] + 1).toByte() }
        assertNull(Seal.open(tampered, key))
    }

    @Test
    fun oldFormatIsNotMistakenForNew() {
        assertFalse(Seal.isSealed(ByteArray(40) { 7 }))
        assertFalse(Seal.isSealed(byteArrayOf()))
        assertNull(Seal.open(byteArrayOf(1, 2, 3), key))
    }

    @Test
    fun emptyTextWorks() {
        val blob = Seal.seal("", key)
        assertArrayEquals(byteArrayOf(), Seal.open(blob, key)!!.toByteArray())
    }
}
