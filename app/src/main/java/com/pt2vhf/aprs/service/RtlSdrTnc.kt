package com.pt2vhf.aprs.service

import com.pt2vhf.aprs.core.AfskDemodulator
import com.pt2vhf.aprs.core.Ax25
import com.pt2vhf.aprs.core.FmAudioReceiver
import com.pt2vhf.aprs.core.RtlTcp
import java.io.DataInputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicLong

/** Configuração da escuta por RTL-SDR (#116). */
data class RtlSdrConfig(
    val host: String = RtlSdrTnc.DRIVER_HOST,
    val port: Int = RtlSdrTnc.DRIVER_PORT,
    val frequencyHz: Long = 144_800_000,
    /** Ganho em décimos de dB; 0 = automático. */
    val gainTenthsDb: Int = 0,
    val ppm: Int = 0,
)

/**
 * Escuta APRS por RTL-SDR (#116), só recepção: conecta num servidor rtl_tcp (o app "SDR driver" no próprio
 * celular, em 127.0.0.1, ou um rtl_tcp na rede), sintoniza a frequência, demodula FM e AFSK no celular e
 * entrega os quadros no mesmo fluxo dos TNCs. Reconecta sozinho se a conexão cair.
 */
class RtlSdrTnc(
    private val onFrame: (String) -> Unit,
    private val onState: (connected: Boolean, name: String, error: String) -> Unit,
    private val onLevel: (Double) -> Unit,
) {
    @Volatile private var socket: Socket? = null
    @Volatile private var running = false
    @Volatile private var streaming = false
    private val epoch = AtomicLong(0L)
    @Volatile private var tunerName = NAME

    val connected: Boolean get() = streaming && socket?.let { it.isConnected && !it.isClosed } == true

    fun connect(cfg: RtlSdrConfig) {
        disconnect()
        val session = epoch.incrementAndGet()
        running = true
        Thread({ loop(session, cfg) }, "rtl-sdr").also { it.isDaemon = true; it.start() }
    }

    private fun loop(session: Long, cfg: RtlSdrConfig) {
        var backoff = 3_000L
        while (running && epoch.get() == session) {
            var s: Socket? = null
            try {
                s = Socket()
                s.connect(InetSocketAddress(cfg.host, cfg.port), 8_000)
                s.tcpNoDelay = true
                s.receiveBufferSize = 1 shl 20
                socket = s
                val input = DataInputStream(s.getInputStream().buffered(1 shl 16))
                val header = ByteArray(12)
                input.readFully(header)
                val tuner = RtlTcp.tunerType(header) ?: throw IllegalStateException(ERR_NOT_RTL_TCP)
                tunerName = RtlTcp.tunerName(tuner)
                write(s, cfg)
                val name = "$tunerName ${formatMhz(cfg.frequencyHz)} MHz"
                streaming = true
                if (epoch.get() == session) onState(true, name, "")
                backoff = 3_000L
                val rx = FmAudioReceiver()
                val demod = AfskDemodulator(FmAudioReceiver.AUDIO_RATE, true)
                val buf = ByteArray(1 shl 16)
                var lastLevel = 0L
                while (running && epoch.get() == session) {
                    val n = input.read(buf)
                    if (n < 0) break
                    if (n == 0) continue
                    val audio = rx.feed(buf, n)
                    for (frame in demod.feed(audio, audio.size)) runCatching { onFrame(Ax25.toTnc2(frame)) }
                    val now = System.currentTimeMillis()
                    if (now - lastLevel >= 250) { lastLevel = now; onLevel(demod.level) }
                }
                streaming = false
                if (epoch.get() == session) onState(false, NAME, if (running) ERR_CLOSED else "")
            } catch (e: Exception) {
                streaming = false
                if (epoch.get() == session) onState(false, NAME, when {
                    e.message == ERR_NOT_RTL_TCP -> ERR_NOT_RTL_TCP
                    cfg.host == DRIVER_HOST -> ERR_DRIVER
                    else -> e.message ?: ERR_CLOSED
                })
            } finally {
                runCatching { s?.close() }
                if (socket === s) socket = null
            }
            if (running && epoch.get() == session) runCatching { Thread.sleep(backoff) }
            backoff = (backoff * 2).coerceAtMost(30_000L)
        }
    }

    private fun write(s: Socket, cfg: RtlSdrConfig) = synchronized(this) {
        val out = s.getOutputStream()
        for (c in RtlTcp.setup(cfg.frequencyHz, cfg.gainTenthsDb, cfg.ppm)) out.write(c)
        out.flush()
    }

    /**
     * Troca frequência, ganho e ppm sem derrubar a conexão (o driver do celular encerra quando o cliente sai).
     * false se não há conexão aberta; aí quem chamou reconecta.
     */
    fun retune(cfg: RtlSdrConfig): Boolean {
        val s = socket ?: return false
        if (!connected) return false
        return runCatching {
            write(s, cfg)
            onState(true, "$tunerName ${formatMhz(cfg.frequencyHz)} MHz", "")
        }.isSuccess
    }

    fun disconnect() {
        running = false
        streaming = false
        epoch.incrementAndGet()
        runCatching { socket?.close() }
        socket = null
    }

    companion object {
        const val NAME = "RTL-SDR"
        const val DRIVER_HOST = "127.0.0.1"
        const val DRIVER_PORT = 14_423
        /** App gratuito que expõe o dongle USB como rtl_tcp no próprio celular. */
        const val DRIVER_PACKAGE = "marto.rtl_tcp_andro"
        const val ERR_DRIVER = "RTL-SDR: driver não está rodando"
        const val ERR_NOT_RTL_TCP = "RTL-SDR: o servidor não respondeu como rtl_tcp"
        const val ERR_CLOSED = "RTL-SDR: conexão encerrada"

        fun formatMhz(hz: Long): String = String.format(java.util.Locale.ROOT, "%.3f", hz / 1_000_000.0)

        /** URI do intent iqsrc:// que pede ao driver para abrir o dongle e servir rtl_tcp em 127.0.0.1. */
        // Ganho e ppm vão depois, pelos comandos do rtl_tcp (as unidades dos argumentos variam entre drivers).
        fun driverUri(frequencyHz: Long): String =
            "iqsrc://-a $DRIVER_HOST -p $DRIVER_PORT -s ${FmAudioReceiver.SAMPLE_RATE} -f ${RtlTcp.tunerFrequency(frequencyHz)}"
    }
}

/**
 * #116: país onde o usuário ESTÁ (não o do indicativo nem o do chip): primeiro a rede celular em uso, que acompanha
 * o roaming; depois o país da posição atual (Geocoder, guardado em [com.pt2vhf.aprs.data.LinkStatus.rtlCountry]
 * pelo serviço); por fim uma aproximação offline pela latitude/longitude.
 */
fun rtlSdrCountry(context: android.content.Context, status: com.pt2vhf.aprs.data.LinkStatus): String? {
    val tm = runCatching { context.getSystemService(android.telephony.TelephonyManager::class.java) }.getOrNull()
    return com.pt2vhf.aprs.core.AprsRegionFrequency.pickCountry(
        runCatching { tm?.networkCountryIso }.getOrNull(),
        status.rtlCountry,
        com.pt2vhf.aprs.core.AprsRegionFrequency.countryAt(status.lat, status.lon),
    )
}

/** País da posição pelo Geocoder do aparelho (pode usar a rede; chamar fora da thread principal). */
@Suppress("DEPRECATION")
fun geocodeCountry(context: android.content.Context, lat: Double, lon: Double): String? = runCatching {
    if (!android.location.Geocoder.isPresent()) return null
    android.location.Geocoder(context, java.util.Locale.ROOT).getFromLocation(lat, lon, 1)
        ?.firstOrNull()?.countryCode?.uppercase()?.takeIf { it.length == 2 }
}.getOrNull()

/** Frequência efetiva em kHz: a fixada pelo usuário ou a padrão do país onde ele está. */
fun rtlSdrFrequencyKhz(context: android.content.Context, s: com.pt2vhf.aprs.data.Settings,
                       status: com.pt2vhf.aprs.data.LinkStatus): Int =
    if (s.rtlFreqKhz > 0) s.rtlFreqKhz
    else com.pt2vhf.aprs.core.AprsRegionFrequency.forCountry(rtlSdrCountry(context, status))
