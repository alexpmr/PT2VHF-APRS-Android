package com.pt2vhf.aprs.support

import java.security.KeyPairGenerator
import java.security.Signature
import java.time.Instant
import java.util.Base64

/*
 * PT2VHF Support: apoio aos testes.
 *
 * Todas as chaves daqui são DESCARTÁVEIS (TEST-ONLY): geradas em memória pelo JDK a cada execução e nunca
 * gravadas. Não são chaves de produção. Nenhum teste acessa a rede nem faz pagamento.
 */

const val NOW = 1_800_000_000L // 2027-01-15T08:00:00Z

/** Chave Pix fictícia de teste (domínio reservado .invalid): não pertence a ninguém. */
const val TEST_PIX_KEY = "teste-nao-usar@example.invalid"

fun iso(seconds: Long): String = Instant.ofEpochSecond(seconds).toString()

/** Chave Ed25519 de teste, descartável (TEST-ONLY). Assina com o provedor do JDK, verifica com o Tink do app. */
class TestKey {
    private val pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
    val publicRaw: ByteArray = pair.public.encoded.copyOfRange(pair.public.encoded.size - 32, pair.public.encoded.size)
    val keyId: String = SupportCrypto.keyId(publicRaw)
    val trusted: Map<String, String> = mapOf(keyId to Base64.getEncoder().encodeToString(publicRaw))

    fun rawSign(data: ByteArray): ByteArray =
        Signature.getInstance("Ed25519").run { initSign(pair.private); update(data); sign() }

    fun sign(data: ByteArray, keyId: String = this.keyId, algorithm: String = "ed25519"): ByteArray =
        sigFile(keyId, algorithm, Base64.getEncoder().encodeToString(rawSign(data)))
}

fun sigFile(keyId: String, algorithm: String, signature: String, extra: String = "", schemaVersion: String = "1"): ByteArray =
    """{"schema_version": $schemaVersion, "key_id": "$keyId", "algorithm": "$algorithm", "signature": "$signature"$extra}"""
        .toByteArray()

/** Monta um support.json (texto JSON) no formato publicado. Cada meio pode ser trocado por JSON cru. */
fun document(
    version: Long = 1,
    issued: Long = NOW - 3600,
    expires: Long = NOW + 30 * 86400L,
    enabled: Boolean = true,
    pix: String = pixJson(),
    bmc: String = """{"enabled": false, "url": ""}""",
    sponsors: String = """{"enabled": true, "url": "https://github.com/sponsors/alexpmr"}""",
    extraRoot: String = "",
): String = """{
 "schema_version": 1,
 "config_version": $version,
 "issued_at": "${iso(issued)}",
 "expires_at": "${iso(expires)}",
 "enabled": $enabled,
 "pix": $pix,
 "buy_me_a_coffee": $bmc,
 "github_sponsors": $sponsors$extraRoot
}"""

fun pixJson(
    enabled: String = "true",
    key: String = "\"$TEST_PIX_KEY\"",
    name: String = "\"TESTE NAO USAR\"",
    city: String = "\"BRASILIA\"",
    currency: String = "\"BRL\"",
    amounts: String = "[10, 25, 50, 100]",
    extra: String = "",
): String = """{"enabled": $enabled, "key": $key, "merchant_name": $name, "merchant_city": $city, "currency": $currency, "suggested_amounts": $amounts$extra}"""

fun config(json: String): SupportConfig =
    SupportSchema.validateConfig(StrictJson.parse(json.toByteArray(), SupportTrust.MAX_CONFIG_BYTES))

inline fun <reified E : Throwable> assertThrowsCode(code: String?, message: String = "", block: () -> Unit): E {
    try {
        block()
    } catch (e: Throwable) {
        if (e !is E) throw AssertionError("$message: esperado ${E::class.simpleName}, veio $e", e)
        if (code != null && e is SupportException) org.junit.Assert.assertEquals(message, code, e.code)
        return e
    }
    throw AssertionError("$message: esperado ${E::class.simpleName}, nada foi lançado")
}
