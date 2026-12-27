package com.pt2vhf.aprs.support

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.math.BigDecimal

/**
 * Pix estático (porta de tests/test_support_pix.py do Mesh Analyzer v0.7.0). Os vetores com o texto completo foram
 * gerados por mesh_analyzer/support/pix.py (referência) e conferidos caractere a caractere. Os dados de beneficiário
 * são exemplos públicos ou fictícios. Nenhum teste faz pagamento nem acessa a rede.
 */
class PixTest {
    companion object {
        // Exemplo do Manual de Padrões para Iniciação do Pix (Banco Central), sem valor.
        const val BCB_KEY = "123e4567-e12b-12d1-a456-426655440000"
        const val BCB_PAYLOAD = "00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-426655440000" +
            "5204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***63041D3D"

        /** Decodifica o TLV de primeiro nível do BR Code, preservando a ordem. */
        fun fields(payload: String): LinkedHashMap<String, String> {
            val out = LinkedHashMap<String, String>()
            var i = 0
            while (i < payload.length) {
                val tag = payload.substring(i, i + 2)
                val size = payload.substring(i + 2, i + 4).toInt()
                out[tag] = payload.substring(i + 4, i + 4 + size)
                i += 4 + size
            }
            assertEquals(payload.length, i)
            return out
        }
    }

    @Test fun crcReferenceVectors() {
        assertEquals(0x29B1, Pix.crc16("123456789".toByteArray()))      // vetor clássico do CRC16/CCITT-FALSE
        assertEquals(0xFFFF, Pix.crc16(ByteArray(0)))
        assertEquals("1D3D", "%04X".format(Pix.crc16(BCB_PAYLOAD.dropLast(4).toByteArray())))
    }

    @Test fun matchesCentralBankExample() {
        assertEquals(BCB_PAYLOAD, Pix.buildPayload(BCB_KEY, "Fulano de Tal", "BRASILIA"))
    }

    /** Saída da implementação de referência (pix.py, v0.7.0) para os mesmos dados: tem de ser idêntica. */
    @Test fun identicalToReferenceImplementation() {
        val vectors = File("src/test/resources/support/pix_reference_vectors.tsv").readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
        assertTrue("vetores da referência", vectors.size >= 20)
        for (line in vectors) {
            val c = line.split('\t')
            val value = if (c[3] == "-") null else BigDecimal(c[3])
            assertEquals(line, c[5], Pix.buildPayload(c[0], c[1], c[2], value, c[4]))
        }
    }

    @Test fun fieldsWithAmount() {
        val payload = Pix.buildPayload(BCB_KEY, "Fulano de Tal", "BRASILIA", BigDecimal("25.00"))
        val got = fields(payload)
        assertEquals("01", got["00"])
        assertEquals(mapOf("00" to "br.gov.bcb.pix", "01" to BCB_KEY), fields(got.getValue("26")))
        assertEquals(listOf("0000", "986", "25.00", "BR"), listOf(got["52"], got["53"], got["54"], got["58"]))
        assertEquals(listOf("Fulano de Tal", "BRASILIA"), listOf(got["59"], got["60"]))
        assertEquals(mapOf("05" to "***"), fields(got.getValue("62")))
        assertEquals(listOf("00", "26", "52", "53", "54", "58", "59", "60", "62", "63"), got.keys.toList())
        assertEquals("%04X".format(Pix.crc16(payload.dropLast(4).toByteArray())), got["63"])
    }

    @Test fun amountFormattingNeverUsesFloats() {
        for ((amount, text) in listOf(BigDecimal("10") to "10.00", BigDecimal("0.01") to "0.01",
                BigDecimal("1234.5") to "1234.50", BigDecimal("100000.00") to "100000.00")) {
            assertEquals(text, fields(Pix.buildPayload(BCB_KEY, "A", "B", amount))["54"])
        }
        for (bad in listOf(BigDecimal("0"), BigDecimal("-1"), BigDecimal("100000.01"))) {
            assertThrowsCode<IllegalArgumentException>(null, bad.toString()) { Pix.buildPayload(BCB_KEY, "A", "B", bad) }
        }
        val source = File("src/main/java/com/pt2vhf/aprs/support/Pix.kt").readText()
        for (word in listOf("Double", "Float", "toDouble", "toFloat")) assertFalse(word, source.contains(word))
    }

    @Test fun crcIsAlwaysFourUppercaseHexDigits() {
        for (cents in 1..399) {
            val payload = Pix.buildPayload(BCB_KEY, "A", "B", BigDecimal(cents).movePointLeft(2))
            assertTrue(payload, Regex("6304[0-9A-F]{4}").matches(payload.takeLast(8)))
        }
    }

    @Test fun longestFieldsFit() {
        val key = "a".repeat(64) + "@exemplo.com"                                   // 76 caracteres
        val got = fields(Pix.buildPayload(key, "N".repeat(25), "C".repeat(15), BigDecimal("99999.99"), "A".repeat(25)))
        assertEquals(key, fields(got.getValue("26"))["01"])
        assertEquals("A".repeat(25), fields(got.getValue("62"))["05"])
    }

    @Test fun rejectsBadBeneficiaryData() {
        for ((name, city) in listOf("" to "BRASILIA", "N".repeat(26) to "BRASILIA", "João" to "BRASILIA", "A" to "",
                "A" to "C".repeat(16), "A  B" to "X", " A" to "X", "A " to "X", "A\nB" to "X", "A6304FFFF" to "X‮")) {
            assertThrowsCode<IllegalArgumentException>(null, "$name/$city") { Pix.buildPayload(BCB_KEY, name, city) }
        }
        for (txid in listOf("", "com espaço", "A".repeat(26), "**", "abc-1")) {
            assertThrowsCode<IllegalArgumentException>(null, txid) { Pix.buildPayload(BCB_KEY, "A", "B", null, txid) }
        }
    }

    @Test fun validKeys() {
        for ((key, kind) in listOf(BCB_KEY to "evp", "52998224725" to "cpf", "11222333000181" to "cnpj",
                "+5511999999999" to "phone", "fulano.de-tal+pix@exemplo.com.br" to "email")) {
            assertEquals(key, kind, Pix.keyType(key))
        }
    }

    @Test fun invalidKeys() {
        for (key in listOf("", "52998224724", "11111111111", "11222333000180", "00000000000000", "5511999999999",
                "+55119", "+0511999999999", "Fulano@Exemplo.com", "fulano@exemplo", "fulano exemplo.com",
                "123E4567-E12B-12D1-A456-426655440000", "123e4567e12b12d1a456426655440000", "a".repeat(78),
                "x@" + "a".repeat(80) + ".com", "fulano@exemplo.com\n", "１１２２２３３３０００１８１", "٥٢٩٩٨٢٢٤٧٢٥")) {
            assertThrowsCode<IllegalArgumentException>(null, key) { Pix.keyType(key) }
        }
    }

    @Test fun typedAmounts() {
        val low = BigDecimal("1.00")
        val high = BigDecimal("5000.00")
        for ((text, value) in listOf("10" to "10.00", "25,5" to "25.50", "25.50" to "25.50", "5000" to "5000.00",
                "1" to "1.00", "0010,00" to "10.00")) {
            assertEquals(value, Pix.formatAmount(Pix.parseAmount(text, low, high)))
        }
        for (text in listOf("", " ", "0", "0,99", "5000,01", "-10", "+10", "1e3", "10.001", "1.000,00", "R$ 10", "10 ",
                "dez", "١٠", "99999999", "0x10", "NaN", "Infinity", "１０")) {
            assertThrowsCode<IllegalArgumentException>(null, text) { Pix.parseAmount(text, low, high) }
        }
    }

    @Test fun defaultRangeForCustomAmounts() {
        assertEquals(BigDecimal("1.00"), Pix.parseAmount("1"))
        assertEquals(BigDecimal("10000.00"), Pix.parseAmount("10000"))
        for (text in listOf("0,99", "10000,01")) assertThrowsCode<IllegalArgumentException>(null, text) { Pix.parseAmount(text) }
    }

    @Test fun suggestedAmountsFromConfiguration() {
        assertEquals(BigDecimal("25.00"), Pix.suggestedAmount(25L))
        assertEquals("100.00", Pix.formatAmount(Pix.suggestedAmount(100L)))
        for (value in listOf<Any?>(0L, -5L, 10001L, 25.0, "25", true, null, BigDecimal("25"), 25)) {
            assertThrowsCode<IllegalArgumentException>(null, value.toString()) { Pix.suggestedAmount(value) }
        }
    }

    private val finder = listOf("1111111", "1000001", "1011101", "1011101", "1011101", "1000001", "1111111")

    @Test fun qrMatrixShapeAndFinderPatterns() {
        val rows = Pix.qrRows(Pix.buildPayload(BCB_KEY, "Fulano de Tal", "BRASILIA", BigDecimal("50.00")))
        val size = rows.size
        assertTrue(size in 21..177 && (size - 17) % 4 == 0)
        assertTrue(rows.all { it.length == size && it.all { c -> c == '0' || c == '1' } })
        assertEquals(finder, rows.take(7).map { it.take(7) })
        assertEquals(finder, rows.take(7).map { it.takeLast(7) })
        assertEquals(finder, rows.takeLast(7).map { it.take(7) })
    }

    @Test fun qrDecodesBackToTheSamePayload() {
        val payload = Pix.buildPayload(BCB_KEY, "Fulano de Tal", "BRASILIA", BigDecimal("50.00"))
        assertEquals(payload, QrDecode.decode(Pix.qrRows(payload)))
        assertEquals(BCB_PAYLOAD, QrDecode.decode(Pix.qrRows(BCB_PAYLOAD)))
    }

    @Test fun differentPayloadsGiveDifferentCodes() {
        val first = Pix.qrRows(Pix.buildPayload(BCB_KEY, "A", "B", BigDecimal("10.00")))
        val second = Pix.qrRows(Pix.buildPayload(BCB_KEY, "A", "B", BigDecimal("25.00")))
        assertNotEquals(first, second)
        assertEquals(first, Pix.qrRows(Pix.buildPayload(BCB_KEY, "A", "B", BigDecimal("10.00"))))
    }

    @Test fun qrRejectsUnexpectedContent() {
        for (payload in listOf("", "ação", "x".repeat(513))) {
            assertThrowsCode<IllegalArgumentException>(null, payload.take(10)) { Pix.qrRows(payload) }
        }
    }
}
