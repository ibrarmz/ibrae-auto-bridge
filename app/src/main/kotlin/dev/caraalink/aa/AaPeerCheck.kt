package dev.caraalink.aa

import java.security.cert.X509Certificate

/**
 * IBRAE Link (2026-12-05), audit V-01: checks that the TLS peer on
 * 127.0.0.1:5277 really is Android Auto before any microphone audio, touch or
 * video goes to it. Until now any certificate was accepted, so another app
 * listening on that port could pose as Android Auto.
 *
 * Evidence: in every session of the 2026-12-05 car tests Android Auto
 * presented the chain 'O=CarService' (leaf) issued by 'O=Google Automotive
 * Link', and that issuer's SHA-256 (49:E5:2E:FC:...:D1:7F) is exactly the CA
 * already bundled as the second certificate of assets/aa/headunit.crt
 * (self-signed, valid 2014-06-06..2044-06-05). So the peer's leaf must be
 * signed by that bundled CA; the CA's key comes from our own APK, never from
 * the peer.
 *
 * Validity dates are not checked on purpose: the phone's leaf dates were not
 * captured, and a wrong phone clock must not lock the owner out. The
 * signature is what proves who the peer is.
 *
 * Limit (stated so nobody over-trusts this): the CarService leaf key ships
 * inside every Android Auto install, so a determined attacker who extracts it
 * could still pass. This stops any app that presents its own certificate.
 */
object AaPeerCheck {
    /** SHA-256 of the Google Automotive Link CA, as seen from Android Auto and bundled in headunit.crt. */
    const val GOOGLE_AUTOMOTIVE_LINK_CA_SHA256 =
        "49:E5:2E:FC:13:AD:2E:D0:9F:20:4C:3B:10:69:8B:D8:4B:B7:10:5F:51:05:58:AA:14:B8:11:9A:5C:4A:D1:7F"

    /** The pinned CA among [certs] (our own bundled chain), or null if it isn't there. */
    fun findAnchor(certs: List<X509Certificate>): X509Certificate? =
        certs.firstOrNull { AaIdentity.fingerprint(it) == GOOGLE_AUTOMOTIVE_LINK_CA_SHA256 }

    /** Null if [peerChain] is Android Auto's (leaf signed by [anchor]); otherwise why it isn't. */
    fun problem(peerChain: List<X509Certificate>, anchor: X509Certificate): String? {
        val leaf = peerChain.firstOrNull() ?: return "no certificate"
        if (AaIdentity.fingerprint(leaf) == AaIdentity.fingerprint(anchor)) return "the CA itself as the leaf"
        if (leaf.issuerX500Principal != anchor.subjectX500Principal) {
            return "issued by '${leaf.issuerX500Principal.name}', not Google Automotive Link"
        }
        return try {
            leaf.verify(anchor.publicKey)
            null
        } catch (e: Exception) {
            "not signed by Google Automotive Link (${e.javaClass.simpleName})"
        }
    }
}
