package com.pt2vhf.aprs.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pt2vhf.aprs.R
import com.pt2vhf.aprs.UiText
import com.pt2vhf.aprs.core.APRS_FREQUENCIES
import com.pt2vhf.aprs.core.AprsRegionFrequency
import com.pt2vhf.aprs.core.countryName
import com.pt2vhf.aprs.data.AprsRepository
import com.pt2vhf.aprs.data.Settings
import com.pt2vhf.aprs.service.AprsService
import com.pt2vhf.aprs.service.RtlSdrTnc
import com.pt2vhf.aprs.service.rtlSdrCountry

/** #116: escuta APRS com RTL-SDR (só recepção). */
@Composable
internal fun RtlSdrCard(settings: Settings, onChange: (Settings) -> Unit) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val status by AprsRepository.status.collectAsState()
    val country = remember(status.rtlCountry, status.lat, status.lon) { rtlSdrCountry(context, status) }
    val autoKhz = AprsRegionFrequency.forCountry(country)
    val effectiveKhz = if (settings.rtlFreqKhz > 0) settings.rtlFreqKhz else autoKhz
    var freqText by remember(settings.rtlFreqKhz) {
        mutableStateOf(if (settings.rtlFreqKhz > 0) AprsRegionFrequency.formatMhz(settings.rtlFreqKhz) else "")
    }
    var host by remember(settings.rtlHost) { mutableStateOf(settings.rtlHost) }
    var port by remember(settings.rtlPort) { mutableStateOf(settings.rtlPort.toString()) }
    var ppm by remember(settings.rtlPpm) { mutableStateOf(settings.rtlPpm.toString()) }
    var gainIndex by remember(settings.rtlGain) {
        mutableStateOf(Settings.RTL_GAINS.indexOfFirst { it >= settings.rtlGain }.coerceAtLeast(0))
    }
    var driverError by remember { mutableStateOf("") }
    val driverInstalled = remember(driverError) {
        runCatching { context.packageManager.getPackageInfo(RtlSdrTnc.DRIVER_PACKAGE, 0) }.isSuccess
    }
    val driverLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            driverError = ""
            AprsService.send(context, AprsService.ACTION_TCP_CONNECT)
        } else driverError = r.data?.getStringExtra("detailed_exception_message")
            ?: UiText.text(R.string.rtl_driver_failed)
    }
    fun startDriver() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(RtlSdrTnc.driverUri(effectiveKhz * 1000L)))
        try { driverLauncher.launch(intent) } catch (e: ActivityNotFoundException) {
            driverError = UiText.text(R.string.rtl_driver_missing)
        }
    }
    fun installDriver() {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${RtlSdrTnc.DRIVER_PACKAGE}"))
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${RtlSdrTnc.DRIVER_PACKAGE}"))
        runCatching { context.startActivity(market) }.onFailure { runCatching { context.startActivity(web) } }
    }
    val listening = status.tncConnected && settings.tncType == "rtlsdr"

    SectionCard(UiText.text(R.string.rtl_card)) {
        Text(UiText.text(R.string.rtl_hint), color = Pal.muted, fontSize = 12.sp)
        Text(when {
            listening -> UiText.text(R.string.rtl_listening, AprsRegionFrequency.formatMhz(effectiveKhz))
            driverError.isNotBlank() -> driverError
            else -> UiText.connectionError(status.tncError).ifBlank { "—" }
        }, color = if (listening) Pal.green else Pal.muted, fontSize = 13.sp)
        Text(UiText.text(R.string.audio_level), fontSize = 12.sp, color = Pal.muted)
        LinearProgressIndicator(progress = { if (listening) (status.audioLevel * 4).toFloat().coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth().height(8.dp), color = Pal.green)

        // Fonte do sinal
        Text(UiText.text(R.string.rtl_source), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedChoice(UiText.text(R.string.rtl_source_driver), settings.rtlSource == "driver") {
                onChange(settings.copy(rtlSource = "driver"))
            }
            OutlinedChoice(UiText.text(R.string.rtl_source_network), settings.rtlSource == "network") {
                onChange(settings.copy(rtlSource = "network"))
            }
        }
        if (settings.rtlSource == "network") {
            Text(UiText.text(R.string.rtl_network_hint), color = Pal.muted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(host, { host = it.trim().lowercase(java.util.Locale.ROOT) }, singleLine = true, modifier = Modifier.weight(2f),
                    label = { Text(UiText.text(R.string.server)) }, keyboardOptions = HOST_KEYBOARD)
                OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, singleLine = true, modifier = Modifier.weight(1f),
                    label = { Text(UiText.text(R.string.port)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        } else {
            Text(UiText.text(R.string.rtl_driver_hint), color = Pal.muted, fontSize = 12.sp)
            if (!driverInstalled) TextButton(onClick = ::installDriver) { Text(UiText.text(R.string.rtl_install_driver), color = Pal.orange) }
        }

        // Frequência
        Text(UiText.text(R.string.rtl_frequency), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(if (settings.rtlFreqKhz > 0) UiText.text(R.string.rtl_freq_manual, AprsRegionFrequency.formatMhz(settings.rtlFreqKhz))
            else UiText.text(R.string.rtl_freq_auto, AprsRegionFrequency.formatMhz(autoKhz),
                countryName(country, locale) ?: UiText.text(R.string.rtl_country_unknown)),
            fontSize = 13.sp, color = Pal.muted)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedChoice(UiText.text(R.string.rtl_freq_auto_chip), settings.rtlFreqKhz == 0) { onChange(settings.copy(rtlFreqKhz = 0)) }
            APRS_FREQUENCIES.mapNotNull { AprsRegionFrequency.parseKhz(it.mhz) }.distinct().forEach { khz ->
                OutlinedChoice(AprsRegionFrequency.formatMhz(khz), settings.rtlFreqKhz == khz) { onChange(settings.copy(rtlFreqKhz = khz)) }
            }
        }
        val parsed = AprsRegionFrequency.parseKhz(freqText)
        OutlinedTextField(freqText, { freqText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(10) }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), label = { Text(UiText.text(R.string.rtl_freq_custom)) },
            isError = freqText.isNotBlank() && parsed == null,
            supportingText = { Text(UiText.text(R.string.rtl_freq_custom_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))

        // Ganho e correção
        Text(if (gainIndex == 0) UiText.text(R.string.rtl_gain_auto)
            else UiText.text(R.string.rtl_gain_db, String.format(locale, "%.1f", Settings.RTL_GAINS[gainIndex] / 10.0)), fontSize = 13.sp)
        Slider(gainIndex.toFloat(), { gainIndex = it.toInt() }, valueRange = 0f..(Settings.RTL_GAINS.size - 1).toFloat(),
            steps = Settings.RTL_GAINS.size - 2, onValueChangeFinished = { onChange(settings.copy(rtlGain = Settings.RTL_GAINS[gainIndex])) })
        OutlinedTextField(ppm, { v -> ppm = v.filterIndexed { i, c -> c.isDigit() || (i == 0 && c == '-') }.take(4) }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), label = { Text(UiText.text(R.string.rtl_ppm)) },
            supportingText = { Text(UiText.text(R.string.rtl_ppm_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

        val portN = port.toIntOrNull()
        val canStart = (settings.rtlSource == "driver" || (host.isNotBlank() && portN != null && portN in 1..65535)) &&
            (freqText.isBlank() || parsed != null)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(enabled = canStart, onClick = {
                val updated = settings.copy(
                    rtlFreqKhz = if (freqText.isBlank()) 0 else parsed ?: settings.rtlFreqKhz,
                    rtlHost = host.trim(), rtlPort = portN ?: settings.rtlPort,
                    rtlPpm = (ppm.toIntOrNull() ?: 0).coerceIn(-200, 200))
                onChange(updated) // com a escuta ligada, o serviço só ressintoniza
                driverError = ""
                if (listening) Unit
                else if (updated.rtlSource == "driver") {
                    val khz = if (updated.rtlFreqKhz > 0) updated.rtlFreqKhz else autoKhz
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(RtlSdrTnc.driverUri(khz * 1000L)))
                    try { driverLauncher.launch(intent) } catch (e: ActivityNotFoundException) {
                        driverError = UiText.text(R.string.rtl_driver_missing)
                    }
                } else AprsService.send(context, AprsService.ACTION_TCP_CONNECT)
            }) { Text(UiText.text(if (listening) R.string.rtl_apply else R.string.rtl_start)) }
            if (settings.rtlSource == "driver" && !listening && status.tncError.isNotBlank())
                OutlinedButton(onClick = ::startDriver) { Text(UiText.text(R.string.rtl_reopen_driver)) }
        }
        Text(UiText.text(R.string.rtl_rx_only_note), color = Pal.muted, fontSize = 11.sp)
    }
}
