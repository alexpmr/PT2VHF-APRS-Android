package com.pt2vhf.aprs.support

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.Base64

/** Assinatura Ed25519 (porta de tests/test_support_core.py, classe Signature). Chaves descartáveis. */
class SupportCryptoTest {
    private val key = TestKey()
    private val raw = document().toByteArray()

    private fun verify(config: ByteArray, sig: ByteArray, trusted: Map<String, String> = key.trusted, revoked: Set<String> = emptySet()) =
        SupportCrypto.verify(config, sig, trusted, revoked)

    @Test fun validSignatureReturnsKeyId() {
        assertEquals(key.keyId, verify(raw, key.sign(raw)))
    }

    @Test fun changedByteIsRejected() {
        val sig = key.sign(raw)
        val changed = String(raw).replace("BRASILIA", "GOIANIA ").toByteArray()
        for (tampered in listOf(raw + ' '.code.toByte(), changed, raw.copyOf(raw.size - 1))) {
            assertThrowsCode<SupportSecurityException>("bad_signature") { verify(tampered, sig) }
        }
        // Um bit trocado em qualquer posição.
        for (i in listOf(0, raw.size / 2, raw.size - 1)) {
            val flipped = raw.copyOf().also { it[i] = (it[i].toInt() xor 1).toByte() }
            assertThrowsCode<SupportSecurityException>("bad_signature") { verify(flipped, sig) }
        }
    }

    @Test fun unknownKeyIsRejected() {
        assertThrowsCode<SupportSecurityException>("unknown_key") { verify(raw, TestKey().sign(raw)) }
    }

    @Test fun wrongKeyUnderTrustedIdIsRejected() {
        assertThrowsCode<SupportSecurityException>("bad_signature") { verify(raw, TestKey().sign(raw, keyId = key.keyId)) }
    }

    @Test fun revokedKeyIsRejectedEvenIfTrusted() {
        assertThrowsCode<SupportSecurityException>("revoked_key") { verify(raw, key.sign(raw), revoked = setOf(key.keyId)) }
    }

    @Test fun onlyEd25519IsAccepted() {
        for (algorithm in listOf("none", "ED25519", "hmac-sha256", "rsa", "", "ecdsa-p256")) {
            assertThrowsCode<SupportSecurityException>("signature_format", algorithm) {
                verify(raw, key.sign(raw, algorithm = algorithm))
            }
        }
    }

    @Test fun malformedSignatureFiles() {
        val good = Base64.getEncoder().encodeToString(key.rawSign(raw))
        val bad = listOf(
            ByteArray(0), "not json".toByteArray(), "[]".toByteArray(), "{}".toByteArray(),
            sigFile(key.keyId, "ed25519", good, extra = ", \"extra\": 1"),
            sigFile(key.keyId, "ed25519", "AAAA"),
            sigFile(key.keyId, "ed25519", "$good\\n"),
            sigFile(key.keyId, "ed25519", "*".repeat(88)),
            sigFile(key.keyId, "ed25519", good.replace("=", "")),                     // Base64 não canônico
            sigFile("../../etc", "ed25519", good),
            sigFile(key.keyId.uppercase(), "ed25519", good),
            sigFile(key.keyId, "ed25519", good, schemaVersion = "2"),
            sigFile(key.keyId, "ed25519", good, schemaVersion = "\"1\""),
            sigFile(key.keyId, "ed25519", good, extra = ", \"key_id\": \"${key.keyId}\""), // chave duplicada
            ByteArray(SupportTrust.MAX_SIGNATURE_BYTES + 1) { ' '.code.toByte() },
        )
        for (sig in bad) {
            assertThrowsCode<SupportSecurityException>("signature_format", String(sig).take(50)) { verify(raw, sig) }
        }
    }

    @Test fun missingSignatureNeverVerifies() {
        assertThrowsCode<SupportSecurityException>("signature_format") { verify(raw, ByteArray(0)) }
    }

    @Test fun noTrustedKeysMeansNothingVerifies() {
        assertThrowsCode<SupportSecurityException>(null) { verify(raw, key.sign(raw), trusted = emptyMap()) }
    }

    @Test fun multipleTrustedKeysAllowRotation() {
        val other = TestKey()
        val both = key.trusted + other.trusted
        assertEquals(other.keyId, verify(raw, other.sign(raw), both))
        assertEquals(key.keyId, verify(raw, key.sign(raw), both))
    }

    @Test fun keyIdIsFirst16HexOfSha256() {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.publicRaw).joinToString("") { "%02x".format(it) }
        assertEquals(digest.take(16), key.keyId)
    }

    @Test fun nonCanonicalTrustedKeyIsRefused() {
        val encoded = key.trusted.getValue(key.keyId)
        assertThrowsCode<SupportSecurityException>("trust") {
            verify(raw, key.sign(raw), trusted = mapOf(key.keyId to encoded.dropLast(1)))
        }
    }

    @Test fun embeddedTrustAnchorsAreConsistent() {
        for ((id, encoded) in SupportTrust.TRUSTED_KEYS) {
            val publicRaw = Base64.getDecoder().decode(encoded)
            assertEquals(32, publicRaw.size)
            assertEquals(id, SupportCrypto.keyId(publicRaw))
        }
        assertEquals("ed25519", SupportTrust.ALGORITHM)
        assertTrue(SupportTrust.CONFIG_URL.startsWith("https://www.pt2vhf.com/"))
        assertEquals(SupportTrust.CONFIG_URL + ".sig", SupportTrust.SIGNATURE_URL)
    }

    /** Exigido pela tarefa: as âncoras embutidas são exatamente a chave pública de produção, e nenhuma está revogada. */
    @Test fun trustedKeysAreExactlyTheProductionPublicKey() {
        assertEquals(mapOf("c166fd0e203c8a4c" to "wq5Jb4iLSJ4G1O1eb8aH+rUFa2HTVQFMLYbb8PUE9GQ="), SupportTrust.TRUSTED_KEYS)
        assertEquals(emptySet<String>(), SupportTrust.REVOKED_KEY_IDS)
    }
}
