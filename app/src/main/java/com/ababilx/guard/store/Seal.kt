package com.ababilx.guard.store

import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM with a key held in memory. Fast (microseconds), unlike a Keystore call per field.
 * Blob = "PK2" + 12-byte nonce + ciphertext+tag. The marker tells new blobs from the old format.
 */
object Seal {

    private val MARK = byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), '2'.code.toByte())
    private const val NONCE = 12
    private val random = SecureRandom()

    fun isSealed(blob: ByteArray): Boolean =
        blob.size >= MARK.size + NONCE + 16 && MARK.indices.all { blob[it] == MARK[it] }

    fun seal(text: String, key: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        return MARK + nonce + cipher.doFinal(text.toByteArray())
    }

    /** Null when the blob is not ours, was changed, or the key is wrong. */
    fun open(blob: ByteArray, key: ByteArray): String? {
        if (!isSealed(blob)) return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, blob, MARK.size, NONCE))
            String(cipher.doFinal(blob, MARK.size + NONCE, blob.size - MARK.size - NONCE))
        } catch (e: AEADBadTagException) {
            null
        }
    }
}
