package com.pt2vhf.aprs.support

import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/** Meio Pix já validado. A chave fica só aqui (em memória) e nunca vai para a tela, o log ou a situação exposta. */
class PixMethod(val key: String, val keyType: String, val merchantName: String, val merchantCity: String,
                val amounts: List<BigDecimal>) {
    override fun toString() = "PixMethod(merchant=$merchantName)" // sem a chave
}

/** Configuração validada. Meio desabilitado = null. Datas em segundos desde 1970 (UTC). */
data class SupportConfig(
    val configVersion: Long,
    val issuedAt: Long,
    val expiresAt: Long,
    val enabled: Boolean,
    val pix: PixMethod?,
    val buyMeACoffee: String?,
    val githubSponsors: String?,
    val keyId: String = "",
) {
    val anyEnabled: Boolean get() = pix != null || buyMeACoffee != null || githubSponsors != null
}

/**
 * Esquema fechado da configuração (porta de `validate_config`/`check_validity` em `schema.py` do Mesh Analyzer).
 * Nenhum valor recebido é interpretado como HTML, caminho, SQL ou comando: tudo é conferido contra tipos, tamanhos e
 * formatos fechados, e campos desconhecidos são recusados.
 */
object SupportSchema {
    const val SCHEMA_VERSION = 1L
    private val TIMESTAMP = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z")
    private val FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss'Z'").withResolverStyle(ResolverStyle.STRICT)
    private val METHODS = linkedMapOf(
        "pix" to setOf("enabled", "key", "merchant_name", "merchant_city", "currency", "suggested_amounts"),
        "buy_me_a_coffee" to setOf("enabled", "url"),
        "github_sponsors" to setOf("enabled", "url"),
    )
    private val ROOT = setOf("schema_version", "config_version", "issued_at", "expires_at", "enabled") + METHODS.keys

    private fun schema(): Nothing = throw SupportSecurityException("schema")

    @Suppress("UNCHECKED_CAST")
    private fun obj(value: Any?, keys: Set<String>): Map<String, Any> {
        if (value !is Map<*, *> || value.keys != keys) schema()
        return value as Map<String, Any>
    }

    private fun timestamp(value: Any?): Long {
        if (value !is String || !TIMESTAMP.matches(value)) schema()
        return try {
            LocalDateTime.parse(value, FORMAT).toEpochSecond(ZoneOffset.UTC)
        } catch (e: DateTimeParseException) {
            schema()
        }
    }

    private fun pix(o: Map<String, Any>): PixMethod = try {
        require(o["currency"] == Pix.CURRENCY)
        val suggested = o["suggested_amounts"]
        require(suggested is List<*> && suggested.size in 1..Pix.MAX_PRESETS)
        val amounts = suggested.map { Pix.suggestedAmount(it) }
        require(amounts.toSet().size == amounts.size)
        val key = o["key"] as? String ?: throw IllegalArgumentException()
        val name = o["merchant_name"] as? String ?: throw IllegalArgumentException()
        val city = o["merchant_city"] as? String ?: throw IllegalArgumentException()
        val method = PixMethod(key, Pix.keyType(key), Pix.merchantText(name, 25), Pix.merchantText(city, 15), amounts)
        // Garante que o BR Code fecha com estes dados antes de aceitar a configuração.
        Pix.buildPayload(method.key, method.merchantName, method.merchantCity, Pix.CUSTOM_MAX)
        method
    } catch (e: IllegalArgumentException) {
        throw SupportSecurityException("pix")
    }

    private fun link(kind: String, o: Map<String, Any>): String = try {
        SupportUrls.validate(kind, o["url"] as? String)
    } catch (e: IllegalArgumentException) {
        throw SupportSecurityException("url")
    }

    /**
     * Confere o documento já lido por [StrictJson] e devolve a configuração normalizada. Um meio desabilitado não
     * tem o resto conferido nem usado. Com o `enabled` geral desligado, todos os meios ficam desabilitados.
     */
    fun validateConfig(document: Map<String, Any>): SupportConfig {
        val doc = obj(document, ROOT)
        if (doc["schema_version"] != SCHEMA_VERSION) schema()
        val enabled = doc["enabled"] as? Boolean ?: schema()
        val version = doc["config_version"] as? Long ?: schema()
        if (version !in 1..StrictJson.MAX_INT) schema()
        val issued = timestamp(doc["issued_at"])
        val expires = timestamp(doc["expires_at"])
        if (expires - issued !in 1..SupportTrust.MAX_VALIDITY_SECONDS) schema()
        val methods = METHODS.mapValues { (name, keys) ->
            val o = obj(doc[name], keys)
            val on = o["enabled"] as? Boolean ?: schema()
            when {
                !on -> null
                name == "pix" -> pix(o)
                else -> link(name, o)
            }
        }
        return SupportConfig(
            configVersion = version, issuedAt = issued, expiresAt = expires, enabled = enabled,
            pix = if (enabled) methods["pix"] as PixMethod? else null,
            buyMeACoffee = if (enabled) methods["buy_me_a_coffee"] as String? else null,
            githubSponsors = if (enabled) methods["github_sponsors"] as String? else null,
        )
    }

    /** A configuração vale agora? Vencida ou emitida no futuro (além da tolerância) não vale. */
    fun checkValidity(config: SupportConfig, now: Long) {
        if (now >= config.expiresAt) throw SupportSecurityException("expired")
        if (config.issuedAt > now + SupportTrust.CLOCK_TOLERANCE_SECONDS) throw SupportSecurityException("not_yet_valid")
    }
}
