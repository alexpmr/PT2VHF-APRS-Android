package com.pt2vhf.aprs.support

import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Situação para a tela. Nunca leva a chave Pix. */
data class SupportStatus(
    val state: String,          // ok, loading, unavailable
    val reason: String,         // ok, loading, offline, blocked, expired, disabled, unconfigured
    val pix: PixInfo? = null,
    val buyMeACoffee: String? = null,
    val githubSponsors: String? = null,
    val site: String = SupportTrust.SITE_URL,
) {
    val available: Boolean get() = state == "ok"
    val anyEnabled: Boolean get() = pix != null || buyMeACoffee != null || githubSponsors != null
}

data class PixInfo(val merchantName: String, val merchantCity: String, val amounts: List<String>,
                   val minAmount: String, val maxAmount: String)

/** Pix gerado no aparelho. [payload] é o código que o botão Copiar usa (em memória, não o texto da tela). */
class PixCode(val amount: String?, val payload: String, val qr: List<String>, val merchantName: String,
              val merchantCity: String) {
    override fun toString() = "PixCode(merchant=$merchantName)" // sem chave, valor nem payload
}

/**
 * Orquestra o PT2VHF Support (#110): busca, valida, guarda e expõe a configuração de apoio
 * (porta de `service.py` do Mesh Analyzer v0.7.0).
 *
 * - Nada é buscado até a tela de apoio pedir [status]; a busca roda em segundo plano ([spawn]) e nenhuma falha daqui
 *   interrompe o restante do app. Nenhuma outra função do app usa este módulo.
 * - Só vale configuração com assinatura Ed25519 de chave embutida, não revogada, dentro da validade e sem retrocesso
 *   de versão. Não existe caminho sem assinatura.
 * - Falha de rede: usa o cache, se ele passar de novo em todas as validações e tiver até 24 h.
 * - Falha de segurança: desabilita, apaga o cache e mantém o bloqueio até uma nova validação bem-sucedida.
 * - Os logs levam só códigos de motivo: nunca chaves, payloads Pix, valores ou dados pessoais.
 */
class SupportService(
    directory: File,
    private val fetch: (String, Int) -> ByteArray,
    private val now: () -> Long = { System.currentTimeMillis() / 1000 },
    private val spawn: (() -> Unit) -> Unit = { task -> Thread(task, "pt2vhf-support").apply { isDaemon = true }.start() },
    private val trusted: Map<String, String> = SupportTrust.TRUSTED_KEYS,
    private val revoked: Set<String> = SupportTrust.REVOKED_KEY_IDS,
    private val log: (String) -> Unit = {},
) {
    companion object {
        /** Espera mínima antes de tentar de novo: 60 s, dobrando a cada falha, até 1 h. */
        fun backoff(failures: Long): Long {
            if (failures <= 0) return 0
            val shift = minOf(failures - 1, 20).toInt()
            return minOf(SupportTrust.BACKOFF_BASE_SECONDS shl shift, SupportTrust.BACKOFF_MAX_SECONDS)
        }

        private fun sha256(data: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }
    }

    private val store = SupportStore(directory)
    private val lock = Any()
    private var state: SupportState? = null      // carregado do disco no primeiro uso
    private var config: SupportConfig? = null    // configuração validada em uso
    private var fetchedAt = 0L
    private var reason = "offline"
    private var refreshing = false

    // --- consulta --------------------------------------------------------------------------------------------------

    /** Situação atual. Não bloqueia; dispara a busca em segundo plano se for a hora. Nunca lança. */
    fun status(): SupportStatus {
        if (trusted.isEmpty()) return snapshot(null, "unconfigured", false)
        return try {
            var start = false
            synchronized(lock) {
                val t = now()
                if (state == null) {
                    state = store.loadState()
                    reason = if (state!!.blocked) "blocked" else "offline"
                    loadCache(t)
                }
                expire(t)
                if (!refreshing && due(t)) {
                    refreshing = true
                    start = true
                }
            }
            if (start) {
                try {
                    spawn(::refreshGuarded)
                } catch (e: Throwable) {
                    synchronized(lock) { refreshing = false }
                }
            }
            synchronized(lock) {
                expire(now())
                snapshot(config, reason, refreshing)
            }
        } catch (e: Throwable) {
            log("PT2VHF Support: falha inesperada (${e.javaClass.simpleName}); contribuições indisponíveis")
            snapshot(null, "offline", false)
        }
    }

    /** Endereço validado de um meio por link, conferido de novo na hora de abrir. */
    fun url(method: String): String {
        val current = current()
        val url = when (method) {
            "buy_me_a_coffee" -> current?.buyMeACoffee
            "github_sponsors" -> current?.githubSponsors
            else -> null
        } ?: throw IllegalStateException("indisponível")
        return SupportUrls.validate(method, url)
    }

    /**
     * Pix Copia e Cola e matriz do QR, a partir da configuração validada. [amount]: texto digitado; null gera código
     * de valor livre, em que quem paga informa o valor no aplicativo do banco.
     */
    fun pix(amount: String?): PixCode {
        val method = current()?.pix ?: throw IllegalStateException("indisponível")
        val value = amount?.let { Pix.parseAmount(it) }
        return code(method, value)
    }

    /** Pix com um dos valores sugeridos pela configuração assinada (pela posição na lista). */
    fun pixSuggested(index: Int): PixCode {
        val method = current()?.pix ?: throw IllegalStateException("indisponível")
        require(index in method.amounts.indices) { "Valor sugerido inválido" }
        return code(method, method.amounts[index])
    }

    private fun code(method: PixMethod, value: java.math.BigDecimal?): PixCode {
        val payload = Pix.buildPayload(method.key, method.merchantName, method.merchantCity, value)
        return PixCode(value?.let { Pix.formatAmount(it) }, payload, Pix.qrRows(payload), method.merchantName, method.merchantCity)
    }

    private fun current(): SupportConfig? {
        if (synchronized(lock) { state == null }) status()
        synchronized(lock) {
            expire(now())
            return config
        }
    }

    private fun snapshot(config: SupportConfig?, reason: String, refreshing: Boolean): SupportStatus {
        if (config != null) {
            val pix = config.pix?.let { p ->
                PixInfo(p.merchantName, p.merchantCity, p.amounts.map { Pix.formatAmount(it) },
                    Pix.formatAmount(Pix.CUSTOM_MIN), Pix.formatAmount(Pix.CUSTOM_MAX))
            }
            return if (config.anyEnabled) {
                SupportStatus("ok", "ok", pix, config.buyMeACoffee, config.githubSponsors)
            } else {
                SupportStatus("unavailable", "disabled") // configuração válida, sem meio habilitado
            }
        }
        if (refreshing) return SupportStatus("loading", "loading")
        return SupportStatus("unavailable", reason)
    }

    // --- estado em memória (sempre com lock) ----------------------------------------------------------------------

    /** Assinatura primeiro; só então o JSON é interpretado. Devolve (configuração, sha256). */
    private fun validate(configRaw: ByteArray, signatureRaw: ByteArray, t: Long): Pair<SupportConfig, String> {
        val signer = SupportCrypto.verify(configRaw, signatureRaw, trusted, revoked)
        val parsed = SupportSchema.validateConfig(StrictJson.parse(configRaw, SupportTrust.MAX_CONFIG_BYTES)).copy(keyId = signer)
        SupportSchema.checkValidity(parsed, t)
        val digest = sha256(configRaw)
        val s = state!!
        if (parsed.configVersion < s.maxVersion) throw SupportSecurityException("rollback")
        if (parsed.configVersion == s.maxVersion && digest != s.maxSha256) throw SupportSecurityException("version_reused")
        return parsed to digest
    }

    private fun loadCache(t: Long) {
        val s = state!!
        val cached = store.loadCache()
        if (s.blocked || cached == null) return
        try {
            val age = t - s.fetchedAt
            if (age !in -SupportTrust.CLOCK_TOLERANCE_SECONDS..SupportTrust.CACHE_MAX_AGE_SECONDS) throw SupportSecurityException("cache_age")
            val (valid, _) = validate(cached.first, cached.second, t)
            if (valid.configVersion != s.maxVersion) throw SupportSecurityException("cache_version")
            config = valid
            fetchedAt = s.fetchedAt
            reason = "ok"
        } catch (e: SupportSecurityException) {
            log("PT2VHF Support: cache local ignorado (${e.code})")
            store.clearCache()
        }
    }

    private fun expire(t: Long) {
        val current = config ?: return
        val age = t - fetchedAt
        try {
            if (age !in -SupportTrust.CLOCK_TOLERANCE_SECONDS..SupportTrust.CACHE_MAX_AGE_SECONDS) throw SupportSecurityException("cache_age")
            SupportSchema.checkValidity(current, t)
        } catch (e: SupportSecurityException) {
            config = null
            reason = if (e.code == "expired") "expired" else "offline"
        }
    }

    private fun due(t: Long): Boolean {
        val s = state!!
        if (s.failures > 0) {
            val elapsed = t - s.lastAttempt
            if (elapsed >= 0 && elapsed < backoff(s.failures)) return false
        }
        if (config == null) return true
        return t - fetchedAt >= SupportTrust.REFRESH_AFTER_SECONDS
    }

    private fun noteFailure(t: Long) {
        val s = state!!
        state = s.copy(failures = minOf(s.failures + 1, 64), lastAttempt = t)
        saveState()
    }

    private fun saveState() {
        try {
            store.saveState(state!!)
        } catch (e: IOException) {
            log("PT2VHF Support: estado não gravado (${e.javaClass.simpleName})")
        }
    }

    private fun block(t: Long, code: String) {
        config = null
        reason = "blocked"
        state = state!!.copy(blocked = true, blockedCode = code)
        noteFailure(t)
        store.clearCache()
    }

    // --- busca -----------------------------------------------------------------------------------------------------

    private fun refreshGuarded() {
        try {
            refresh()
        } catch (e: Throwable) { // falha segura: erro inesperado desabilita, nunca derruba o app
            log("PT2VHF Support: falha inesperada (${e.javaClass.simpleName}); contribuições desabilitadas")
            try {
                synchronized(lock) { block(now(), "internal") }
            } catch (ignored: Throwable) {
                synchronized(lock) { config = null; reason = "blocked" }
            }
        } finally {
            synchronized(lock) { refreshing = false }
        }
    }

    /** Busca e valida a configuração publicada (síncrono; [status] chama em segundo plano). */
    fun refresh() {
        synchronized(lock) { if (state == null) state = store.loadState() }
        val t = now()
        val configRaw: ByteArray
        val signatureRaw: ByteArray
        try {
            configRaw = fetch(SupportTrust.CONFIG_URL, SupportTrust.MAX_CONFIG_BYTES)
            signatureRaw = fetch(SupportTrust.SIGNATURE_URL, SupportTrust.MAX_SIGNATURE_BYTES)
        } catch (e: Exception) {
            val code = (e as? SupportTransportException)?.code ?: e.javaClass.simpleName
            synchronized(lock) {
                noteFailure(t)
                if (config == null) reason = if (state!!.blocked) "blocked" else "offline"
            }
            log("PT2VHF Support: configuração não obtida ($code)")
            return
        }
        synchronized(lock) {
            val (valid, digest) = try {
                validate(configRaw, signatureRaw, t)
            } catch (e: SupportSecurityException) {
                block(t, e.code)
                log("PT2VHF Support: configuração recusada (${e.code}); contribuições desabilitadas até nova validação")
                return
            }
            state = state!!.copy(maxVersion = valid.configVersion, maxSha256 = digest, fetchedAt = t, blocked = false,
                blockedCode = "", failures = 0, lastAttempt = t)
            try {
                store.saveCache(configRaw, signatureRaw)
            } catch (e: IOException) {
                log("PT2VHF Support: cache não gravado (${e.javaClass.simpleName})")
            }
            saveState()
            config = valid
            fetchedAt = t
            reason = "ok"
            log("PT2VHF Support: configuração versão ${valid.configVersion} validada (chave ${valid.keyId})")
        }
    }
}
