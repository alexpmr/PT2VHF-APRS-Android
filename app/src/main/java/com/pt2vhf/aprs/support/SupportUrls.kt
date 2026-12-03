package com.pt2vhf.aprs.support

import java.net.URI

/**
 * Destinos permitidos para os links de contribuição (porta de `urls.py` do Mesh Analyzer).
 *
 * A validação é por igualdade exata com o endereço embutido, nunca por "contém". A forma aceita é tão estreita que
 * usuário/senha, porta, consulta, fragmento, `%`, barra invertida, espaço e caracteres fora do ASCII nem cabem nela;
 * o analisador de URI do Java é consultado depois só para confirmar que os dois concordam sobre o servidor.
 */
object SupportUrls {
    private const val MAX_URL = 200
    private val SHAPE = Regex("https://([a-z0-9.-]{1,80})(/[A-Za-z0-9._~/-]{0,150})?")
    private val BMC_PATH = Regex("/[A-Za-z0-9][A-Za-z0-9._-]{1,59}")

    /** Devolve [url] se for um destino permitido para [kind]; senão, IllegalArgumentException. */
    fun validate(kind: String, url: String?, buyMeACoffeeUrl: String = SupportTrust.BUYMEACOFFEE_URL): String {
        require(url != null && url.length in 8..MAX_URL) { "Endereço inválido" }
        val match = requireNotNull(SHAPE.matchEntire(url)) { "Endereço fora do formato permitido" }
        val host = match.groupValues[1]
        val path = match.groupValues[2]
        require(host in SupportTrust.ALLOWED_HOSTS && ".." !in path && "//" !in path) { "Destino não autorizado" }
        val parts = try {
            URI(url)
        } catch (e: Exception) {
            throw IllegalArgumentException("Destino não autorizado")
        }
        require(parts.scheme == "https" && parts.rawAuthority == host && parts.host == host && parts.port == -1 &&
            parts.rawUserInfo == null && parts.rawQuery == null && parts.rawFragment == null && parts.rawPath == path) {
            "Destino não autorizado"
        }
        val allowed = when (kind) {
            "github_sponsors" -> url == SupportTrust.GITHUB_SPONSORS_URL
            // Só o endereço confirmado e embutido no app; a forma do caminho é conferida mesmo assim.
            "buy_me_a_coffee" -> buyMeACoffeeUrl.isNotEmpty() && url == buyMeACoffeeUrl &&
                host in SupportTrust.BUYMEACOFFEE_HOSTS && BMC_PATH.matches(path)
            "site" -> url == SupportTrust.SITE_URL
            else -> false
        }
        require(allowed) { "Destino não autorizado" }
        return url
    }

    /** Nome do servidor de destino, mostrado ao lado do link. Só para endereços já validados. */
    fun host(validatedUrl: String): String = requireNotNull(SHAPE.matchEntire(validatedUrl)).groupValues[1]
}
