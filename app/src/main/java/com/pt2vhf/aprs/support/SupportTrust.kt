package com.pt2vhf.aprs.support

/**
 * PT2VHF Support (#110): âncoras de confiança e limites, fixos no aplicativo.
 *
 * Porta de `mesh_analyzer/support/trust.py` (PT2VHF Mesh Analyzer v0.7.0). Nada aqui é lido da rede, do cache ou
 * das preferências: a configuração remota não altera chaves confiáveis, chaves revogadas, endereços permitidos,
 * o algoritmo nem estes limites. Não existe opção, variável ou modo de depuração que desligue a verificação.
 *
 * Rotação de chave: publicar uma versão do app com a chave nova acrescentada a [TRUSTED_KEYS]; depois que ela estiver
 * distribuída, assinar com a nova e, na versão seguinte, mover a antiga para [REVOKED_KEY_IDS]
 * (docs/support/KEY_MANAGEMENT.md do Mesh Analyzer).
 */
object SupportTrust {
    /** Onde a configuração assinada é publicada (arquivos estáticos do site). Uma só para todos os programas PT2VHF. */
    const val CONFIG_URL = "https://www.pt2vhf.com/api/support.json"
    const val SIGNATURE_URL = "$CONFIG_URL.sig"

    /** Único algoritmo aceito. Não há negociação nem escolha pelo arquivo recebido. */
    const val ALGORITHM = "ed25519"

    /**
     * key_id -> chave pública Ed25519 crua (32 bytes) em Base64. key_id = 16 primeiros dígitos hex do SHA-256 da chave.
     * Chave de produção do mantenedor (mesma do Mesh Analyzer); aqui fica só a parte pública. Se este mapa ficar
     * vazio, o módulo não consulta a rede e mostra as contribuições como indisponíveis. Nunca colocar chave de teste.
     */
    val TRUSTED_KEYS: Map<String, String> = mapOf(
        "c166fd0e203c8a4c" to "wq5Jb4iLSJ4G1O1eb8aH+rUFa2HTVQFMLYbb8PUE9GQ=",
    )

    /** key_id de chaves que deixaram de valer, mesmo que ainda constem acima ou em caches antigos. */
    val REVOKED_KEY_IDS: Set<String> = emptySet()

    /** Destinos que o app pode abrir, por igualdade exata. */
    const val SITE_URL = "https://www.pt2vhf.com"
    const val GITHUB_SPONSORS_URL = "https://github.com/sponsors/alexpmr"
    const val BUYMEACOFFEE_URL = "https://buymeacoffee.com/pt2vhf"
    val BUYMEACOFFEE_HOSTS: Set<String> = setOf("buymeacoffee.com", "www.buymeacoffee.com")
    val ALLOWED_HOSTS: Set<String> = setOf("www.pt2vhf.com", "github.com") + BUYMEACOFFEE_HOSTS

    /** Limites de tamanho das respostas. */
    const val MAX_CONFIG_BYTES = 16 * 1024
    const val MAX_SIGNATURE_BYTES = 1024

    /** Tempos, em segundos. */
    const val TIMEOUT_SECONDS = 8
    const val CACHE_MAX_AGE_SECONDS = 24 * 3600L
    const val REFRESH_AFTER_SECONDS = 3600L
    const val MAX_VALIDITY_SECONDS = 366 * 86400L
    const val CLOCK_TOLERANCE_SECONDS = 4 * 3600L
    const val BACKOFF_BASE_SECONDS = 60L
    const val BACKOFF_MAX_SECONDS = 3600L
}

/**
 * Erros do módulo. [code] é curto e estável, próprio para log; nenhuma mensagem carrega conteúdo recebido da rede,
 * chaves, payloads Pix ou valores escolhidos pelo usuário.
 */
open class SupportException(val code: String) : Exception(code)

/** A rede falhou: um cache válido (assinado, de até 24 h) ainda pode ser usado. */
class SupportTransportException(code: String) : SupportException(code)

/** O conteúdo não passou em assinatura, JSON, esquema, validade ou versão: contribuições desabilitadas. */
class SupportSecurityException(code: String) : SupportException(code)
