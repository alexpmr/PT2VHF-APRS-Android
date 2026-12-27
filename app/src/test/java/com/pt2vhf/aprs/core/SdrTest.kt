package com.pt2vhf.aprs.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class SdrTest {
    private val tnc2 = "PT2VHF-9>APZVHF,WIDE1-1,WIDE2-1:=1547.50S/04752.30W>PT2VHF APRS www.PT2VHF.com"

    /**
     * Gera I/Q de 8 bits como o rtl_tcp entregaria: AFSK 1200 em FM (desvio [deviationHz]) a [carrierHz] do
     * centro sintonizado, com ruído e, opcionalmente, uma portadora forte em outro canal.
     */
    private fun iq(audio: ShortArray, carrierHz: Double, deviationHz: Double = 3_000.0, noise: Double = 0.05,
                   interfererHz: Double? = null, seed: Long = 1): ByteArray {
        val fs = FmAudioReceiver.SAMPLE_RATE.toDouble()
        val up = FmAudioReceiver.DECIMATION
        val pad = FmAudioReceiver.SAMPLE_RATE / 10 // 100 ms de portadora antes e depois
        val total = audio.size * up + 2 * pad
        val out = ByteArray(total * 2)
        val rnd = Random(seed)
        var phase = 0.0
        var intPhase = 0.0
        for (n in 0 until total) {
            val a = (n - pad).let { k ->
                if (k < 0 || k >= audio.size * up) 0.0 else {
                    val j = k / up; val frac = (k % up).toDouble() / up
                    val s0 = audio[j] / 32767.0
                    val s1 = if (j + 1 < audio.size) audio[j + 1] / 32767.0 else s0
                    s0 + (s1 - s0) * frac
                }
            }
            phase += 2 * PI * (carrierHz + deviationHz * a) / fs
            if (phase > PI) phase -= 2 * PI
            var i = 0.5 * cos(phase) + noise * rnd.nextGaussian()
            var q = 0.5 * sin(phase) + noise * rnd.nextGaussian()
            if (interfererHz != null) {
                intPhase += 2 * PI * interfererHz / fs
                if (intPhase > PI) intPhase -= 2 * PI
                i += 0.4 * cos(intPhase); q += 0.4 * sin(intPhase)
            }
            out[2 * n] = (127.5 + 127.5 * i).roundToInt().coerceIn(0, 255).toByte()
            out[2 * n + 1] = (127.5 + 127.5 * q).roundToInt().coerceIn(0, 255).toByte()
        }
        return out
    }

    private fun decode(iq: ByteArray, chunk: Int = 16_383): List<String> {
        val rx = FmAudioReceiver()
        val demod = AfskDemodulator(FmAudioReceiver.AUDIO_RATE, true)
        val frames = mutableListOf<String>()
        var k = 0
        while (k < iq.size) {
            val n = minOf(chunk, iq.size - k)
            val audio = rx.feed(iq.copyOfRange(k, k + n))
            demod.feed(audio, audio.size).forEach { frames += Ax25.toTnc2(it) }
            k += n
        }
        return frames
    }

    private fun afsk(): ShortArray = AfskModulator(FmAudioReceiver.AUDIO_RATE).modulate(Ax25.fromTnc2(tnc2), 200, 0, 30, 0.8)

    @Test
    fun decodesAprsFromIqAtTheTunedOffset() {
        val frames = decode(iq(afsk(), FmAudioReceiver.OFFSET_HZ.toDouble()))
        assertEquals(listOf(tnc2), frames)
    }

    @Test
    fun toleratesCrystalErrorNoiseAndAdjacentCarrier() {
        // +1,5 kHz de erro do cristal (~10 ppm em 144 MHz), ruído maior e portadora forte a 25 kHz.
        val carrier = FmAudioReceiver.OFFSET_HZ + 1_500.0
        val frames = decode(iq(afsk(), carrier, noise = 0.12, interfererHz = FmAudioReceiver.OFFSET_HZ + 25_000.0), chunk = 4_097)
        assertEquals(listOf(tnc2), frames)
    }

    @Test
    fun ignoresOtherChannels() {
        // Pacote em outro canal, a 50 kHz da frequência sintonizada: não deve sair nada.
        val frames = decode(iq(afsk(), FmAudioReceiver.OFFSET_HZ + 50_000.0))
        assertTrue(frames.isEmpty())
    }

    @Test
    fun rtlTcpCommandsAreBigEndian() {
        assertArrayEquals(byteArrayOf(0x01, 0x08, 0xA9.toByte(), 0x6A, 0x50),
            RtlTcp.command(RtlTcp.SET_FREQUENCY, 0x08A96A50))
        val setup = RtlTcp.setup(145_570_000, 0, -3)
        assertArrayEquals(RtlTcp.command(RtlTcp.SET_SAMPLE_RATE, 960_000), setup[0])
        assertArrayEquals(byteArrayOf(0x05, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFD.toByte()), setup[1])
        assertArrayEquals(RtlTcp.command(RtlTcp.SET_FREQUENCY, 145_330_000), setup[2])
        assertArrayEquals(RtlTcp.command(RtlTcp.SET_GAIN_MODE, 0), setup[3])
        val manual = RtlTcp.setup(144_800_000, 296, 0)
        assertArrayEquals(RtlTcp.command(RtlTcp.SET_GAIN, 296), manual.last())
    }

    @Test
    fun parsesServerHeader() {
        val h = byteArrayOf('R'.code.toByte(), 'T'.code.toByte(), 'L'.code.toByte(), '0'.code.toByte(), 0, 0, 0, 5, 0, 0, 0, 29)
        assertEquals(5, RtlTcp.tunerType(h))
        assertEquals("R820T", RtlTcp.tunerName(5))
        assertNull(RtlTcp.tunerType(ByteArray(12)))
    }

    @Test
    fun defaultFrequencyByCountry() {
        assertEquals(145_570, AprsRegionFrequency.forCountry("BR"))
        assertEquals(144_390, AprsRegionFrequency.forCountry("us"))
        assertEquals(144_800, AprsRegionFrequency.forCountry("DE"))
        assertEquals(144_930, AprsRegionFrequency.forCountry("AR"))
        assertEquals(145_175, AprsRegionFrequency.forCountry("AU"))
        assertEquals(144_660, AprsRegionFrequency.forCountry("JP"))
        assertEquals(144_800, AprsRegionFrequency.forCountry(null))
        assertEquals("BR", AprsRegionFrequency.pickCountry("", null, "br", "US"))
    }

    @Test
    fun countryFromPositionWithoutInternet() {
        assertEquals("BR", AprsRegionFrequency.countryAt(-15.8, -47.9))  // Brasília
        assertEquals("BR", AprsRegionFrequency.countryAt(-23.55, -46.63)) // São Paulo
        assertEquals("BR", AprsRegionFrequency.countryAt(-3.1, -60.0))   // Manaus
        assertEquals("BR", AprsRegionFrequency.countryAt(-30.03, -51.2)) // Porto Alegre
        assertEquals("AR", AprsRegionFrequency.countryAt(-34.6, -58.4))  // Buenos Aires
        assertEquals("UY", AprsRegionFrequency.countryAt(-34.9, -56.2))  // Montevidéu
        assertEquals("CL", AprsRegionFrequency.countryAt(-33.45, -70.65)) // Santiago
        assertEquals("US", AprsRegionFrequency.countryAt(40.7, -74.0))
        assertEquals("DE", AprsRegionFrequency.countryAt(48.2, 16.4))    // Viena: 144,800
        assertEquals("AU", AprsRegionFrequency.countryAt(-33.9, 151.2))
        assertEquals("NZ", AprsRegionFrequency.countryAt(-41.3, 174.8))
        assertEquals("JP", AprsRegionFrequency.countryAt(35.7, 139.7))
        assertNull(AprsRegionFrequency.countryAt(null, null))
        // Rede celular vem antes da posição; o indicativo não entra.
        assertEquals("PT", AprsRegionFrequency.pickCountry("pt", "BR"))
        assertEquals(144_800, AprsRegionFrequency.forCountry(AprsRegionFrequency.pickCountry("", null, "DE")))
    }

    @Test
    fun parsesFrequencyText() {
        assertEquals(145_570, AprsRegionFrequency.parseKhz("145.570"))
        assertEquals(144_390, AprsRegionFrequency.parseKhz("144,39"))
        assertEquals(144_800, AprsRegionFrequency.parseKhz("144800"))
        assertNull(AprsRegionFrequency.parseKhz("abc"))
        assertNull(AprsRegionFrequency.parseKhz("5"))
        assertEquals("145.570", AprsRegionFrequency.formatMhz(145_570))
    }
}
