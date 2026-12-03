package com.pt2vhf.aprs.support

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest

/** Orquestração, cache, rollback e falha segura (porta da classe Service de tests/test_support_core.py). */
class SupportServiceTest {
    /** Substitui a rede: devolve os bytes publicados ou falha como a rede falharia. */
    class FakeServer {
        val files = HashMap<String, ByteArray>()
        var error: Exception? = null
        val calls = ArrayList<String>()

        fun publish(key: TestKey, json: String, signWith: TestKey = key): ByteArray {
            val raw = json.toByteArray()
            files[SupportTrust.CONFIG_URL] = raw
            files[SupportTrust.SIGNATURE_URL] = signWith.sign(raw)
            return raw
        }

        fun fetch(url: String, maxBytes: Int): ByteArray {
            calls += url
            error?.let { throw it }
            return files[url] ?: throw SupportTransportException("http")
        }
    }

    private lateinit var root: File
    private lateinit var dir: File
    private val key = TestKey()
    private val server = FakeServer()
    private var clock = NOW
    private val logs = ArrayList<String>()

    @Before fun setUp() {
        root = Files.createTempDirectory("support-test").toFile()
        dir = File(root, "support")
    }

    @After fun tearDown() {
        root.deleteRecursively()
    }

    private fun service(
        fetch: (String, Int) -> ByteArray = server::fetch,
        trusted: Map<String, String> = key.trusted,
        revoked: Set<String> = emptySet(),
        spawn: (() -> Unit) -> Unit = { it() },
    ) = SupportService(dir, fetch = fetch, now = { clock }, spawn = spawn, trusted = trusted, revoked = revoked,
        log = { logs += it })

    private fun offline(): (String, Int) -> ByteArray = { _, _ -> throw SupportTransportException("timeout") }

    @Test fun validConfigurationEnablesMethods() {
        server.publish(key, document())
        val status = service().status()
        assertTrue(status.available)
        assertEquals("ok", status.state)
        val pix = status.pix!!
        assertEquals("TESTE NAO USAR", pix.merchantName)
        assertEquals("BRASILIA", pix.merchantCity)
        assertEquals(listOf("10.00", "25.00", "50.00", "100.00"), pix.amounts)
        assertEquals("1.00", pix.minAmount)
        assertEquals("10000.00", pix.maxAmount)
        assertEquals("https://github.com/sponsors/alexpmr", status.githubSponsors)
        assertNull(status.buyMeACoffee)
        assertEquals("https://www.pt2vhf.com", status.site)
        // A situação exposta à tela nunca leva a chave Pix.
        assertFalse(status.toString().contains(TEST_PIX_KEY))
    }

    @Test fun withoutTrustedKeysNothingIsFetched() {
        server.publish(key, document())
        val status = service(trusted = emptyMap()).status()
        assertFalse(status.available)
        assertEquals("unconfigured", status.reason)
        assertEquals(emptyList<String>(), server.calls)
        assertFalse(status.anyEnabled)
    }

    @Test fun embeddedProductionKeyRefusesOtherSigners() {
        assertFalse(SupportTrust.TRUSTED_KEYS.containsKey(key.keyId))
        server.publish(key, document())
        val status = SupportService(dir, fetch = server::fetch, now = { NOW }, spawn = { it() }).status()
        assertTrue(server.calls.contains(SupportTrust.CONFIG_URL))
        assertFalse(status.available)
        assertEquals("blocked", status.reason)
        assertFalse(status.anyEnabled)
    }

    @Test fun unsignedOrMissingSignatureNeverEnables() {
        val raw = server.publish(key, document())
        server.files.remove(SupportTrust.SIGNATURE_URL)
        var status = service().status()
        assertFalse(status.available)
        assertEquals("offline", status.reason)
        server.files[SupportTrust.SIGNATURE_URL] = "{}".toByteArray()
        clock += 4000
        status = service().status()
        assertFalse(status.available)
        assertEquals("blocked", status.reason)
        assertFalse(status.anyEnabled)
        assertArrayEquals(raw, server.files[SupportTrust.CONFIG_URL])
    }

    @Test fun tamperedContentBlocksAndDropsCache() {
        server.publish(key, document())
        val service = service()
        assertTrue(service.status().available)
        // Atacante troca a chave Pix no servidor sem conseguir assinar.
        server.files[SupportTrust.CONFIG_URL] = document(version = 2, pix = pixJson(key = "\"golpe@example.invalid\"")).toByteArray()
        clock += SupportTrust.REFRESH_AFTER_SECONDS + 1
        val status = service.status()
        assertFalse(status.available)
        assertEquals("blocked", status.reason)
        assertThrowsCode<IllegalStateException>(null) { service.pix("10.00") }
        assertFalse(File(dir, "support.json").exists())
        // App reiniciado: o cache antigo não volta a valer.
        clock += 10
        assertFalse(service(fetch = FakeServer()::fetch).status().available)
        // Só uma nova validação bem-sucedida reabilita.
        server.publish(key, document(version = 2))
        clock += 7200
        assertTrue(service().status().available)
    }

    @Test fun untrustedAndRevokedKeys() {
        server.publish(key, document(), signWith = TestKey())
        assertEquals("blocked", service().status().reason)
        server.publish(key, document())
        clock += 7200
        assertEquals("blocked", service(revoked = setOf(key.keyId)).status().reason)
    }

    @Test fun rollbackIsRejected() {
        server.publish(key, document(version = 5))
        assertTrue(service().status().available)
        server.publish(key, document(version = 4))                  // assinatura válida, versão antiga
        clock += SupportTrust.REFRESH_AFTER_SECONDS + 1
        val status = service().status()
        assertFalse(status.available)
        assertEquals("blocked", status.reason)
        server.publish(key, document(version = 6))
        clock += 7200
        assertTrue(service().status().available)
    }

    @Test fun sameVersionWithOtherContentIsRejected() {
        server.publish(key, document(version = 5))
        assertTrue(service().status().available)
        server.publish(key, document(version = 5, pix = pixJson(city = "\"GOIANIA\"")))
        clock += SupportTrust.REFRESH_AFTER_SECONDS + 1
        assertEquals("blocked", service().status().reason)
    }

    @Test fun replayOfSameVersionSameContentIsFine() {
        server.publish(key, document(version = 5))
        assertTrue(service().status().available)
        clock += SupportTrust.REFRESH_AFTER_SECONDS + 1
        assertTrue(service().status().available)
    }

    @Test fun expiredAndFutureConfigurations() {
        server.publish(key, document(issued = NOW - 86400 * 10L, expires = NOW - 60))
        assertEquals("blocked", service().status().reason)
        server.publish(key, document(version = 2, issued = NOW + 86400, expires = NOW + 86400 * 30L))
        clock += 7200
        assertEquals("blocked", service().status().reason)
    }

    @Test fun configurationExpiresWhileInUse() {
        server.publish(key, document(issued = NOW - 3600, expires = NOW + 1800))
        val service = service()
        assertTrue(service.status().available)
        server.error = SupportTransportException("timeout")
        clock += 1801
        val status = service.status()
        assertFalse(status.available)
        assertEquals("unavailable", status.state)
        assertThrowsCode<IllegalStateException>(null) { service.pix(null) }
    }

    @Test fun networkFailureUsesValidCacheFor24h() {
        server.publish(key, document())
        assertTrue(service().status().available)
        server.error = SupportTransportException("timeout")
        clock += 23 * 3600
        var status = service().status()
        assertTrue(status.toString(), status.available)
        assertEquals("ok", status.state)
        clock += 2 * 3600                                            // 25 h: o cache venceu
        status = service().status()
        assertFalse(status.available)
        assertEquals("offline", status.reason)
    }

    @Test fun networkFailureWithoutCache() {
        server.error = SupportTransportException("dns")
        val status = service().status()
        assertFalse(status.available)
        assertEquals("offline", status.reason)
        assertEquals("unavailable", status.state)
    }

    @Test fun cacheIsRevalidatedOnLoad() {
        server.publish(key, document())
        assertTrue(service().status().available)
        val cached = File(dir, "support.json")
        cached.writeText(cached.readText().replace("TESTE NAO USAR", "GOLPISTA LTDA "))
        clock += 60
        assertFalse(service(fetch = offline()).status().available)
        assertFalse(cached.exists())                                 // cache adulterado é apagado
    }

    @Test fun cacheWithTamperedSignatureIsDiscarded() {
        server.publish(key, document())
        assertTrue(service().status().available)
        File(dir, "support.json.sig").writeBytes(TestKey().sign(File(dir, "support.json").readBytes(), keyId = key.keyId))
        clock += 60
        assertFalse(service(fetch = offline()).status().available)
    }

    @Test fun cacheNotTrustedAfterKeyRevocation() {
        server.publish(key, document())
        assertTrue(service().status().available)
        clock += 60
        assertFalse(service(fetch = offline(), revoked = setOf(key.keyId)).status().available)
    }

    @Test fun clockMovedBackwardsInvalidatesCache() {
        server.publish(key, document())
        assertTrue(service().status().available)
        clock -= 3 * 86400
        assertFalse(service(fetch = offline()).status().available)
    }

    @Test fun corruptedStateFileIsFailSecure() {
        server.publish(key, document())
        assertTrue(service().status().available)
        File(dir, "state.json").writeBytes(byteArrayOf(0) + "garbage".toByteArray())
        clock += 60
        assertFalse(service(fetch = offline()).status().available)
    }

    @Test fun backoffLimitsRequests() {
        server.error = SupportTransportException("timeout")
        val service = service()
        service.status()
        val first = server.calls.size
        assertEquals(1, first)                                       // falhou já no primeiro arquivo
        repeat(20) { service.status() }
        assertEquals(first, server.calls.size)                       // dentro do recuo: nada novo
        clock += SupportTrust.BACKOFF_BASE_SECONDS + 1
        service.status()
        assertEquals(first + 1, server.calls.size)
        clock += SupportTrust.BACKOFF_BASE_SECONDS + 1               // 2ª falha: recuo dobrou
        service.status()
        assertEquals(first + 1, server.calls.size)
        assertEquals(60L, SupportService.backoff(1))
        assertEquals(120L, SupportService.backoff(2))
        assertEquals(SupportTrust.BACKOFF_MAX_SECONDS, SupportService.backoff(7))
        assertEquals(SupportTrust.BACKOFF_MAX_SECONDS, SupportService.backoff(64))
    }

    @Test fun validCacheAvoidsNetworkWithinRefreshInterval() {
        server.publish(key, document())
        val service = service()
        service.status()
        val calls = server.calls.size
        clock += 600
        service.status()
        service().status()
        assertEquals(calls, server.calls.size)
        clock += SupportTrust.REFRESH_AFTER_SECONDS
        service.status()
        assertEquals(calls + 2, server.calls.size)                   // depois de 1 h, consulta de novo
    }

    @Test fun unexpectedExceptionNeverEscapes() {
        val status = service(fetch = { _, _ -> throw RuntimeException("boom") }).status()
        assertFalse(status.available)
        val broken = service(fetch = { _, _ -> throw OutOfMemoryError("simulado") })
        assertFalse(broken.status().available)
    }

    @Test fun nothingIsFetchedUntilStatusIsAsked() {
        server.publish(key, document())
        service()
        assertEquals(emptyList<String>(), server.calls)
    }

    @Test fun loadingStateWhileFetchIsRunning() {
        val pending = ArrayList<() -> Unit>()
        server.publish(key, document())
        val service = service(spawn = { pending += it })
        val status = service.status()
        assertEquals("loading", status.state)
        assertFalse(status.available)
        service.status()
        assertEquals(1, pending.size)                                // uma busca por vez
        pending[0]()
        assertEquals("ok", service.status().state)
    }

    @Test fun pixPayloadFromValidatedConfiguration() {
        server.publish(key, document())
        val service = service()
        service.status()
        val out = service.pix("25,00")
        assertEquals("25.00", out.amount)
        assertTrue(out.payload.contains("540525.00"))
        assertTrue(out.payload.contains(TEST_PIX_KEY))
        assertEquals("TESTE NAO USAR", out.merchantName)
        assertTrue(out.qr.isNotEmpty() && out.qr.all { it.length == out.qr.size })
        assertEquals("33.33", service.pix("33,33").amount)
        for (bad in listOf("0", "0.99", "10000.01", "abc", "1e3", "-5", "10.001", "", "  ")) {
            assertThrowsCode<IllegalArgumentException>(null, bad) { service.pix(bad) }
        }
        // Valor sugerido: mesmo código que o valor digitado igual.
        assertEquals(service.pix("50").payload, service.pixSuggested(2).payload)
        assertThrowsCode<IllegalArgumentException>(null) { service.pixSuggested(4) }
    }

    @Test fun pixWithOpenAmount() {
        server.publish(key, document())
        val service = service()
        service.status()
        val out = service.pix(null)
        assertNull(out.amount)
        assertTrue(out.payload.contains("53039865802BR"))           // sem o campo 54 (valor)
        assertTrue(out.qr.isNotEmpty())
    }

    @Test fun linkAddressesAreRevalidatedWhenOpened() {
        server.publish(key, document())
        val service = service()
        assertEquals("https://github.com/sponsors/alexpmr", service.url("github_sponsors"))
        for (method in listOf("buy_me_a_coffee", "pix", "site", "", "__class__")) {
            assertThrowsCode<IllegalStateException>(null, method) { service.url(method) }
        }
    }

    @Test fun buyMeACoffeeEnabledBySignedConfiguration() {
        val confirmed = "https://buymeacoffee.com/pt2vhf"
        server.publish(key, document(bmc = """{"enabled": true, "url": "$confirmed"}"""))
        val service = service()
        assertEquals(confirmed, service.status().buyMeACoffee)
        assertEquals(confirmed, service.url("buy_me_a_coffee"))
        // Configuração assinada apontando para outra página do serviço desabilita tudo.
        server.publish(key, document(version = 2, bmc = """{"enabled": true, "url": "https://buymeacoffee.com/outra-pessoa"}"""))
        clock += SupportTrust.REFRESH_AFTER_SECONDS
        val status = service.status()
        assertEquals(false to "blocked", status.available to status.reason)
        assertThrowsCode<IllegalStateException>(null) { service.url("buy_me_a_coffee") }
    }

    @Test fun globalSwitchOff() {
        server.publish(key, document(enabled = false))
        val service = service()
        val status = service.status()
        assertFalse(status.available)
        assertEquals("unavailable" to "disabled", status.state to status.reason)
        assertFalse(status.anyEnabled)
        assertThrowsCode<IllegalStateException>(null) { service.pix("10.00") }
        assertThrowsCode<IllegalStateException>(null) { service.url("github_sponsors") }
    }

    @Test fun pixDisabledInConfiguration() {
        server.publish(key, document(pix = pixJson(enabled = "false")))
        val service = service()
        assertNull(service.status().pix)
        assertThrowsCode<IllegalStateException>(null) { service.pix("10.00") }
    }

    @Test fun logsCarryNoSensitiveData() {
        server.publish(key, document())
        val service = service()
        service.status()
        service.pix("77.31")
        server.files[SupportTrust.CONFIG_URL] = server.files.getValue(SupportTrust.CONFIG_URL) + ' '.code.toByte()
        clock += SupportTrust.REFRESH_AFTER_SECONDS + 1
        service.status()
        server.error = SupportTransportException("timeout")
        clock += 7200
        service.status()
        assertTrue(logs.size >= 3)
        val text = logs.joinToString("\n")
        for (secret in listOf(TEST_PIX_KEY, "77.31", "br.gov.bcb.pix", "TESTE NAO USAR", "BRASILIA", "github.com/sponsors")) {
            assertFalse(secret, text.contains(secret))
        }
    }

    @Test fun filesOnDisk() {
        val raw = server.publish(key, document(version = 9))
        service().status()
        assertArrayEquals(raw, File(dir, "support.json").readBytes())
        val state = StrictJson.parse(File(dir, "state.json").readBytes(), 4096, maxInt = Long.MAX_VALUE)
        assertEquals(9L, state["max_version"])
        val digest = MessageDigest.getInstance("SHA-256").digest(raw).joinToString("") { "%02x".format(it) }
        assertEquals(digest, state["max_sha256"])
        assertEquals(listOf("state.json", "support.json", "support.json.sig"), dir.list()!!.sorted())
    }
}
