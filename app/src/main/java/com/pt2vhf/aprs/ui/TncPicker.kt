package com.pt2vhf.aprs.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pt2vhf.aprs.R
import com.pt2vhf.aprs.UiText
import com.pt2vhf.aprs.core.RtlSdrUsb
import com.pt2vhf.aprs.data.AprsRepository
import com.pt2vhf.aprs.data.Settings
import com.pt2vhf.aprs.service.AprsService
import com.pt2vhf.aprs.service.RtlSdrTnc
import com.pt2vhf.aprs.service.rtlSdrFrequencyKhz

/** #119: há um dongle RTL-SDR (RTL2832U) no USB-OTG agora? */
internal fun rtlSdrPlugged(context: Context): Boolean = runCatching {
    val usb = context.getSystemService(Context.USB_SERVICE) as UsbManager
    usb.deviceList.values.any { RtlSdrUsb.isRtlSdr(it.vendorId, it.productId) }
}.getOrDefault(false)

/**
 * #119: abre o "SDR driver" na frequência certa e, quando ele confirma, liga a escuta.
 * Devolve a função que inicia; erros vão para [onError].
 */
@Composable
internal fun rememberRtlSdrStarter(onError: (String) -> Unit): (Settings) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) AprsService.send(context, AprsService.ACTION_TCP_CONNECT)
        else onError(r.data?.getStringExtra("detailed_exception_message") ?: UiText.text(R.string.rtl_driver_failed))
    }
    return { s ->
        val khz = rtlSdrFrequencyKhz(context, s, AprsRepository.status.value)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(RtlSdrTnc.driverUri(khz * 1000L)))
        try { launcher.launch(intent) } catch (e: ActivityNotFoundException) {
            onError(UiText.text(R.string.rtl_driver_missing))
            val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${RtlSdrTnc.DRIVER_PACKAGE}"))
            runCatching { context.startActivity(market) }
        }
    }
}

/** #119: escolha do tipo de TNC pelo chip "TNC" do topo, com o RTL-SDR em destaque. */
@Composable
internal fun TncPickerDialog(
    settings: Settings,
    sdrPlugged: Boolean,
    onRtlSdr: () -> Unit,
    onType: (String) -> Unit,
    onReconnect: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.text(R.string.tnc_pick_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRtlSdr, modifier = Modifier.fillMaxWidth()) {
                    Text(UiText.text(if (sdrPlugged) R.string.tnc_pick_rtl_connect else R.string.tnc_pick_rtl),
                        fontWeight = FontWeight.Bold)
                }
                Text(UiText.text(if (sdrPlugged) R.string.tnc_pick_rtl_plugged else R.string.tnc_pick_rtl_unplugged),
                    color = Pal.muted, fontSize = 12.sp)
                Text(UiText.text(R.string.tnc_pick_others), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                listOf(
                    "bt" to "Bluetooth",
                    "ble" to UiText.text(R.string.tnc_ble),
                    "tcp" to "KISS TCP",
                    "audio" to UiText.text(R.string.tnc_audio),
                    "usb" to UiText.text(R.string.tnc_usb),
                ).forEach { (type, label) ->
                    OutlinedButton(onClick = { onType(type) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (settings.tncType == type) "✓ $label" else label)
                    }
                }
            }
        },
        confirmButton = {
            if (onReconnect != null) TextButton(onClick = onReconnect) { Text(UiText.text(R.string.tnc_pick_reconnect)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(UiText.text(R.string.close)) } },
    )
}
