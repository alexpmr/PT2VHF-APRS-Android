package com.pt2vhf.aprs.support

import com.google.zxing.BinaryBitmap
import com.google.zxing.LuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader

/** Só para testes: lê de volta a matriz gerada (com margem e escala), como faria a câmera do banco. */
object QrDecode {
    fun decode(rows: List<String>, scale: Int = 4, margin: Int = 4): String {
        val size = rows.size
        val side = (size + 2 * margin) * scale
        val pixels = ByteArray(side * side) { 0xFF.toByte() }
        for (y in 0 until side) for (x in 0 until side) {
            val r = y / scale - margin
            val c = x / scale - margin
            if (r in 0 until size && c in 0 until size && rows[r][c] == '1') pixels[y * side + x] = 0
        }
        val source = object : LuminanceSource(side, side) {
            override fun getRow(y: Int, row: ByteArray?): ByteArray = pixels.copyOfRange(y * side, (y + 1) * side)
            override fun getMatrix(): ByteArray = pixels
        }
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
    }
}
