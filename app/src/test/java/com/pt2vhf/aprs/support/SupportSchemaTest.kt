package com.pt2vhf.aprs.support

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Esquema fechado e validade (porta das classes ConfigSchema e Urls de tests/test_support_core.py). */
class SupportSchemaTest {
    private fun bad(json: String, code: String = "schema") {
        assertThrowsCode<SupportSecurityException>(code, json.take(300)) { config(json) }
    }

    @Test fun validDocument() {
        val c = config(document(version = 7))
        assertEquals(7L, c.configVersion)
        assertEquals(NOW - 3600, c.issuedAt)
        val pix = c.pix!!
        assertEquals("email", pix.keyType)
        assertEquals(listOf("10.00", "25.00", "50.00", "100.00"), pix.amounts.map { it.toPlainString() })
        assertEquals("https://github.com/sponsors/alexpmr", c.githubSponsors)
        assertEquals(null, c.buyMeACoffee)
    }

    /** Exemplo da especificação (docs/support/support.example.json do Mesh Analyzer): válido e tudo desabilitado. */
    @Test fun specificationExampleIsValidAndAllDisabled() {
        val c = config("""{"schema_version": 1, "config_version": 1, "issued_at": "2027-01-15T12:00:00Z",
            "expires_at": "2027-04-15T12:00:00Z", "enabled": true,
            "pix": {"enabled": false, "key": "", "merchant_name": "", "merchant_city": "BRASILIA", "currency": "BRL",
                    "suggested_amounts": [10, 25, 50, 100]},
            "buy_me_a_coffee": {"enabled": false, "url": ""},
            "github_sponsors": {"enabled": false, "url": "https://github.com/sponsors/alexpmr"}}""")
        assertEquals(null, c.pix)
        assertEquals(null, c.buyMeACoffee)
        assertEquals(null, c.githubSponsors)
    }

    @Test fun globalSwitchDisablesEveryMethod() {
        val c = config(document(enabled = false, bmc = """{"enabled": true, "url": "https://buymeacoffee.com/pt2vhf"}"""))
        assertFalse(c.enabled)
        assertFalse(c.anyEnabled)
    }

    @Test fun unknownMissingAndWrongTypes() {
        val base = document()
        val mutations = listOf(
            document(extraRoot = ", \"extra\": 1"),
            base.replace("\"pix\": ", "\"pix_\": "),
            base.replace("\"schema_version\": 1", "\"schema_version\": 2"),
            base.replace("\"schema_version\": 1", "\"schema_version\": \"1\""),
            base.replace("\"enabled\": true,\n \"pix\"", "\"enabled\": \"yes\",\n \"pix\""),
            base.replace(" \"enabled\": true,\n", ""),
            base.replace("\"enabled\": true,\n \"pix\"", "\"enabled\": 1,\n \"pix\""),
            document(version = 0),
            base.replace("\"config_version\": 1", "\"config_version\": true"),
            base.replace("\"config_version\": 1", "\"config_version\": \"3\""),
            document(extraRoot = ", \"paypal\": {\"enabled\": false}"),
            document(pix = "[]"),
            document(pix = pixJson(enabled = "\"true\"")),
            document(pix = pixJson(extra = ", \"html\": \"<b>\"")),
            document(pix = pixJson().replace(", \"currency\": \"BRL\"", "")),
            document(sponsors = """{"enabled": 1, "url": "https://github.com/sponsors/alexpmr"}"""),
            document(sponsors = """{"enabled": false}"""),
            document(bmc = """{"enabled": false, "url": "", "tracking": ""}"""),
        )
        for (json in mutations) bad(json)
        // config_version acima de 2^31-1 nem passa da leitura estrita.
        assertThrowsCode<SupportSecurityException>("json") { config(document(version = 2147483648L)) }
    }

    @Test fun dates() {
        val base = document()
        val issued = iso(NOW - 3600)
        for ((from, to) in listOf(issued to "2027-01-15", issued to "2027-01-15T07:00:00+00:00",
                issued to "2027-01-15T07:00:00.000Z", issued to "2027-01-15 07:00:00Z", issued to "2027-02-30T07:00:00Z",
                issued to "2027-13-01T00:00:00Z", issued to "2027-01-15T24:00:00Z", issued to "2027-01-15T07:00:60Z",
                issued to "2027-1-15T07:00:00Z", issued to "２０２７-01-15T07:00:00Z")) {
            bad(base.replace(from, to))
        }
        bad(base.replace("\"${iso(NOW + 30 * 86400L)}\"", "1800000000"))
        bad(document(issued = NOW, expires = NOW))                          // validade vazia
        bad(document(issued = NOW, expires = NOW - 1))                      // ao contrário
        bad(document(issued = NOW, expires = NOW + 400 * 86400L))           // validade longa demais
        config(document(issued = NOW, expires = NOW + 366 * 86400L))        // 366 dias: limite aceito
        bad(document(issued = NOW, expires = NOW + 366 * 86400L + 1))
    }

    @Test fun disabledMethodsMayBeEmpty() {
        val c = config(document(
            pix = pixJson(enabled = "false", key = "\"\"", name = "\"\"", city = "\"\"", currency = "\"\"", amounts = "[]"),
            sponsors = """{"enabled": false, "url": ""}"""))
        assertEquals(null, c.pix)
        assertEquals(null, c.githubSponsors)
    }

    @Test fun enabledPixMustBeComplete() {
        val changes = listOf(
            pixJson(key = "\"\""), pixJson(key = "\"123\""), pixJson(key = "5"), pixJson(key = "[]"),
            pixJson(key = "\"52998224724\""),                         // CPF com dígito errado
            pixJson(key = "\"11222333000180\""),                      // CNPJ com dígito errado
            pixJson(name = "\"\""), pixJson(name = "\"${"X".repeat(26)}\""), pixJson(name = "\"JOÃO\""),
            pixJson(name = "\"<script>\""), pixJson(city = "\"${"C".repeat(16)}\""),
            pixJson(amounts = "[]"), pixJson(amounts = "[1,2,3,4,5,6,7,8,9]"), pixJson(amounts = "[\"10\"]"),
            pixJson(amounts = "[0]"), pixJson(amounts = "[-10]"), pixJson(amounts = "[10, 10]"),
            pixJson(amounts = "[10001]"), pixJson(amounts = "[true]"), pixJson(amounts = "\"10\""),
            pixJson(currency = "\"USD\""), pixJson(currency = "\"brl\""), pixJson(currency = "986"),
        )
        for (pix in changes) bad(document(pix = pix), "pix")
        // Ponto flutuante já cai na leitura estrita.
        assertThrowsCode<SupportSecurityException>("json") { config(document(pix = pixJson(amounts = "[10.5]"))) }
    }

    @Test fun enabledLinksMustBeAllowed() {
        bad(document(sponsors = """{"enabled": true, "url": "https://github.com/sponsors/outro"}"""), "url")
        bad(document(bmc = """{"enabled": true, "url": "https://buymeacoffee.com.evil.example/x"}"""), "url")
        bad(document(bmc = """{"enabled": true, "url": ""}"""), "url")
        bad(document(bmc = """{"enabled": true, "url": 5}"""), "url")
        assertEquals("https://buymeacoffee.com/pt2vhf", SupportTrust.BUYMEACOFFEE_URL)
        val c = config(document(bmc = """{"enabled": true, "url": "https://buymeacoffee.com/pt2vhf"}"""))
        assertEquals("https://buymeacoffee.com/pt2vhf", c.buyMeACoffee)
        for (other in listOf("https://buymeacoffee.com/exemplo", "https://www.buymeacoffee.com/pt2vhf",
                "https://buymeacoffee.com/pt2vhf/", "https://buymeacoffee.com/PT2VHF",
                "https://buymeacoffee.com/pt2vhf?ref=1", "http://buymeacoffee.com/pt2vhf")) {
            bad(document(bmc = """{"enabled": true, "url": "$other"}"""), "url")
        }
    }

    @Test fun validityWindow() {
        val c = config(document(issued = NOW - 3600, expires = NOW + 3600))
        SupportSchema.checkValidity(c, NOW)
        assertThrowsCode<SupportSecurityException>("expired") { SupportSchema.checkValidity(c, NOW + 3600) }
        val future = config(document(issued = NOW + SupportTrust.CLOCK_TOLERANCE_SECONDS + 60, expires = NOW + 86400 * 20L))
        assertThrowsCode<SupportSecurityException>("not_yet_valid") { SupportSchema.checkValidity(future, NOW) }
        // Dentro da tolerância de relógio, uma emissão levemente no futuro é aceita.
        SupportSchema.checkValidity(config(document(issued = NOW + 60, expires = NOW + 86400)), NOW)
    }
}

class SupportUrlsTest {
    private fun refused(kind: String, url: String?, bmc: String = SupportTrust.BUYMEACOFFEE_URL) {
        assertThrowsCode<IllegalArgumentException>(null, "$kind $url") { SupportUrls.validate(kind, url, bmc) }
    }

    @Test fun exactGithubSponsors() {
        assertEquals("https://github.com/sponsors/alexpmr", SupportUrls.validate("github_sponsors", "https://github.com/sponsors/alexpmr"))
        for (url in listOf("https://github.com/sponsors/alexpmr/", "https://github.com/sponsors/alexpmr?x=1",
                "https://github.com/sponsors/Alexpmr", "https://github.com/alexpmr", "https://www.github.com/sponsors/alexpmr",
                "http://github.com/sponsors/alexpmr", "https://github.com/sponsors/alexpmr#x",
                "https://github.com/sponsors/alexpmrx", "https://github.com/sponsors/alexpm")) {
            refused("github_sponsors", url)
        }
    }

    @Test fun buyMeACoffeeOnlyTheConfirmedAddress() {
        assertEquals("https://buymeacoffee.com/pt2vhf", SupportUrls.validate("buy_me_a_coffee", "https://buymeacoffee.com/pt2vhf"))
        for (url in listOf("https://buymeacoffee.com/exemplo", "https://www.buymeacoffee.com/exemplo-1")) {
            assertEquals(url, SupportUrls.validate("buy_me_a_coffee", url, url))
            refused("buy_me_a_coffee", url)                                  // não é o endereço confirmado
            refused("buy_me_a_coffee", url, "https://buymeacoffee.com/outro")
        }
        refused("buy_me_a_coffee", "https://buymeacoffee.com/pt2vhf", "")    // sem endereço embutido, nada passa
        // Mesmo que o endereço "confirmado" fosse um destes, a forma não é aceita.
        for (url in listOf("https://buymeacoffee.com/", "https://buymeacoffee.com", "https://buymeacoffee.com/a/b",
                "https://buymeacoffee.com/exemplo?ref=1", "https://buymeacoffee.com/exemplo#x",
                "https://github.com/exemplo", "https://www.pt2vhf.com/exemplo")) {
            refused("buy_me_a_coffee", url, url)
        }
    }

    @Test fun hostileUrls() {
        val hostile = listOf(
            "http://buymeacoffee.com/exemplo", "HTTPS://buymeacoffee.com/exemplo",
            "https://user:pass@buymeacoffee.com/exemplo", "https://buymeacoffee.com@evil.example/exemplo",
            "https://buymeacoffee.com:8443/exemplo", "https://buymeacoffee.com:443/exemplo",
            "https://buymeacoffee.com.evil.example/exemplo", "https://evilbuymeacoffee.com/exemplo",
            "https://buymeacoffee.co/exemplo", "https://buymeacoffee.com./exemplo",
            "https://BUYMEACOFFEE.com/exemplo", "https://buymeacoffeе.com/exemplo",             // "е" cirílico
            "https://xn--buymeacoffe-9fh.com/exemplo", "https://127.0.0.1/exemplo", "https://[::1]/exemplo",
            "https://localhost/exemplo", "https://2130706433/exemplo",
            "javascript:alert(1)", "file:///C:/Windows/system.ini", "data:text/html,<script>1</script>",
            "intent://buymeacoffee.com/exemplo#Intent;scheme=https;end", "content://buymeacoffee.com/exemplo",
            "//buymeacoffee.com/exemplo", "buymeacoffee.com/exemplo", "https:/buymeacoffee.com/exemplo",
            "https://buymeacoffee.com/../exemplo", "https://buymeacoffee.com/%2e%2e/exemplo",
            "https://buymeacoffee.com\\@evil.example/exemplo", "https://buymeacoffee.com/exem plo",
            "https://buymeacoffee.com/exemplo\n", " https://buymeacoffee.com/exemplo",
            "https://buymeacoffee.com/exemplo\u202e", "https://buymeacoffee.com/" + "a".repeat(300), "",
        )
        for (url in hostile) refused("buy_me_a_coffee", url, url)
        refused("buy_me_a_coffee", null)
    }

    @Test fun siteAndUnknownKind() {
        assertEquals("https://www.pt2vhf.com", SupportUrls.validate("site", "https://www.pt2vhf.com"))
        for (url in listOf("https://pt2vhf.com.evil.example", "https://www.pt2vhf.com/", "https://pt2vhf.com",
                "https://www.pt2vhf.com.evil.example", "https://evil.example/https://www.pt2vhf.com")) {
            refused("site", url)
        }
        refused("paypal", "https://www.pt2vhf.com")
        refused("pix", "https://www.pt2vhf.com")
    }

    @Test fun hostIsShownNextToTheLink() {
        assertEquals("github.com", SupportUrls.host("https://github.com/sponsors/alexpmr"))
        assertEquals("buymeacoffee.com", SupportUrls.host("https://buymeacoffee.com/pt2vhf"))
        assertEquals("www.pt2vhf.com", SupportUrls.host("https://www.pt2vhf.com"))
        assertTrue(SupportTrust.ALLOWED_HOSTS.containsAll(listOf("github.com", "buymeacoffee.com", "www.pt2vhf.com")))
    }
}
