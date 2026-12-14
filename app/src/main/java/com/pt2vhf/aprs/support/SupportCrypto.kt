package com.pt2vhf.aprs.support

import com.google.crypto.tink.subtle.Ed25519Verify
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.util.Base64

/**
 * Verificação da assinatura Ed25519 da configuração (porta de `crypto.py` do Mesh Analyzer).
 *
 * A assinatura cobre os bytes de `support.json` exatamente como foram baixados, e é conferida antes de o JSON ser
 * interpretado. `support.json.sig`: `{"schema_version": 1, "key_id": "<16 hex>", "algorithm": "ed25519",
 * "signature": "<Base64 de 64 bytes>"}`. O key_id só escolhe qual chave embutida usar; nunca traz uma chave.
 *
 * Toda a matemática fica com o Google Tink (`Ed25519Verify`, Java puro, funciona desde o Android 5): o Android só
 * tem Ed25519 nativo a partir da API 33, e o app atende a API 26. Aqui não há criptografia própria.
 */
object SupportCrypto {
    private const val SIGNATURE_SCHEMA_VERSION = 1L
    private val KEY_ID = Regex("[0-9a-f]{16}")

    fun keyId(publicRaw: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(publicRaw).joinToString("") { "%02x".format(it) }.take(16)

    /** Base64 canônico (o que voltar a codificar tem de dar o mesmo texto) com exatamente [size] bytes. */
    private fun canonicalBase64(encoded: Any?, size: Int): ByteArray? {
        if (encoded !is String) return null
        val raw = try {
            Base64.getDecoder().decode(encoded)
        } catch (e: IllegalArgumentException) {
            return null
        }
        if (raw.size != size || Base64.getEncoder().encodeToString(raw) != encoded) return null
        return raw
    }

    fun decodePublicKey(encoded: String): ByteArray =
        canonicalBase64(encoded, 32) ?: throw SupportSecurityException("trust")

    /** Lê `support.json.sig` e devolve (key_id, assinatura). */
    fun parseSignatureFile(raw: ByteArray): Pair<String, ByteArray> {
        val doc = try {
            StrictJson.parse(raw, SupportTrust.MAX_SIGNATURE_BYTES)
        } catch (e: SupportSecurityException) {
            throw SupportSecurityException("signature_format")
        }
        if (doc.keys != setOf("schema_version", "key_id", "algorithm", "signature")) throw SupportSecurityException("signature_format")
        if (doc["schema_version"] != SIGNATURE_SCHEMA_VERSION) throw SupportSecurityException("signature_format")
        if (doc["algorithm"] != SupportTrust.ALGORITHM) throw SupportSecurityException("signature_format")
        val identifier = doc["key_id"]
        if (identifier !is String || !KEY_ID.matches(identifier)) throw SupportSecurityException("signature_format")
        val signature = canonicalBase64(doc["signature"], 64) ?: throw SupportSecurityException("signature_format")
        return identifier to signature
    }

    /**
     * Confere a assinatura de [config]. Devolve o key_id usado ou lança [SupportSecurityException].
     * Ordem: formato do arquivo de assinatura, chave revogada, chave desconhecida, assinatura.
     */
    fun verify(
        config: ByteArray,
        signatureFile: ByteArray,
        trusted: Map<String, String> = SupportTrust.TRUSTED_KEYS,
        revoked: Set<String> = SupportTrust.REVOKED_KEY_IDS,
    ): String {
        val (identifier, signature) = parseSignatureFile(signatureFile)
        if (identifier in revoked) throw SupportSecurityException("revoked_key")
        val encoded = trusted[identifier] ?: throw SupportSecurityException("unknown_key")
        val publicRaw = decodePublicKey(encoded)
        if (keyId(publicRaw) != identifier) throw SupportSecurityException("trust")
        try {
            Ed25519Verify(publicRaw).verify(signature, config)
        } catch (e: GeneralSecurityException) {
            throw SupportSecurityException("bad_signature")
        }
        return identifier
    }
}
