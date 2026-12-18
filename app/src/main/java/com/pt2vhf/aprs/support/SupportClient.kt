package com.pt2vhf.aprs.support

import java.io.InputStream
import java.net.CookieHandler
import java.net.InetAddress
import java.net.Socket
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Download da configuração de apoio (porta de `client.py` do Mesh Analyzer): só HTTPS e só dos dois endereços oficiais.
 *
 * Usa o `HttpsURLConnection` do Android, que já confere a cadeia de certificados (só as autoridades do sistema; o app
 * não aceita certificados instalados pelo usuário nem tráfego em texto puro) e o nome do servidor. Aqui ainda se
 * exige TLS 1.2 ou superior, não se segue redirecionamento, não se usa cache nem cookie e há tempo limite e teto de
 * tamanho. A requisição é um GET sem corpo, só com User-Agent e Accept: nenhum identificador do aparelho ou do usuário.
 * Toda falha vira [SupportTransportException]; quem chama decide se há cache válido para usar.
 */
class SupportClient(appVersion: String) {
    class Response(val status: Int, val finalUrl: String, val contentLength: String?, val body: InputStream)

    fun interface Opener {
        fun open(url: String): Response
    }

    /** Cabeçalhos enviados: identificação do programa e o tipo aceito, nada mais. */
    val headers: Map<String, String> = linkedMapOf(
        "User-Agent" to "PT2VHF-APRS-Client/$appVersion",
        "Accept" to "application/json",
    )

    /** Fábrica de sockets que só liga TLS 1.2 e 1.3. A verificação de certificado e de nome continua a do sistema. */
    class Tls12SocketFactory(private val base: SSLSocketFactory) : SSLSocketFactory() {
        private fun harden(socket: Socket): Socket {
            if (socket is SSLSocket) socket.enabledProtocols = allowedProtocols(socket.supportedProtocols)
            return socket
        }

        override fun getDefaultCipherSuites(): Array<String> = base.defaultCipherSuites
        override fun getSupportedCipherSuites(): Array<String> = base.supportedCipherSuites
        override fun createSocket(s: Socket?, host: String?, port: Int, autoClose: Boolean): Socket = harden(base.createSocket(s, host, port, autoClose))
        override fun createSocket(): Socket = harden(base.createSocket())
        override fun createSocket(host: String?, port: Int): Socket = harden(base.createSocket(host, port))
        override fun createSocket(host: String?, port: Int, localHost: InetAddress?, localPort: Int): Socket =
            harden(base.createSocket(host, port, localHost, localPort))
        override fun createSocket(host: InetAddress?, port: Int): Socket = harden(base.createSocket(host, port))
        override fun createSocket(address: InetAddress?, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
            harden(base.createSocket(address, port, localAddress, localPort))
    }

    companion object {
        /** Só TLS 1.3 e 1.2 (nessa ordem). Sem nenhum dos dois, a conexão nem começa. */
        fun allowedProtocols(supported: Array<String>): Array<String> {
            val allowed = listOf("TLSv1.3", "TLSv1.2").filter { it in supported }
            if (allowed.isEmpty()) throw SSLHandshakeException("TLS 1.2+ indisponível")
            return allowed.toTypedArray()
        }
    }

    /** Ajustes da conexão real (separado para teste, sem abrir rede). */
    fun configure(connection: HttpsURLConnection) {
        connection.sslSocketFactory = Tls12SocketFactory(HttpsURLConnection.getDefaultSSLSocketFactory())
        connection.hostnameVerifier = HttpsURLConnection.getDefaultHostnameVerifier()
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        connection.doOutput = false
        connection.requestMethod = "GET"
        connection.connectTimeout = SupportTrust.TIMEOUT_SECONDS * 1000
        connection.readTimeout = SupportTrust.TIMEOUT_SECONDS * 1000
        headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
    }

    private val realOpener = Opener { url ->
        // Um gerenciador global de cookies faria o sistema anexar cookies; nesse caso, não consulta.
        if (CookieHandler.getDefault() != null) throw SupportTransportException("cookies")
        val connection = URL(url).openConnection() as HttpsURLConnection
        configure(connection)
        val status = connection.responseCode
        Response(status, connection.url.toString(), connection.getHeaderField("Content-Length"),
            if (status == 200) connection.inputStream else java.io.ByteArrayInputStream(ByteArray(0)))
    }

    /** Baixa [url] (um dos dois endereços oficiais) e devolve no máximo [maxBytes] bytes. */
    fun fetch(url: String, maxBytes: Int, opener: Opener = realOpener): ByteArray {
        if (url != SupportTrust.CONFIG_URL && url != SupportTrust.SIGNATURE_URL) throw SupportTransportException("url")
        val response = try {
            opener.open(url)
        } catch (e: SupportTransportException) {
            throw e
        } catch (e: Exception) {
            throw SupportTransportException("network")
        }
        try {
            if (response.finalUrl != url || response.status in 300..399) throw SupportTransportException("redirect")
            if (response.status != 200) throw SupportTransportException("http")
            val declared = response.contentLength
            if (declared != null && (!declared.all { it in '0'..'9' } || declared.isEmpty() || declared.length > 9 ||
                    declared.toInt() > maxBytes)) {
                throw SupportTransportException("too_large")
            }
            val body = readAtMost(response.body, maxBytes + 1)
            if (body.size > maxBytes) throw SupportTransportException("too_large")
            return body
        } catch (e: SupportTransportException) {
            throw e
        } catch (e: Exception) {
            throw SupportTransportException("network")
        } finally {
            try { response.body.close() } catch (e: Exception) { /* nada */ }
        }
    }

    private fun readAtMost(stream: InputStream, limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (out.size() < limit) {
            val n = stream.read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (n < 0) break
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }
}
