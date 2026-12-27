package com.pt2vhf.aprs.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothManager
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

/** Dispositivo que pode servir de TNC, mostrado na janela do chip "TNC" (#119). */
internal data class TncDevice(val kind: String, val name: String, val address: String = "")

/** #119: dongle RTL-SDR, adaptadores USB e rádios Bluetooth pareados que estão disponíveis agora. */
@SuppressLint("MissingPermission")
internal fun availableTncDevices(context: Context): List<TncDevice> {
    val list = mutableListOf<TncDevice>()
    runCatching {
        val usb = context.getSystemService(Context.USB_SERVICE) as UsbManager
        usb.deviceList.values.forEach { d ->
            val name = runCatching { d.productName }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: "USB %04X:%04X".format(d.vendorId, d.productId)
            list += TncDevice(if (RtlSdrUsb.isRtlSdr(d.vendorId, d.productId)) "rtlsdr" else "usb", name)
        }
    }
    runCatching {
        context.getSystemService(BluetoothManager::class.java)?.adapter?.bondedDevices?.forEach { d ->
            list += TncDevice("bt", runCatching { d.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: d.address, d.address)
        }
    }
    return list.sortedBy { listOf("rtlsdr", "usb", "bt").indexOf(it.kind) }
}

/** #119: janela do chip "TNC": dispositivos encontrados (o RTL-SDR primeiro) e os outros tipos de TNC. */
@Composable
internal fun TncPickerDialog(
    settings: Settings,
    devices: List<TncDevice>,
    onDevice: (TncDevice) -> Unit,
    onRtlSdr: () -> Unit,
    onType: (String) -> Unit,
    onReconnect: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val sdrPlugged = devices.any { it.kind == "rtlsdr" }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(UiText.text(R.string.tnc_pick_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(UiText.text(R.string.tnc_pick_devices), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                devices.forEach { d ->
                    val label = when (d.kind) {
                        "rtlsdr" -> "📡 ${d.name} (RTL-SDR)"
                        "usb" -> "🔌 ${d.name} (USB)"
                        else -> "ᛒ ${d.name} (Bluetooth)"
                    }
                    val current = (d.kind == "bt" && settings.tncType == "bt" && settings.btAddress == d.address) ||
                        (d.kind != "bt" && settings.tncType == d.kind)
                    if (d.kind == "rtlsdr") Button(onClick = { onDevice(d) }, modifier = Modifier.fillMaxWidth()) {
                        Text(label, fontWeight = FontWeight.Bold)
                    } else OutlinedButton(onClick = { onDevice(d) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (current) "✓ $label" else label)
                    }
                }
                if (devices.isEmpty()) Text(UiText.text(R.string.tnc_pick_none), color = Pal.muted, fontSize = 12.sp)
                if (sdrPlugged) Text(UiText.text(R.string.tnc_pick_rtl_plugged), color = Pal.muted, fontSize = 12.sp)
                else {
                    OutlinedButton(onClick = onRtlSdr, modifier = Modifier.fillMaxWidth()) {
                        Text(UiText.text(R.string.tnc_pick_rtl), fontWeight = FontWeight.Bold, color = Pal.accent)
                    }
                    Text(UiText.text(R.string.tnc_pick_rtl_unplugged), color = Pal.muted, fontSize = 12.sp)
                }
                Text(UiText.text(R.string.tnc_pick_others), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                listOf(
                    "bt" to "Bluetooth",
                    "ble" to UiText.text(R.string.tnc_ble),
                    "tcp" to "KISS TCP",
                    "audio" to UiText.text(R.string.tnc_audio),
                    "usb" to UiText.text(R.string.tnc_usb),
                ).forEach { (type, label) ->
                    TextButton(onClick = { onType(type) }, modifier = Modifier.fillMaxWidth()) {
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
