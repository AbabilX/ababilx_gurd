package com.ababilx.guard.store

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts saved text (notification text, phone numbers).
 *
 * Envelope: a random 256-bit data key does the work in memory ([Seal], fast). The data key is
 * stored only wrapped by a key that lives in the phone's Android Keystore and never leaves it,
 * so a copied database plus prefs file is still unreadable.
 * Blobs written before the envelope (Keystore per field) still open.
 */
object Vault {

    private const val ALIAS = "eye_vault_v1"
    private const val PREFS = "eye_vault"
    private const val WRAPPED = "data_key"
    private const val NONCE = 12

    @Volatile private var appContext: Context? = null
    private val keystoreKey: SecretKey by lazy { loadOrCreateKeystoreKey() }
    private val dataKey: ByteArray by lazy { loadOrCreateDataKey() }

    fun init(context: Context) { appContext = context.applicationContext }

    fun seal(text: String): ByteArray = Seal.seal(text, dataKey)

    /** Bytes (e.g. a key) sealed the same way, as Base64 text inside. */
    fun sealBytes(bytes: ByteArray): ByteArray = seal(android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP))

    /** Null when the blob does not open (changed, or made with another key). */
    fun openBytes(blob: ByteArray): ByteArray? =
        Seal.open(blob, dataKey)?.let { runCatching { android.util.Base64.decode(it, android.util.Base64.NO_WRAP) }.getOrNull() }

    fun open(blob: ByteArray?): String {
        if (blob == null || blob.isEmpty()) return ""
        if (Seal.isSealed(blob)) Seal.open(blob, dataKey)?.let { return it }
        return keystoreOpen(blob) ?: "(unreadable)"
    }

    @Synchronized
    private fun loadOrCreateDataKey(): ByteArray {
        val prefs = requireNotNull(appContext) { "Vault.init not called" }.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(WRAPPED, null)?.let { stored ->
            keystoreOpenBytes(Base64.decode(stored, Base64.NO_WRAP))?.let { return it }
        }
        val fresh = ByteArray(32).also { SecureRandom().nextBytes(it) }
        // commit(): the key must be on disk before any row is sealed with it.
        check(prefs.edit().putString(WRAPPED, Base64.encodeToString(keystoreSeal(fresh), Base64.NO_WRAP)).commit())
        return fresh
    }

    private fun keystoreSeal(bytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keystoreKey)
        return cipher.iv + cipher.doFinal(bytes)
    }

    private fun keystoreOpenBytes(blob: ByteArray): ByteArray? {
        if (blob.size <= NONCE) return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, keystoreKey, GCMParameterSpec(128, blob, 0, NONCE))
            cipher.doFinal(blob, NONCE, blob.size - NONCE)
        } catch (e: Exception) {
            null
        }
    }

    private fun keystoreOpen(blob: ByteArray): String? = keystoreOpenBytes(blob)?.let { String(it) }

    private fun loadOrCreateKeystoreKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply { init(spec) }
            .generateKey()
    }
}
