package com.ababilx.guard.adb

import java.io.ByteArrayInputStream
import java.security.KeyPairGenerator
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SelfSignedTest {

    private val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()

    @Test
    fun javaReadsItAndTheSignatureChecksOut() {
        val der = SelfSigned.certificate(pair, "AbabilX Guard", validDays = 3650, nowMillis = 1_800_000_000_000L)
        val cert = CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(der)) as X509Certificate

        cert.verify(pair.public) // throws if the signature is wrong
        assertEquals("CN=AbabilX Guard", cert.subjectX500Principal.name)
        assertEquals(cert.subjectX500Principal, cert.issuerX500Principal)
        assertEquals(pair.public, cert.publicKey)
        assertEquals(3, cert.version)
        assertEquals("SHA256withRSA", cert.sigAlgName)
        assertTrue(cert.notAfter.time - cert.notBefore.time >= 3650L * 24 * 60 * 60 * 1000 - 1000)
    }

    @Test
    fun eachCertificateGetsADifferentSerial() {
        val a = SelfSigned.certificate(pair, "x", 1, 1_800_000_000_000L)
        val b = SelfSigned.certificate(pair, "x", 1, 1_800_000_000_000L)
        val f = CertificateFactory.getInstance("X.509")
        val sa = (f.generateCertificate(ByteArrayInputStream(a)) as X509Certificate).serialNumber
        val sb = (f.generateCertificate(ByteArrayInputStream(b)) as X509Certificate).serialNumber
        assertTrue(sa != sb)
        assertTrue(sa.signum() > 0)
    }
}
