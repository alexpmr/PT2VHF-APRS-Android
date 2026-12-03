package com.pt2vhf.aprs.support

import org.junit.Assert.assertEquals
import org.junit.Test

/** Leitura estrita do JSON (porta da classe StrictJson de tests/test_support_core.py). */
class StrictJsonTest {
    private fun reject(raw: ByteArray, why: String = String(raw).take(60)) {
        assertThrowsCode<SupportSecurityException>("json", why) { StrictJson.parse(raw, SupportTrust.MAX_CONFIG_BYTES) }
    }

    private fun reject(text: String) = reject(text.toByteArray())

    @Test fun acceptsPlainObject() {
        assertEquals(mapOf("a" to 1L, "b" to listOf("x"), "c" to true, "d" to mapOf("e" to -5L)),
            StrictJson.parse("""{"a": 1, "b": ["x"], "c": true, "d": {"e": -5}}""".toByteArray(), 100))
        assertEquals(mapOf("s" to "é \"q\" \\ / ✓ 😀"),
            StrictJson.parse("{\"s\": \"\\u00e9 \\\"q\\\" \\\\ \\/ ✓ \\ud83d\\ude00\"}".toByteArray(), 100))
    }

    @Test fun duplicateKeys() {
        reject("""{"a": 1, "a": 2}""")
        reject("""{"m": {"enabled": false, "enabled": true}}""")
        reject("""{"a": 1, "\u0061": 2}""")   // mesma chave escrita com escape
    }

    @Test fun sizeDepthAndShape() {
        reject("[1]")
        reject("\"x\"")
        reject("1")
        reject("")
        reject("{")
        reject("""{"a": 1} {}""")
        reject("""{"a": 1,}""")
        reject("""{'a': 1}""")
        reject("""{a: 1}""")
        reject(ByteArray(SupportTrust.MAX_CONFIG_BYTES + 1) { ' '.code.toByte() })
        reject("{\"a\":".repeat(12) + "1" + "}".repeat(12))
        reject("{\"a\":".repeat(6) + "{}" + "}".repeat(6))                            // profundidade 7
        StrictJson.parse(("{\"a\":".repeat(5) + "{}" + "}".repeat(5)).toByteArray(), 100) // profundidade 6 passa
        reject("[".repeat(50000) + "]".repeat(50000))
    }

    @Test fun encodingAndNumbers() {
        reject(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + """{"a": 1}""".toByteArray()) // BOM
        reject("""{"a": """".toByteArray() + byteArrayOf(0xFF.toByte()) + "\"}".toByteArray())          // UTF-8 inválido
        reject("""{"a": """".toByteArray() + byteArrayOf(0xC0.toByte(), 0xAF.toByte()) + "\"}".toByteArray()) // overlong
        for (n in listOf("1.5", "1e3", "1E3", "-0.0", "NaN", "Infinity", "-Infinity", "99999999999999999999",
                "2147483648", "-2147483648", "01", "+1", "0x10", "null", "undefined", "tru")) {
            reject("""{"a": $n}""")
        }
        assertEquals(mapOf("a" to 2147483647L, "b" to -2147483647L, "c" to 0L),
            StrictJson.parse("""{"a": 2147483647, "b": -2147483647, "c": 0}""".toByteArray(), 100))
    }

    @Test fun nullIsRejectedEverywhere() {
        reject("""{"a": null}""")
        reject("""{"a": [null]}""")
    }

    @Test fun controlAndInvisibleCharacters() {
        for (bad in listOf("\\u0000", "\\u001b", "\\u007f", "\\u0085", "\\u00ad", "\\u061c", "\\u202e", "\\u200b",
                "\\u2028", "\\ufeff", "\\u2066", "\\ufff9", "\\ud800", "\\udc00", "\\ud83dx")) {
            reject("""{"a": "x${bad}y"}""")
            reject("""{"k$bad": 1}""")
        }
        reject("{\"a\": \"x\ty\"}")       // controle literal dentro do texto
        reject("{\"a\": \"x\u202Ey\"}")   // invisível literal (UTF-8)
        reject("""{"a": "\x"}""")         // escape inválido
    }

    @Test fun longStringsAndManyItems() {
        reject("""{"a": "${"x".repeat(StrictJson.MAX_STRING + 1)}"}""")
        StrictJson.parse("""{"a": "${"é".repeat(StrictJson.MAX_STRING)}"}""".toByteArray(), SupportTrust.MAX_CONFIG_BYTES)
        reject("""{"${"k".repeat(StrictJson.MAX_KEY + 1)}": 1}""")
        reject("""{"a": [${(0..StrictJson.MAX_ITEMS).joinToString(",")}]}""")
        reject("{" + (0..StrictJson.MAX_ITEMS).joinToString(",") { "\"k$it\": 1" } + "}")
    }
}
