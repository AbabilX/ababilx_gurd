package com.ababilx.guard.adb

import android.content.Context
import android.os.Build
import com.ababilx.guard.store.Vault
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import java.io.ByteArrayInputStream
import java.io.File
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec

/**
 * Guard's identity towards the phone's own Wireless debugging: an RSA key and a certificate,
 * made once, kept sealed with Guard's vault key (so a copied file is useless).
 */
class GuardAdb private constructor(context: Context) : AbsAdbConnectionManager() {

    private val keyFile = File(context.filesDir, "adb_key.sealed")
    private val certFile = File(context.filesDir, "adb_cert.sealed")
    private val privateKey: PrivateKey
    private val certificate: Certificate

    init {
        Vault.init(context)
        setApi(Build.VERSION.SDK_INT)
        val stored = runCatching { load() }.getOrNull()
        if (stored != null) {
            privateKey = stored.first; certificate = stored.second
        } else {
            val made = make()
            privateKey = made.first; certificate = made.second
            keyFile.writeBytes(Vault.sealBytes(privateKey.encoded))
            certFile.writeBytes(Vault.sealBytes(certificate.encoded))
        }
    }

    override fun getPrivateKey(): PrivateKey = privateKey
    override fun getCertificate(): Certificate = certificate
    override fun getDeviceName(): String = "AbabilX Guard"

    private fun load(): Pair<PrivateKey, Certificate>? {
        if (!keyFile.exists() || !certFile.exists()) return null
        val key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(Vault.openBytes(keyFile.readBytes()) ?: return null))
        val cert = CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(Vault.openBytes(certFile.readBytes()) ?: return null))
        return key to cert
    }

    /** A fresh RSA key and its self-signed certificate (adb only checks the key). */
    private fun make(): Pair<PrivateKey, Certificate> {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048, SecureRandom()) }.generateKeyPair()
        val der = SelfSigned.certificate(pair, "AbabilX Guard", validDays = 3650, nowMillis = System.currentTimeMillis())
        return pair.private to CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(der))
    }

    companion object {
        @Volatile private var instance: GuardAdb? = null
        fun get(context: Context): GuardAdb =
            instance ?: synchronized(this) { instance ?: GuardAdb(context.applicationContext).also { instance = it } }
    }
}
