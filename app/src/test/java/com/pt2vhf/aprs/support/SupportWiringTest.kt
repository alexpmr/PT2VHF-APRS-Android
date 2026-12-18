package com.pt2vhf.aprs.support

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Ligação do PT2VHF Support com o resto do app (porta de tests/test_support_app.py, adaptada ao Android).
 * Lê o código-fonte: roda com o diretório de trabalho no módulo `app`, como o testDebugUnitTest.
 */
class SupportWiringTest {
    private val main = File("src/main/java/com/pt2vhf/aprs")
    private val sources = main.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    private val ui = File(main, "ui/SupportUi.kt").readText()
    private val supportDir = File(main, "support")

    @Test fun noFeatureDependsOnContributions() {
        // Só a tela de apoio e os dois pontos de entrada (topo e Sobre) usam o módulo.
        val users = sources.filter { it.parentFile != supportDir }
            .filter { Regex("com\\.pt2vhf\\.aprs\\.support|SupportModule|SupportDialog|SupportButton").containsMatchIn(it.readText()) }
            .map { it.name }.sorted()
        assertEquals(listOf("App.kt", "SettingsUi.kt", "SupportUi.kt"), users)
        // O pacote support não conhece o resto do app (sem rádio, mapa, configurações ou serviço).
        for (file in supportDir.listFiles()!!) {
            val text = file.readText()
            assertFalse(file.name, Regex("import com\\.pt2vhf\\.aprs\\.(?!support)").containsMatchIn(text))
            assertFalse(file.name, text.contains("import android."))
        }
    }

    @Test fun supportIsOnlyLocalNeverInTheApiForOtherApps() {
        for (name in listOf("service/ApiReceiver.kt", "service/ApiContract.kt")) {
            val text = File(main, name).readText()
            assertFalse(name, Regex("(?i)support|pix|sponsor|coffee").containsMatchIn(text))
        }
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertFalse(Regex("(?i)support|pix").containsMatchIn(manifest))
    }

    @Test fun noSwitchThatDisablesVerification() {
        for (file in supportDir.listFiles()!!) {
            val text = file.readText()
            for (forbidden in listOf("BuildConfig", "System.getenv", "System.getProperty", "DEBUG", "skipVerif",
                    "TrustManager", "ALLOW_ALL", "setHostnameVerifier { ", "http://")) {
                assertFalse("${file.name}: $forbidden", text.contains(forbidden))
            }
        }
        // Só o cliente fala com a rede, e só com os dois endereços oficiais.
        val networkUsers = supportDir.listFiles()!!.filter { it.readText().contains("openConnection") }.map { it.name }
        assertEquals(listOf("SupportClient.kt"), networkUsers)
    }

    @Test fun playBuildHidesTheScreen() {
        val gradle = File("build.gradle.kts").readText()
        assertTrue(gradle.contains("val playBuild = providers.gradleProperty(\"play\").orNull == \"true\""))
        assertTrue(gradle.contains("buildConfigField(\"boolean\", \"SUPPORT_SCREEN\", (!playBuild).toString())"))
        assertTrue(ui.contains("val enabled: Boolean get() = BuildConfig.SUPPORT_SCREEN"))
        val app = File(main, "ui/App.kt").readText()
        assertTrue(app.contains("if (SupportModule.enabled) IconButton(onClick = onSupport"))
        assertTrue(app.contains("if (showSupport && SupportModule.enabled) SupportDialog("))
        assertTrue(File(main, "ui/SettingsUi.kt").readText().contains("if (SupportModule.enabled) {"))
    }

    @Test fun screenRules() {
        // Sem janela interna, sem HTML, navegador padrão com o servidor ao lado do link.
        for (forbidden in listOf("WebView", "Html.fromHtml", "AnnotatedString.fromHtml", "LinkAnnotation", "CustomTabs",
                "password", "KeyboardType.Password")) {
            assertFalse(forbidden, ui.contains(forbidden))
        }
        assertTrue(ui.contains("addCategory(Intent.CATEGORY_BROWSABLE)"))
        assertTrue(ui.contains("selector = Intent(Intent.ACTION_VIEW, Uri.parse(\"https://\")).addCategory(Intent.CATEGORY_BROWSABLE)"))
        assertTrue(ui.contains("service.url(method)"))                       // endereço conferido de novo ao abrir
        assertTrue(ui.contains("SupportUrls.host(url)"))                     // servidor de destino ao lado do link
        // Copiar usa o código em memória, não o texto do campo.
        assertTrue(ui.contains("ClipData.newPlainText(\"Pix\", it.payload)"))
        // A consulta só começa com a tela aberta e fora da thread principal.
        assertTrue(ui.contains("withContext(Dispatchers.IO) { service.status() }"))
        // Os links de pagamento nascem sem endereço: quem define é a configuração validada.
        assertFalse(ui.contains("buymeacoffee.com/"))
        assertFalse(ui.contains("github.com/sponsors"))
    }

    @Test fun noTrackingOrExternalQr() {
        val gradle = File("build.gradle.kts").readText()
        for (forbidden in listOf("analytics", "firebase", "crashlytics", "admob", "play-services-ads")) {
            assertFalse(forbidden, gradle.lowercase().contains(forbidden))
        }
        for (file in supportDir.listFiles()!! + File(main, "ui/SupportUi.kt")) {
            val text = file.readText().lowercase()
            for (forbidden in listOf("chart.googleapis", "api.qrserver", "quickchart", "goqr", "qrcode-monkey")) {
                assertFalse("${file.name}: $forbidden", text.contains(forbidden))
            }
        }
    }

    @Test fun translationsCoverEveryLanguage() {
        val res = File("src/main/res")
        fun keys(dir: String) = Regex("<string name=\"([a-z_]+)\"").findAll(File(res, "$dir/strings_v150.xml").readText())
            .map { it.groupValues[1] }.toSet()
        val base = keys("values")
        assertTrue(base.size >= 25)
        val locales = Regex("android:name=\"([a-z]+)\"").findAll(File(res, "xml/locales_config.xml").readText())
            .map { it.groupValues[1] }.filter { it != "en" }.toList()
        assertEquals(listOf("pt", "es", "fr", "it"), locales)
        for (locale in locales) assertEquals(locale, base - "support_title", keys("values-$locale"))
        val pt = File(res, "values-pt/strings_v150.xml").readText()
        assertTrue(pt.contains("Antes de confirmar o Pix, confira o nome e os dados do beneficiário apresentados pelo seu banco."))
        assertTrue(pt.contains("Contribuições temporariamente indisponíveis. As demais funcionalidades permanecem operacionais."))
        assertTrue(pt.contains("Todos os aplicativos PT2VHF são 100% gratuitos, sem publicidade, assinaturas obrigatórias ou " +
            "limitações de funcionalidades."))
    }

    @Test fun noPrivateKeyInTheRepository() {
        val root = File("..").canonicalFile
        val skip = setOf(".git", "build", ".gradle", "node_modules")
        val pemMarker = "PRIVATE" + " KEY-----"          // montado aqui para este arquivo não casar consigo mesmo
        val pkcs8Ed25519 = "MC4CAQAw" + "BQYDK2Vw"
        val suspicious = root.walkTopDown().onEnter { it.name !in skip }.filter { it.isFile && it.length() < 2_000_000 }
            .filter { it.extension in setOf("kt", "kts", "md", "json", "pem", "key", "txt", "yml", "yaml", "xml", "properties", "tsv", "sig", "swift", "py") }
            .filter { file ->
                val text = file.readText(Charsets.ISO_8859_1)
                // PEM de chave privada, ou PKCS#8 Ed25519 em Base64 (prefixo fixo do PKCS#8).
                text.contains(pemMarker) || text.contains(pkcs8Ed25519)
            }.map { it.relativeTo(root).path }.toList()
        assertEquals(emptyList<String>(), suspicious)
    }
}
