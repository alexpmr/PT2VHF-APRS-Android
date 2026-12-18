package com.pt2vhf.aprs.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pt2vhf.aprs.BuildConfig
import com.pt2vhf.aprs.R
import com.pt2vhf.aprs.UiText
import com.pt2vhf.aprs.support.PixCode
import com.pt2vhf.aprs.support.SupportClient
import com.pt2vhf.aprs.support.SupportService
import com.pt2vhf.aprs.support.SupportStatus
import com.pt2vhf.aprs.support.SupportTrust
import com.pt2vhf.aprs.support.SupportUrls
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * #110 PT2VHF Support: tela "Apoie o projeto" (Pix, Buy Me a Coffee e GitHub Sponsors).
 *
 * O app continua 100% gratuito; nenhuma função consulta este módulo. A tela só mostra o que veio de uma configuração
 * assinada e validada (pacote `support`). Nada é consultado antes de a tela abrir, e a consulta roda fora da thread
 * principal. Não existe no build do Google Play (`BuildConfig.SUPPORT_SCREEN`), nem na API para outros apps.
 */
object SupportModule {
    /** Liga a tela e os botões ♥. Falso no build do Google Play (`-Pplay=true`). */
    val enabled: Boolean get() = BuildConfig.SUPPORT_SCREEN

    @Volatile private var instance: SupportService? = null

    fun service(context: Context): SupportService = instance ?: synchronized(this) {
        instance ?: SupportService(
            // Fora do backup do Android: cache e estado são deste aparelho.
            directory = File(context.applicationContext.noBackupFilesDir, "pt2vhf-support"),
            fetch = SupportClient(BuildConfig.VERSION_NAME)::fetch,
            log = { Log.i("PT2VHF", it) }, // só códigos de motivo; nunca chave, valor ou payload
        ).also { instance = it }
    }

    /**
     * Abre um endereço já validado no navegador padrão do sistema, nunca numa janela interna nem noutro app que
     * se registre para o domínio: o seletor só casa com aplicativos que abrem qualquer endereço https (navegadores).
     */
    fun openInBrowser(context: Context, validatedUrl: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(validatedUrl)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            selector = Intent(Intent.ACTION_VIEW, Uri.parse("https://")).addCategory(Intent.CATEGORY_BROWSABLE)
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }
}

/** Valor "25.00" mostrado com vírgula fora do inglês (só exibição; o código Pix usa sempre o ponto). */
private fun displayAmount(amount: String): String =
    if (UiText.locale().language == "en") amount else amount.replace('.', ',')

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportDialog(onDismiss: () -> Unit, injected: SupportService? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // [injected] só nos testes de interface (chave descartável e rede simulada); o app usa sempre o serviço real.
    val service = remember { injected ?: SupportModule.service(context) }
    var status by remember { mutableStateOf<SupportStatus?>(null) }
    var code by remember { mutableStateOf<PixCode?>(null) }
    var typed by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }

    // A consulta só começa aqui, quando a tela abre, e nunca na thread principal.
    LaunchedEffect(Unit) {
        while (true) {
            val current = withContext(Dispatchers.IO) { service.status() }
            status = current
            if (current.state != "loading") break
            delay(400)
        }
    }

    fun generate(block: () -> PixCode) {
        notice = null
        scope.launch {
            code = try {
                withContext(Dispatchers.Default) { block() }
            } catch (e: IllegalArgumentException) {
                notice = UiText.text(R.string.support_invalid_amount, displayAmount("1.00"), displayAmount("10000.00"))
                null
            } catch (e: IllegalStateException) {
                status = withContext(Dispatchers.IO) { service.status() }
                null
            }
        }
    }

    fun open(method: String) {
        notice = null
        // O endereço é conferido de novo agora, pela configuração validada; a tela não passa endereço nenhum.
        val url = try {
            service.url(method)
        } catch (e: RuntimeException) {
            status = service.status()
            return
        }
        if (!SupportModule.openInBrowser(context, url)) notice = UiText.text(R.string.support_no_browser)
    }

    Dialog(onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Pal.ground).windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("supportDialog")) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("♥ " + UiText.text(R.string.support_title), color = Pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(UiText.text(R.string.support_intro), color = Pal.text, fontSize = 14.sp)
                val current = status
                when {
                    current == null || current.state == "loading" ->
                        Text(UiText.text(R.string.support_loading), color = Pal.muted, fontSize = 14.sp)
                    !current.available ->
                        Text(UiText.text(R.string.support_unavailable), color = Pal.orange, fontSize = 14.sp,
                            modifier = Modifier.testTag("supportUnavailable"))
                    else -> {
                        current.pix?.let { pix ->
                            SupportCard {
                                Text(UiText.text(R.string.support_pix_title), color = Pal.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(UiText.text(R.string.support_pix_choose), color = Pal.muted, fontSize = 13.sp)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    pix.amounts.forEachIndexed { index, amount ->
                                        OutlinedButton(onClick = { generate { service.pixSuggested(index) } }) {
                                            Text("R$ " + displayAmount(amount))
                                        }
                                    }
                                    OutlinedButton(onClick = { generate { service.pix(null) } }) {
                                        Text(UiText.text(R.string.support_pix_open))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = typed, onValueChange = { typed = it.take(12) }, singleLine = true,
                                        label = { Text(UiText.text(R.string.support_pix_other)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f))
                                    Button(onClick = { val text = typed.trim(); generate { service.pix(text) } }) {
                                        Text(UiText.text(R.string.support_pix_generate))
                                    }
                                }
                                code?.let { PixResult(it, onCopy = {
                                    // Copia o código guardado em memória, não o texto mostrado na tela.
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Pix", it.payload))
                                    notice = UiText.text(R.string.support_pix_copied)
                                }) }
                                Text(UiText.text(R.string.support_pix_how), color = Pal.muted, fontSize = 13.sp)
                                Text(UiText.text(R.string.support_pix_never), color = Pal.muted, fontSize = 13.sp)
                            }
                        }
                        current.buyMeACoffee?.let { url ->
                            LinkRow(UiText.text(R.string.support_bmc), SupportUrls.host(url)) { open("buy_me_a_coffee") }
                        }
                        current.githubSponsors?.let { url ->
                            LinkRow(UiText.text(R.string.support_sponsors), SupportUrls.host(url)) { open("github_sponsors") }
                        }
                        if (current.buyMeACoffee != null || current.githubSponsors != null) {
                            Text(UiText.text(R.string.support_links_note), color = Pal.muted, fontSize = 13.sp)
                        }
                    }
                }
                notice?.let { Text(it, color = Pal.green, fontSize = 13.sp) }
                Text(UiText.text(R.string.support_thanks), color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(SupportUrls.host(SupportTrust.SITE_URL), color = Pal.accent, fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        val site = SupportUrls.validate("site", SupportTrust.SITE_URL)
                        if (!SupportModule.openInBrowser(context, site)) notice = UiText.text(R.string.support_no_browser)
                    })
            }
            // Rodapé fixo: o aviso do beneficiário fica sempre visível, com a tela rolada ou não.
            Column(Modifier.fillMaxWidth().background(Pal.bar).padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(UiText.text(R.string.support_pix_warning), color = Pal.yellow, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.testTag("supportWarning"))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(UiText.text(R.string.support_close), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun SupportCard(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Pal.card, RoundedCornerShape(10.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun PixResult(code: PixCode, onCopy: () -> Unit) {
    // Dados recebidos entram sempre como texto puro.
    Text(UiText.text(R.string.support_pix_recipient, code.merchantName, code.merchantCity), color = Pal.text, fontSize = 14.sp)
    Text(code.amount?.let { UiText.text(R.string.support_pix_amount, displayAmount(it)) }
        ?: UiText.text(R.string.support_pix_open_amount), color = Pal.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    QrCode(code.qr)
    Text(UiText.text(R.string.support_pix_code), color = Pal.muted, fontSize = 12.sp)
    Text(code.payload, color = Pal.text, fontSize = 11.sp,
        modifier = Modifier.fillMaxWidth().border(1.dp, Pal.line, RoundedCornerShape(6.dp)).padding(8.dp))
    Button(onClick = onCopy, colors = ButtonDefaults.buttonColors(containerColor = Pal.blue)) {
        Text(UiText.text(R.string.support_pix_copy))
    }
}

/** QR desenhado a partir da matriz gerada no aparelho, com margem branca de 4 módulos. */
@Composable
private fun QrCode(rows: List<String>) {
    val description = UiText.text(R.string.support_qr_description)
    Canvas(Modifier.size(240.dp).background(Color.White).semantics { contentDescription = description }) {
        val modules = rows.size + 8
        val cell = size.minDimension / modules
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, bit ->
                if (bit == '1') drawRect(Color.Black, Offset((x + 4) * cell, (y + 4) * cell), Size(cell + 0.5f, cell + 0.5f))
            }
        }
    }
}

@Composable
private fun LinkRow(label: String, host: String, onClick: () -> Unit) {
    // O nome do servidor de destino aparece ao lado do link.
    Row(Modifier.fillMaxWidth().background(Pal.card, RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text("$host ↗", color = Pal.accent, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Botão "♥ Apoie o projeto" para a aba Sobre (e outras telas que quiserem o acesso redundante). */
@Composable
fun SupportButton(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.testTag("supportAboutButton")) {
        Text("♥ " + UiText.text(R.string.support_button), color = Color(0xFFFF6B8B), fontWeight = FontWeight.Bold)
    }
}
