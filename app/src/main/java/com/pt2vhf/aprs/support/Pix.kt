package com.pt2vhf.aprs.support

import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pix estático: BR Code (Copia e Cola) e QR Code gerados no aparelho (porta de `pix.py` do Mesh Analyzer).
 *
 * Segue o Manual de Padrões para Iniciação do Pix (BR Code, EMV MPM): campos TLV e CRC16/CCITT-FALSE (polinômio
 * 0x1021, valor inicial 0xFFFF) sobre todo o texto, incluindo `6304`. Valores só em [BigDecimal], com o mesmo
 * arredondamento da referência (meio para o par). O QR é montado pelo ZXing, sem serviço externo. Este arquivo não
 * fala com a rede nem registra nada em log. Quem confere o beneficiário e confirma o pagamento é o usuário, no
 * aplicativo do banco: o app não tem como saber se um Pix foi feito.
 */
object Pix {
    private const val GUI = "br.gov.bcb.pix"
    private val MIN_AMOUNT = BigDecimal("0.01")
    private val MAX_AMOUNT = BigDecimal("100000.00")
    const val MAX_PRESETS = 8
    const val CURRENCY = "BRL"

    /** Faixa aceita para "outro valor" e para os valores sugeridos pela configuração. */
    val CUSTOM_MIN = BigDecimal("1.00")
    val CUSTOM_MAX = BigDecimal("10000.00")

    private val EVP = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    private val PHONE = Regex("\\+[1-9][0-9]{9,13}")
    private val EMAIL = Regex("[a-z0-9._+-]{1,64}@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+")
    private val TEXT = Regex("[A-Za-z0-9](?:[A-Za-z0-9.-]| (?! ))*")
    private val TXID = Regex("\\*\\*\\*|[A-Za-z0-9]{1,25}")
    private val TYPED = Regex("[0-9]{1,7}(?:[.,][0-9]{1,2})?")

    /** CRC16/CCITT-FALSE. */
    fun crc16(data: ByteArray): Int {
        var crc = 0xFFFF
        for (byte in data) {
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) { crc = if (crc and 0x8000 != 0) ((crc shl 1) xor 0x1021) and 0xFFFF else (crc shl 1) and 0xFFFF }
        }
        return crc
    }

    private fun isAsciiDigits(text: String) = text.isNotEmpty() && text.all { it in '0'..'9' }

    private fun cpf(d: String): Boolean {
        if (d.toSet().size == 1) return false
        for (size in intArrayOf(9, 10)) {
            val check = (0 until size).sumOf { (d[it] - '0') * (size + 1 - it) } * 10 % 11 % 10
            if (check != d[size] - '0') return false
        }
        return true
    }

    private fun cnpj(d: String): Boolean {
        if (d.toSet().size == 1) return false
        for (size in intArrayOf(12, 13)) {
            val rest = (0 until size).sumOf { i -> (d[i] - '0') * (if (i < size - 8) size - 7 - i else size + 1 - i) } % 11
            if ((if (rest < 2) 0 else 11 - rest) != d[size] - '0') return false
        }
        return true
    }

    /** Tipo da chave Pix: cpf, cnpj, phone, email ou evp. IllegalArgumentException se não for uma chave válida. */
    fun keyType(key: String): String {
        require(key.length in 1..77) { "Chave Pix inválida" }
        if (EVP.matches(key)) return "evp"
        if (PHONE.matches(key)) return "phone"
        if (isAsciiDigits(key)) {
            if (key.length == 11 && cpf(key)) return "cpf"
            if (key.length == 14 && cnpj(key)) return "cnpj"
            throw IllegalArgumentException("Chave Pix inválida")
        }
        if (EMAIL.matches(key)) return "email"
        throw IllegalArgumentException("Chave Pix inválida")
    }

    /** Nome ou cidade do beneficiário: ASCII simples, sem acentos, até [limit] caracteres. */
    fun merchantText(value: String, limit: Int): String {
        require(value.length in 1..limit && TEXT.matches(value) && !value.endsWith(" ")) { "Texto do beneficiário inválido" }
        return value
    }

    private fun txid(value: String): String {
        require(TXID.matches(value)) { "Identificador da transação inválido" }
        return value
    }

    private fun quantize(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_EVEN)

    /** Valor sugerido da configuração assinada: reais inteiros (10, 25, 50...), sem ponto flutuante. */
    fun suggestedAmount(value: Any?): BigDecimal {
        require(value is Long) { "Valor sugerido inválido" }
        val amount = BigDecimal.valueOf(value)
        require(amount >= CUSTOM_MIN && amount <= CUSTOM_MAX) { "Valor sugerido inválido" }
        return quantize(amount)
    }

    /** Valor digitado pelo usuário ("25", "25,5" ou "25.50"), dentro da faixa permitida. */
    fun parseAmount(text: String, minimum: BigDecimal = CUSTOM_MIN, maximum: BigDecimal = CUSTOM_MAX): BigDecimal {
        require(TYPED.matches(text)) { "Valor inválido." }
        val value = quantize(BigDecimal(text.replace(',', '.')))
        require(value >= minimum && value <= maximum) { "Valor fora da faixa permitida." }
        return value
    }

    fun formatAmount(value: BigDecimal): String = quantize(value).toPlainString()

    private fun tlv(tag: String, value: String): String {
        require(value.length in 1..99 && value.all { it.code < 128 }) { "Campo do BR Code fora do tamanho permitido" }
        return tag + "%02d".format(value.length) + value
    }

    /** Texto do Pix Copia e Cola (BR Code estático). [amount] null deixa o valor em aberto. */
    fun buildPayload(key: String, merchantName: String, merchantCity: String, amount: BigDecimal? = null,
                     transactionId: String = "***"): String {
        keyType(key)
        val parts = StringBuilder()
            .append(tlv("00", "01"))                                   // versão do payload
            .append(tlv("26", tlv("00", GUI) + tlv("01", key)))        // conta: arranjo Pix + chave
            .append(tlv("52", "0000"))                                 // categoria do recebedor (não informada)
            .append(tlv("53", "986"))                                  // moeda: real
        if (amount != null) {
            require(amount >= MIN_AMOUNT && amount <= MAX_AMOUNT) { "Valor inválido." }
            parts.append(tlv("54", formatAmount(amount)))
        }
        parts.append(tlv("58", "BR"))
            .append(tlv("59", merchantText(merchantName, 25)))
            .append(tlv("60", merchantText(merchantCity, 15)))
            .append(tlv("62", tlv("05", txid(transactionId))))
            .append("6304")
        val body = parts.toString()
        return body + "%04X".format(crc16(body.toByteArray(Charsets.US_ASCII)))
    }

    /** Matriz do QR Code (correção M): uma string de "0"/"1" por linha (1 = módulo escuro), sem margem. */
    fun qrRows(payload: String): List<String> {
        require(payload.length in 1..512 && payload.all { it.code in 32..126 }) { "Conteúdo inválido para o QR Code" }
        val matrix = Encoder.encode(payload, ErrorCorrectionLevel.M, mapOf(EncodeHintType.CHARACTER_SET to "ISO-8859-1")).matrix
        return (0 until matrix.height).map { y -> buildString { for (x in 0 until matrix.width) append(if (matrix[x, y].toInt() == 1) '1' else '0') } }
    }
}
