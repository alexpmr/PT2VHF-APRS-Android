package com.pt2vhf.aprs.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pt2vhf.aprs.R
import com.pt2vhf.aprs.UiText
import com.pt2vhf.aprs.data.AprsRepository
import com.pt2vhf.aprs.data.callsWithRoles
import com.pt2vhf.aprs.data.stationRoleCounts
import com.pt2vhf.aprs.service.AprsService
import kotlinx.coroutines.launch

/**
 * Apagar seletivo (pedido do mantenedor, 24/12/2026): em Configurações → Sistema → Dados locais, marcar o que
 * apagar: estações por tipo (com enlaces e trilhas), tracklog, histórico RF, mensagens, logs, objetos e rotas.
 */
@Composable
internal fun SelectiveClearDialog(onDismiss: () -> Unit, onResult: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stations by AprsRepository.stations.collectAsState()
    val track by AprsRepository.track.collectAsState()
    val rfEvents by AprsRepository.rfEvents.collectAsState()
    val messages by AprsRepository.messages.collectAsState()
    val packetLog by AprsRepository.packetLog.collectAsState()
    val objects by AprsRepository.myObjects.collectAsState()
    val routes by AprsRepository.routes.collectAsState()
    val roleCounts = remember(stations) { stationRoleCounts(stations.values) }
    var roles by remember { mutableStateOf(emptySet<String>()) }
    var wipeTrack by remember { mutableStateOf(false) }
    var wipeRf by remember { mutableStateOf(false) }
    var wipeMessages by remember { mutableStateOf(false) }
    var wipeLogs by remember { mutableStateOf(false) }
    var wipeObjects by remember { mutableStateOf(false) }
    var wipeRoutes by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val anything = roles.isNotEmpty() || wipeTrack || wipeRf || wipeMessages || wipeLogs || wipeObjects || wipeRoutes

    @Composable
    fun row(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().clickable(enabled = enabled && !busy) { onChange(!checked) },
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked, onChange, enabled = enabled && !busy)
            Text(label, fontSize = 14.sp, color = if (enabled) Pal.text else Pal.muted)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = Pal.bar,
        title = { Text(UiText.text(R.string.selective_clear_title)) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                Text(UiText.text(R.string.selective_clear_stations), color = Pal.muted, fontSize = 13.sp)
                if (roleCounts.isEmpty()) Text(UiText.text(R.string.selective_clear_none), color = Pal.muted, fontSize = 13.sp)
                roleCounts.forEach { (role, n) ->
                    row("${UiText.role(role)} ($n)", role in roles) { on -> roles = if (on) roles + role else roles - role }
                }
                Text(UiText.text(R.string.selective_clear_other), color = Pal.muted, fontSize = 13.sp)
                row(UiText.text(R.string.selective_clear_track, track.size), wipeTrack, track.isNotEmpty()) { wipeTrack = it }
                row(UiText.text(R.string.selective_clear_rf, rfEvents.size), wipeRf, rfEvents.isNotEmpty()) { wipeRf = it }
                row(UiText.text(R.string.selective_clear_messages, messages.size), wipeMessages, messages.isNotEmpty()) { wipeMessages = it }
                row(UiText.text(R.string.selective_clear_logs, packetLog.size), wipeLogs, packetLog.isNotEmpty()) { wipeLogs = it }
                row(UiText.text(R.string.selective_clear_objects, objects.size), wipeObjects, objects.isNotEmpty()) { wipeObjects = it }
                row(UiText.text(R.string.selective_clear_routes, routes.size), wipeRoutes, routes.isNotEmpty()) { wipeRoutes = it }
                Text(UiText.text(R.string.selective_clear_note), color = Pal.muted, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(enabled = anything && !busy, onClick = {
                busy = true
                scope.launch {
                    var ok = true
                    if (roles.isNotEmpty()) {
                        ok = runCatching { AprsRepository.deleteStations(callsWithRoles(stations.values, roles)) }.getOrDefault(false) && ok
                    }
                    if (wipeTrack) AprsRepository.clearTrack()
                    if (wipeRf) AprsRepository.clearRfEvents()
                    if (wipeMessages) {
                        messages.filter { canCancel(it) }.forEach { m ->
                            AprsService.send(context, AprsService.ACTION_MSG_CANCEL, mapOf(AprsService.EXTRA_MESSAGE_ID to m.id.toString()))
                        }
                        ok = runCatching { AprsRepository.clearMessages() }.getOrDefault(false) && ok
                    }
                    if (wipeLogs) ok = runCatching { AprsRepository.clearPacketLog() }.getOrDefault(false) && ok
                    if (wipeObjects) AprsRepository.clearObjects()
                    if (wipeRoutes) AprsRepository.clearRoutes()
                    busy = false
                    onResult(UiText.text(if (ok) R.string.clear_local_data_success else R.string.clear_local_data_error))
                    onDismiss()
                }
            }) { Text(UiText.text(R.string.selective_clear_confirm), color = Pal.orange) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(UiText.text(R.string.cancel)) } },
    )
}
