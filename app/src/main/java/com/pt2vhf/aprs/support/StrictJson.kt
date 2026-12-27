package com.pt2vhf.aprs.support

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * Leitura estrita de JSON (porta de `parse_strict` em `schema.py` do Mesh Analyzer).
 *
 * Analisador próprio e pequeno, porque o `org.json` do Android aceita chaves duplicadas e números de ponto flutuante.
 * Recusa: tamanho acima do limite, BOM, UTF-8 inválido, chave duplicada, aninhamento acima de 6, ponto flutuante,
 * expoente, NaN/Infinity, `null`, inteiros fora da faixa, textos longos, itens demais e caracteres de controle ou
 * invisíveis. Devolve só `Map<String, Any>` (ordem preservada), `List<Any>`, `String`, `Long` e `Boolean`.
 */
object StrictJson {
    const val MAX_DEPTH = 6
    const val MAX_STRING = 512
    const val MAX_KEY = 64
    const val MAX_ITEMS = 64
    const val MAX_INT = 2147483647L

    /** Mesmo conjunto do Mesh Analyzer; substitutos soltos são tratados à parte (pares válidos são aceitos). */
    private fun forbidden(cp: Int): Boolean =
        cp <= 0x1f || cp in 0x7f..0x9f || cp == 0xad || cp == 0x61c || cp in 0x200b..0x200f || cp in 0x2028..0x202f ||
            cp in 0x2060..0x206f || cp == 0xfeff || cp in 0xfff9..0xfffb || cp in 0xd800..0xdfff

    fun hasForbidden(text: String): Boolean {
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            if (forbidden(cp)) return true // inclui substituto solto (codePointAt devolve o próprio substituto)
            i += Character.charCount(cp)
        }
        return false
    }

    private fun fail(): Nothing = throw SupportSecurityException("json")

    fun parse(raw: ByteArray, maxBytes: Int, maxInt: Long = MAX_INT): Map<String, Any> {
        if (raw.size < 2 || raw.size > maxBytes) fail()
        if (raw.size >= 3 && raw[0] == 0xEF.toByte() && raw[1] == 0xBB.toByte() && raw[2] == 0xBF.toByte()) fail()
        val text = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(raw)).toString()
        } catch (e: CharacterCodingException) {
            fail()
        }
        val parser = Parser(text, maxInt)
        parser.skipSpace()
        if (parser.peek() != '{') fail()
        val value = parser.value(0)
        parser.skipSpace()
        if (!parser.atEnd()) fail()
        @Suppress("UNCHECKED_CAST")
        return value as Map<String, Any>
    }

    private class Parser(private val s: String, private val maxInt: Long) {
        private var i = 0

        fun atEnd() = i >= s.length
        fun peek(): Char = if (i < s.length) s[i] else '\u0000'

        fun skipSpace() {
            while (i < s.length && (s[i] == ' ' || s[i] == '\t' || s[i] == '\n' || s[i] == '\r')) i++
        }

        private fun expect(c: Char) {
            if (peek() != c) fail()
            i++
        }

        fun value(depth: Int): Any {
            skipSpace()
            return when (val c = peek()) {
                '{' -> obj(depth + 1)
                '[' -> array(depth + 1)
                '"' -> string(MAX_STRING)
                't' -> literal("true", true)
                'f' -> literal("false", false)
                else -> if (c == '-' || c in '0'..'9') number() else fail() // null, NaN, Infinity e o resto
            }
        }

        private fun literal(word: String, value: Boolean): Boolean {
            if (!s.startsWith(word, i)) fail()
            i += word.length
            return value
        }

        private fun obj(depth: Int): Map<String, Any> {
            if (depth > MAX_DEPTH) fail()
            expect('{')
            val out = LinkedHashMap<String, Any>()
            skipSpace()
            if (peek() == '}') { i++; return out }
            while (true) {
                skipSpace()
                if (peek() != '"') fail()
                val key = string(MAX_KEY)
                if (out.containsKey(key)) fail()
                skipSpace()
                expect(':')
                out[key] = value(depth)
                if (out.size > MAX_ITEMS) fail()
                skipSpace()
                when (peek()) {
                    ',' -> i++
                    '}' -> { i++; return out }
                    else -> fail()
                }
            }
        }

        private fun array(depth: Int): List<Any> {
            if (depth > MAX_DEPTH) fail()
            expect('[')
            val out = ArrayList<Any>()
            skipSpace()
            if (peek() == ']') { i++; return out }
            while (true) {
                out += value(depth)
                if (out.size > MAX_ITEMS) fail()
                skipSpace()
                when (peek()) {
                    ',' -> i++
                    ']' -> { i++; return out }
                    else -> fail()
                }
            }
        }

        /** Só inteiros: `-?(0|[1-9][0-9]*)`, sem fração nem expoente. */
        private fun number(): Long {
            val start = i
            if (peek() == '-') i++
            if (peek() == '0') {
                i++
            } else {
                if (peek() !in '1'..'9') fail()
                while (peek() in '0'..'9') i++
            }
            if (peek() == '.' || peek() == 'e' || peek() == 'E') fail()
            val digits = s.substring(start, i)
            if (digits.length > 20) fail()
            val value = digits.toLongOrNull() ?: fail()
            if (value > maxInt || value < -maxInt) fail()
            return value
        }

        private fun string(limit: Int): String {
            expect('"')
            val out = StringBuilder()
            while (true) {
                if (i >= s.length) fail()
                val c = s[i++]
                when {
                    c == '"' -> break
                    c == '\\' -> {
                        if (i >= s.length) fail()
                        when (val e = s[i++]) {
                            '"' -> out.append('"')
                            '\\' -> out.append('\\')
                            '/' -> out.append('/')
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000c')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                if (i + 4 > s.length) fail()
                                val hex = s.substring(i, i + 4)
                                if (!hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) fail()
                                out.append(hex.toInt(16).toChar())
                                i += 4
                            }
                            else -> fail()
                        }
                    }
                    c.code < 0x20 -> fail()
                    else -> out.append(c)
                }
            }
            val text = out.toString()
            if (text.codePointCount(0, text.length) > limit || hasForbidden(text)) fail()
            return text
        }
    }
}
