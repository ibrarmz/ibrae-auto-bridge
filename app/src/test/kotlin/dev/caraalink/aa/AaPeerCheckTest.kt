package dev.caraalink.aa

import java.io.File
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Uses the app's own bundled chain as fixtures: the JVC Kenwood leaf is
 * issued by the same Google Automotive Link CA that signs Android Auto's
 * CarService leaf, so it stands in for "a certificate from that CA".
 */
class AaPeerCheckTest {
    private val bundled: List<X509Certificate> =
        File("src/main/assets/aa/headunit.crt").inputStream().use { input ->
            CertificateFactory.getInstance("X.509").generateCertificates(input).map { it as X509Certificate }
        }
    private val leaf = bundled[0]
    private val anchor = AaPeerCheck.findAnchor(bundled)!!

    @Test
    fun theBundledCaIsTheOneAndroidAutoPresented() {
        assertEquals(AaPeerCheck.GOOGLE_AUTOMOTIVE_LINK_CA_SHA256, AaIdentity.fingerprint(anchor))
    }

    @Test
    fun acceptsALeafSignedByGoogleAutomotiveLink() {
        assertNull(AaPeerCheck.problem(listOf(leaf, anchor), anchor))
        assertNull(AaPeerCheck.problem(listOf(leaf), anchor)) // the CA needn't be sent
    }

    @Test
    fun refusesAnythingElse() {
        assertNotNull(AaPeerCheck.problem(emptyList(), anchor))
        assertNotNull(AaPeerCheck.problem(listOf(anchor), anchor))
        // A certificate checked against the wrong issuer fails on name or signature.
        assertNotNull(AaPeerCheck.problem(listOf(anchor), leaf))
    }

    @Test
    fun noAnchorWhenTheCaIsMissing() {
        assertNull(AaPeerCheck.findAnchor(listOf(leaf)))
    }
}
