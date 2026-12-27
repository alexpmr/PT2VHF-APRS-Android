package com.pt2vhf.aprs.core

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Recepção APRS com RTL-SDR (#116), em código puro e testável na JVM.
 *
 *  - [FmAudioReceiver]: amostras I/Q de 8 bits sem sinal (formato do rtl_tcp) → áudio FM de 48 kHz para o
 *    [AfskDemodulator] que já existe. O rádio é sintonizado [FmAudioReceiver.OFFSET_HZ] abaixo da frequência
 *    APRS (fora do pico de DC do RTL2832U); o sinal é trazido para o centro com um oscilador de fs/4
 *    (só trocas de sinal), filtrado e decimado em dois estágios (960 k → 192 k → 48 k) e demodulado em FM
 *    pelo discriminador de fase.
 *  - [RtlTcp]: comandos do protocolo rtl_tcp (1 byte de comando + 4 bytes big-endian).
 *  - [AprsRegionFrequency]: frequência APRS padrão do país onde o usuário está.
 */

/** FIR passa-baixas com decimação; janela de Blackman, coeficientes calculados uma vez. */
internal class DecimatingFir(private val taps: FloatArray, private val factor: Int) {
    private val n = taps.size
    private val bufI = FloatArray(n * 2)
    private val bufQ = FloatArray(n * 2)
    private var pos = 0
    private var phase = 0

    /** Empurra uma amostra complexa; devolve true quando há saída em [outI]/[outQ]. */
    var outI = 0f; private set
    var outQ = 0f; private set

    fun push(i: Float, q: Float): Boolean {
        bufI[pos] = i; bufI[pos + n] = i
        bufQ[pos] = q; bufQ[pos + n] = q
        pos++
        if (pos == n) pos = 0
        if (++phase < factor) return false
        phase = 0
        var accI = 0f
        var accQ = 0f
        // bufI[pos .. pos+n) é a janela, da amostra mais antiga para a mais nova.
        for (k in 0 until n) {
            val t = taps[k]
            accI += t * bufI[pos + k]
            accQ += t * bufQ[pos + k]
        }
        outI = accI; outQ = accQ
        return true
    }

    companion object {
        /** Passa-baixas de [length] coeficientes com corte em [cutoffHz] para a taxa [rate], ganho 1 no DC. */
        fun lowPass(length: Int, cutoffHz: Double, rate: Double): FloatArray {
            val fc = cutoffHz / rate
            val m = length - 1
            val h = DoubleArray(length) { k ->
                val x = k - m / 2.0
                val sinc = if (x == 0.0) 2 * PI * fc else sin(2 * PI * fc * x) / x
                val w = 0.42 - 0.5 * cos(2 * PI * k / m) + 0.08 * cos(4 * PI * k / m)
                sinc * w
            }
            val sum = h.sum()
            return FloatArray(length) { (h[it] / sum).toFloat() }
        }
    }
}

class FmAudioReceiver {
    private val stage1 = DecimatingFir(DecimatingFir.lowPass(33, 40_000.0, SAMPLE_RATE.toDouble()), 5)
    private val stage2 = DecimatingFir(DecimatingFir.lowPass(64, 8_000.0, SAMPLE_RATE / 5.0), 4)
    private var mixPhase = 0
    private var lastI = 1f
    private var lastQ = 0f
    private var oddByte = -1
    private var dc = 0f

    /**
     * Converte [length] bytes I/Q (I,Q,I,Q… sem sinal, 127,5 = zero) em áudio PCM de 16 bits a [AUDIO_RATE].
     * Aceita blocos com número ímpar de bytes (o byte que sobra fica para a próxima chamada).
     */
    fun feed(iq: ByteArray, length: Int = iq.size): ShortArray {
        val out = ShortArray((length + 2) / (2 * DECIMATION) + 2)
        var count = 0
        var k = 0
        if (oddByte >= 0 && length > 0) {
            count = sample(oddByte, iq[0].toInt() and 0xFF, out, count)
            oddByte = -1
            k = 1
        }
        while (k + 1 < length) {
            count = sample(iq[k].toInt() and 0xFF, iq[k + 1].toInt() and 0xFF, out, count)
            k += 2
        }
        if (k < length) oddByte = iq[k].toInt() and 0xFF
        return if (count == out.size) out else out.copyOf(count)
    }

    private fun sample(ib: Int, qb: Int, out: ShortArray, count: Int): Int {
        val i = (ib - 127.5f) / 127.5f
        val q = (qb - 127.5f) / 127.5f
        // Multiplica por e^(-jπn/2): o sinal em +fs/4 vem para 0 Hz.
        val mi: Float
        val mq: Float
        when (mixPhase) {
            0 -> { mi = i; mq = q }
            1 -> { mi = q; mq = -i }
            2 -> { mi = -i; mq = -q }
            else -> { mi = -q; mq = i }
        }
        mixPhase = (mixPhase + 1) and 3
        if (!stage1.push(mi, mq)) return count
        if (!stage2.push(stage1.outI, stage1.outQ)) return count
        val ci = stage2.outI
        val cq = stage2.outQ
        // Discriminador: ângulo de x[n]·conj(x[n-1]).
        val re = ci * lastI + cq * lastQ
        val im = cq * lastI - ci * lastQ
        lastI = ci; lastQ = cq
        val d = atan2(im.toDouble(), re.toDouble()).toFloat()
        // Remove o DC lento (erro de frequência do cristal do dongle).
        dc += (d - dc) * 0.0005f
        val v = ((d - dc) * AUDIO_GAIN).roundToInt().coerceIn(-32767, 32767)
        out[count] = v.toShort()
        return count + 1
    }

    companion object {
        const val SAMPLE_RATE = 960_000
        const val AUDIO_RATE = 48_000
        const val DECIMATION = SAMPLE_RATE / AUDIO_RATE
        /** O dongle fica sintonizado OFFSET_HZ abaixo da frequência desejada (fs/4). */
        const val OFFSET_HZ = SAMPLE_RATE / 4
        /** 3 kHz de desvio ≈ 0,39 rad por amostra → ~12 000 no PCM. */
        private const val AUDIO_GAIN = 30_000f
    }
}

/** Comandos do rtl_tcp (mesmos do driver "SDR driver" para Android). */
object RtlTcp {
    const val SET_FREQUENCY = 0x01
    const val SET_SAMPLE_RATE = 0x02
    const val SET_GAIN_MODE = 0x03
    const val SET_GAIN = 0x04
    const val SET_FREQ_CORRECTION = 0x05
    const val SET_AGC_MODE = 0x08

    fun command(cmd: Int, param: Int): ByteArray = byteArrayOf(cmd.toByte(),
        (param ushr 24).toByte(), (param ushr 16).toByte(), (param ushr 8).toByte(), param.toByte())

    /** Comandos iniciais: taxa, frequência (com o deslocamento do receptor), ganho e correção em ppm. */
    fun setup(frequencyHz: Long, gainTenthsDb: Int, ppm: Int): List<ByteArray> = buildList {
        add(command(SET_SAMPLE_RATE, FmAudioReceiver.SAMPLE_RATE))
        add(command(SET_FREQ_CORRECTION, ppm))
        add(command(SET_FREQUENCY, tunerFrequency(frequencyHz).toInt()))
        if (gainTenthsDb <= 0) {
            add(command(SET_GAIN_MODE, 0))
            add(command(SET_AGC_MODE, 1))
        } else {
            add(command(SET_GAIN_MODE, 1))
            add(command(SET_AGC_MODE, 0))
            add(command(SET_GAIN, gainTenthsDb))
        }
    }

    fun tunerFrequency(frequencyHz: Long): Long = frequencyHz - FmAudioReceiver.OFFSET_HZ

    /** Cabeçalho de 12 bytes do servidor: "RTL0", tipo do sintonizador e número de ganhos. null se não for rtl_tcp. */
    fun tunerType(header: ByteArray): Int? {
        if (header.size < 12 || header[0] != 'R'.code.toByte() || header[1] != 'T'.code.toByte() ||
            header[2] != 'L'.code.toByte() || header[3] != '0'.code.toByte()) return null
        return ((header[4].toInt() and 0xFF) shl 24) or ((header[5].toInt() and 0xFF) shl 16) or
            ((header[6].toInt() and 0xFF) shl 8) or (header[7].toInt() and 0xFF)
    }

    fun tunerName(type: Int?): String = when (type) {
        1 -> "E4000"; 2 -> "FC0012"; 3 -> "FC0013"; 4 -> "FC2580"; 5 -> "R820T"; 6 -> "R828D"
        else -> "RTL-SDR"
    }
}

/**
 * Frequência APRS de 1200 bd mais usada em cada país (referência; o usuário pode trocar).
 * Fontes: aprs.org, APRSISCE/32 "Frequencies", sigidwiki e planos de banda nacionais.
 */
object AprsRegionFrequency {
    const val DEFAULT_KHZ = 144_800

    private val byCountry: Map<String, Int> = buildMap {
        // Américas
        for (c in listOf("US", "CA", "MX", "PR", "CO", "CL", "PE", "EC", "BO", "PA", "CR", "GT", "HN", "SV", "NI",
            "DO", "CU", "JM", "BS", "TT", "HT", "BZ", "VE", "PY", "GY", "SR")) put(c, 144_390)
        put("BR", 145_570)
        put("AR", 144_930); put("UY", 144_930)
        // Ásia e Oceania
        for (c in listOf("ID", "MY", "PH", "IN", "SG", "VN", "LK", "BD", "PK")) put(c, 144_390)
        put("TH", 145_525)
        put("JP", 144_660) // 144,640 no Japão é 9600 bd
        put("CN", 144_640); put("TW", 144_640); put("HK", 144_640); put("MO", 144_640)
        put("KR", 144_620) // a confirmar com o plano de banda coreano
        put("AU", 145_175)
        put("NZ", 144_575)
    }

    /** Frequência padrão (kHz) para o código ISO do país; Europa, África, Oriente Médio e Rússia: 144,800. */
    fun forCountry(iso: String?): Int = iso?.trim()?.uppercase()?.takeIf { it.length == 2 }?.let { byCountry[it] } ?: DEFAULT_KHZ

    /**
     * País aproximado pela posição, sem internet (caixas grosseiras, só para quando não há rede celular nem
     * Geocoder). Fica do lado da frequência: zonas de fronteira podem cair no vizinho. null = desconhecido.
     */
    fun countryAt(lat: Double?, lon: Double?): String? {
        if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        fun box(la1: Double, la2: Double, lo1: Double, lo2: Double) = lat in la1..la2 && lon in lo1..lo2
        return when {
            box(-48.0, -34.0, 165.0, 179.9) -> "NZ"
            box(-44.0, -10.0, 112.0, 154.0) -> "AU"
            box(24.0, 46.0, 128.0, 146.0) -> "JP"
            box(-35.0, -30.0, -58.2, -53.0) -> "UY"
            box(-56.0, -21.8, -73.5, -53.6) && !(lat > -27.0 && lon > -58.0) && lon > -69.5 -> "AR"
            box(-34.0, 5.3, -74.0, -34.7) && !(lon < -57.5 && lat < -19.5) -> "BR"
            box(-56.0, 13.0, -82.0, -34.0) -> "CL" // resto da América do Sul: 144,390
            box(7.0, 84.0, -170.0, -50.0) -> "US"
            box(-35.0, 72.0, -25.0, 60.0) -> "DE" // Europa, África e Oriente Médio: 144,800
            else -> null
        }
    }

    /** Primeiro país conhecido da lista (rede celular, posição). */
    fun pickCountry(vararg candidates: String?): String? =
        candidates.firstNotNullOfOrNull { c -> c?.trim()?.uppercase()?.takeIf { it.length == 2 && it.all(Char::isLetter) } }

    fun formatMhz(khz: Int): String = String.format(java.util.Locale.ROOT, "%.3f", khz / 1000.0)

    /** Lê "145.570", "145,57" ou "145570" (kHz); null se fora de 24–1766 MHz (faixa do RTL-SDR). */
    fun parseKhz(text: String): Int? {
        val t = text.trim().replace(',', '.')
        if (t.isEmpty()) return null
        val v = t.toDoubleOrNull() ?: return null
        val khz = if (v < 10_000) (v * 1000).roundToInt() else v.roundToInt()
        return khz.takeIf { it in 24_000..1_766_000 }
    }
}
