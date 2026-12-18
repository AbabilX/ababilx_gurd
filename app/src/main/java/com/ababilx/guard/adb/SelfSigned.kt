package com.ababilx.guard.adb

import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyPair
import java.security.SecureRandom
import java.security.Signature
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * A minimal self-signed X.509 v3 certificate (SHA256withRSA), written as plain DER.
 * adb's TLS only checks the key inside, so name and dates are just placeholders.
 */
object SelfSigned {

    // 1.2.840.113549.1.1.11 = sha256WithRSAEncryption; 2.5.4.3 = commonName
    private val SHA256_RSA = byteArrayOf(0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x0B)
    private val COMMON_NAME = byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x03)

    fun certificate(pair: KeyPair, name: String, validDays: Int, nowMillis: Long): ByteArray {
        val algorithm = seq(SHA256_RSA, byteArrayOf(0x05, 0x00)) // + NULL parameters
        val dn = seq(set(seq(COMMON_NAME, tlv(0x0C, name.toByteArray())))) // UTF8String
        val serial = BigInteger(63, SecureRandom()).add(BigInteger.ONE)
        val tbs = seq(
            tlv(0xA0, tlv(0x02, byteArrayOf(2))), // [0] version v3
            tlv(0x02, serial.toByteArray()),
            algorithm,
            dn,
            seq(time(nowMillis), time(nowMillis + validDays * 86_400_000L)),
            dn,
            pair.public.encoded, // SubjectPublicKeyInfo, already DER
        )
        val signature = Signature.getInstance("SHA256withRSA").run { initSign(pair.private); update(tbs); sign() }
        return seq(tbs, algorithm, tlv(0x03, byteArrayOf(0) + signature)) // BIT STRING, 0 unused bits
    }

    private fun time(millis: Long): ByteArray {
        val format = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return tlv(0x18, format.format(Date(millis)).toByteArray()) // GeneralizedTime
    }

    private fun seq(vararg parts: ByteArray) = tlv(0x30, parts.fold(ByteArray(0)) { a, b -> a + b })
    private fun set(vararg parts: ByteArray) = tlv(0x31, parts.fold(ByteArray(0)) { a, b -> a + b })

    private fun tlv(tag: Int, value: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val n = value.size
        when {
            n < 0x80 -> out.write(n)
            n < 0x100 -> { out.write(0x81); out.write(n) }
            n < 0x10000 -> { out.write(0x82); out.write(n shr 8); out.write(n and 0xFF) }
            else -> { out.write(0x83); out.write(n shr 16); out.write((n shr 8) and 0xFF); out.write(n and 0xFF) }
        }
        out.write(value)
        return out.toByteArray()
    }
}
