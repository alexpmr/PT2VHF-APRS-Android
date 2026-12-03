package com.pt2vhf.aprs.support

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLHandshakeException

/** Download HTTPS (porta da classe Client de tests/test_support_core.py). A rede é simulada. */
class SupportClientTest {
    private class Seen { var url: String? = null }

    private fun opener(response: SupportClient.Response? = null, error: Exception? = null, seen: Seen = Seen()) =
        SupportClient.Opener { url ->
            seen.url = url
            if (error != null) throw error
            response!!
        }

    private fun response(body: ByteArray = "{}".toByteArray(), status: Int = 200, url: String = SupportTrust.CONFIG_URL,
                         length: String? = null) =
        SupportClient.Response(status, url, length, ByteArrayInputStream(body))

    private val client = SupportClient("1.5")

    @Test fun returnsBodyAndSendsNoIdentifiers() {
        val seen = Seen()
        assertArrayEquals("""{"a":1}""".toByteArray(),
            client.fetch(SupportTrust.CONFIG_URL, 100, opener(response("""{"a":1}""".toByteArray()), seen = seen)))
        assertEquals(SupportTrust.CONFIG_URL, seen.url)
        assertEquals(mapOf("User-Agent" to "PT2VHF-APRS-Client/1.5", "Accept" to "application/json"), client.headers)
    }

    @Test fun realConnectionIsConfiguredSafely() {
        val connection = URL(SupportTrust.CONFIG_URL).openConnection() as HttpsURLConnection // não conecta
        client.configure(connection)
        assertFalse(connection.instanceFollowRedirects)
        assertFalse(connection.useCaches)
        assertFalse(connection.doOutput)
        assertEquals("GET", connection.requestMethod)
        assertEquals(SupportTrust.TIMEOUT_SECONDS * 1000, connection.connectTimeout)
        assertEquals(SupportTrust.TIMEOUT_SECONDS * 1000, connection.readTimeout)
        assertTrue(connection.sslSocketFactory is SupportClient.Tls12SocketFactory)
        assertTrue(connection.hostnameVerifier === HttpsURLConnection.getDefaultHostnameVerifier())
        assertEquals(setOf("User-Agent", "Accept"), connection.requestProperties.keys)
    }

    @Test fun tlsBelow12IsNeverEnabled() {
        assertArrayEquals(arrayOf("TLSv1.3", "TLSv1.2"),
            SupportClient.allowedProtocols(arrayOf("SSLv3", "TLSv1", "TLSv1.1", "TLSv1.2", "TLSv1.3")))
        assertArrayEquals(arrayOf("TLSv1.2"), SupportClient.allowedProtocols(arrayOf("TLSv1", "TLSv1.2")))
        assertThrowsCode<SSLHandshakeException>(null) { SupportClient.allowedProtocols(arrayOf("TLSv1", "TLSv1.1")) }
    }

    @Test fun onlyOfficialHttpsEndpoints() {
        for (url in listOf("http://www.pt2vhf.com/api/support.json", "https://evil.example/api/support.json",
                "https://www.pt2vhf.com/api/other.json", "file:///etc/passwd", "https://www.pt2vhf.com/api/support.json?x")) {
            assertThrowsCode<SupportTransportException>("url", url) { client.fetch(url, 100, opener(response())) }
        }
    }

    @Test fun sizeLimit() {
        assertThrowsCode<SupportTransportException>("too_large") {
            client.fetch(SupportTrust.CONFIG_URL, 100, opener(response(ByteArray(101))))
        }
        for (length in listOf("999999", "-1", "abc", "1e3")) {
            assertThrowsCode<SupportTransportException>("too_large", length) {
                client.fetch(SupportTrust.CONFIG_URL, 100, opener(response(length = length)))
            }
        }
        assertEquals(100, client.fetch(SupportTrust.CONFIG_URL, 100, opener(response(ByteArray(100), length = "100"))).size)
    }

    @Test fun redirectsAndStatus() {
        assertThrowsCode<SupportTransportException>("redirect") {
            client.fetch(SupportTrust.CONFIG_URL, 100, opener(response(url = "https://evil.example/support.json")))
        }
        for (status in listOf(301, 302, 303, 307, 308)) {
            assertThrowsCode<SupportTransportException>("redirect", "$status") {
                client.fetch(SupportTrust.CONFIG_URL, 100, opener(response(status = status)))
            }
        }
        for (status in listOf(204, 206, 404, 500, 503)) {
            assertThrowsCode<SupportTransportException>("http", "$status") {
                client.fetch(SupportTrust.CONFIG_URL, 100, opener(response(status = status)))
            }
        }
    }

    @Test fun networkErrorsBecomeTransportErrors() {
        for (error in listOf(IOException("dns"), SocketTimeoutException("timed out"), SSLHandshakeException("CERT"),
                RuntimeException("x"), SecurityException("sem permissão"))) {
            assertThrowsCode<SupportTransportException>("network", error.toString()) {
                client.fetch(SupportTrust.CONFIG_URL, 100, opener(error = error))
            }
        }
    }
}
