package com.pt2vhf.aprs.support

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.crypto.tink.subtle.Ed25519Sign
import com.pt2vhf.aprs.R
import com.pt2vhf.aprs.ui.SupportDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.math.BigDecimal
import java.security.MessageDigest
import java.util.Base64

/**
 * #110: tela "Apoie o projeto" num emulador Android real (CI). As configurações destes testes são assinadas por uma
 * chave DESCARTÁVEL (TEST-ONLY), gerada na hora pelo Tink e nunca gravada; a rede é simulada, exceto em
 * [publishedConfigurationFromTheSite], que consulta o site de verdade com a chave de produção embutida.
 * Nenhum teste faz pagamento.
 */
@RunWith(AndroidJUnit4::class)
class SupportScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int, vararg args: Any) = context.getString(id, *args)
    private fun dir(name: String) = File(context.cacheDir, "support-test-$name").apply { deleteRecursively() }

    private class TestKey {
        private val pair = Ed25519Sign.KeyPair.newKeyPair()
        val keyId: String = MessageDigest.getInstance("SHA-256").digest(pair.publicKey)
            .joinToString("") { "%02x".format(it) }.take(16)
        val trusted = mapOf(keyId to Base64.getEncoder().encodeToString(pair.publicKey))
        fun sign(raw: ByteArray): ByteArray {
            val signature = Base64.getEncoder().encodeToString(Ed25519Sign(pair.privateKey).sign(raw))
            return """{"schema_version": 1, "key_id": "$keyId", "algorithm": "ed25519", "signature": "$signature"}""".toByteArray()
        }
    }

    private fun iso(seconds: Long) = java.time.Instant.ofEpochSecond(seconds).toString()

    private fun config(now: Long) = """{"schema_version": 1, "config_version": 1, "issued_at": "${iso(now - 3600)}",
 "expires_at": "${iso(now + 30 * 86400L)}", "enabled": true,
 "pix": {"enabled": true, "key": "teste-nao-usar@example.invalid", "merchant_name": "TESTE NAO USAR",
         "merchant_city": "BRASILIA", "currency": "BRL", "suggested_amounts": [10, 25, 50, 100]},
 "buy_me_a_coffee": {"enabled": true, "url": "https://buymeacoffee.com/pt2vhf"},
 "github_sponsors": {"enabled": true, "url": "https://github.com/sponsors/alexpmr"}}""".toByteArray()

    /** O conteúdo fica na janela do Dialog, não na raiz da Activity: captura o nó da tela de apoio. */
    private fun shot(name: String) {
        compose.waitForIdle()
        val folder = File(context.getExternalFilesDir(null), "support-shots").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            compose.onNodeWithTag("supportDialog").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    /**
     * Lê a área de transferência. Desde o Android 10 a leitura depende de foco; no teste o foco está na janela do
     * Dialog, então a leitura usa a permissão do shell (READ_CLIPBOARD_IN_BACKGROUND) só durante a consulta.
     */
    private fun readClipboard(): String? {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.adoptShellPermissionIdentity("android.permission.READ_CLIPBOARD_IN_BACKGROUND")
        try {
            var copied: String? = null
            repeat(15) {
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                }
                if (copied != null) return copied
                Thread.sleep(200)
            }
            return copied
        } finally {
            automation.dropShellPermissionIdentity()
        }
    }

    private fun waitForText(value: String, timeoutMs: Long = 20_000) {
        compose.waitUntil(timeoutMs) {
            runCatching { compose.onNodeWithText(value, substring = true).assertExists() }.isSuccess
        }
    }

    @Test fun signedConfigurationShowsPixAndLinksAndCopiesTheCodeFromMemory() {
        val key = TestKey()
        val now = System.currentTimeMillis() / 1000
        val raw = config(now)
        val sig = key.sign(raw)
        val service = SupportService(dir("ok"), fetch = { url, _ -> if (url == SupportTrust.SIGNATURE_URL) sig else raw },
            trusted = key.trusted, revoked = emptySet())
        compose.setContent { SupportDialog(onDismiss = {}, injected = service) }

        waitForText(text(R.string.support_pix_title))
        compose.onNodeWithTag("supportWarning").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.support_pix_warning)).assertIsDisplayed()
        compose.onNodeWithText("buymeacoffee.com ↗").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("github.com ↗").performScrollTo().assertIsDisplayed()
        shot("01-meios")

        val label = "R$ " + if (java.util.Locale.getDefault().language == "en") "25.00" else "25,00"
        compose.onNodeWithText(label).performScrollTo().performClick()
        waitForText(text(R.string.support_pix_copy))
        val expected = Pix.buildPayload("teste-nao-usar@example.invalid", "TESTE NAO USAR", "BRASILIA", BigDecimal("25.00"))
        compose.onNodeWithText(expected).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.support_pix_recipient, "TESTE NAO USAR", "BRASILIA")).assertExists()
        shot("02-pix-25")

        compose.onNodeWithText(text(R.string.support_pix_copy)).performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(expected, readClipboard())
        compose.onNodeWithText(text(R.string.support_pix_copied)).performScrollTo().assertIsDisplayed()
        // O aviso continua visível com a tela rolada até o fim.
        compose.onNodeWithTag("supportWarning").assertIsDisplayed()
        shot("03-copiado")
    }

    @Test fun tamperedConfigurationShowsUnavailable() {
        val key = TestKey()
        val now = System.currentTimeMillis() / 1000
        val raw = config(now)
        val sig = key.sign(raw)
        val tampered = String(raw).replace("TESTE NAO USAR", "GOLPISTA LTDA ").toByteArray()
        val service = SupportService(dir("bad"), fetch = { url, _ -> if (url == SupportTrust.SIGNATURE_URL) sig else tampered },
            trusted = key.trusted, revoked = emptySet())
        compose.setContent { SupportDialog(onDismiss = {}, injected = service) }
        waitForText(text(R.string.support_unavailable))
        compose.onNodeWithTag("supportUnavailable").assertIsDisplayed()
        compose.onNodeWithTag("supportWarning").assertIsDisplayed()
        assertEquals("blocked", service.status().reason)
        shot("04-adulterada")
    }

    /**
     * Prova de ponta a ponta: com a chave de produção embutida e o cliente HTTPS real, a tela mostra os meios da
     * configuração publicada em www.pt2vhf.com. Depende de internet no emulador.
     */
    @Test fun publishedConfigurationFromTheSite() {
        val service = SupportService(dir("live"), fetch = SupportClient("ui-test")::fetch)
        compose.setContent { SupportDialog(onDismiss = {}, injected = service) }
        compose.waitUntil(30_000) { service.status().state != "loading" }
        val status = service.status()
        assertTrue("situação: ${status.state}/${status.reason}", status.available)
        assertNotNull(status.pix ?: status.buyMeACoffee ?: status.githubSponsors)
        status.buyMeACoffee?.let { waitForText("buymeacoffee.com ↗") }
        status.githubSponsors?.let { waitForText("github.com ↗") }
        status.pix?.let { waitForText(text(R.string.support_pix_title)) }
        shot("05-site-publicado")
    }
}
