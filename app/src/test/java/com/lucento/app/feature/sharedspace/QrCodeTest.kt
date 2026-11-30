package com.lucento.app.feature.sharedspace

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.lucento.app.domain.JoinLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** The Owner's QR code (docs/shared/JOIN_CODES.md) is drawn from ZXing's matrix; a reader must get the link back exactly. */
class QrCodeTest {

    @Test
    fun `the drawn code reads back as the join link`() {
        val url = JoinLink.url("AbCdEfGhIjKlMnOpQrSt-_")
        val encoded = encodeQr(url)
        assertNotNull(encoded)
        val matrix = encoded!!
        // Draw it the way QrCode does: dark modules on white, with the four-module quiet zone, several pixels a module.
        val scale = 6
        val quiet = 4
        val side = (matrix.width + quiet * 2) * scale
        val pixels = IntArray(side * side) { WHITE }
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (!matrix[x, y]) continue
            for (dy in 0 until scale) for (dx in 0 until scale) {
                pixels[((y + quiet) * scale + dy) * side + (x + quiet) * scale + dx] = DARK
            }
        }
        val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(side, side, pixels)))
        val read = QRCodeReader().decode(bitmap, mapOf(DecodeHintType.PURE_BARCODE to false))
        assertEquals(url, read.text)
        assertEquals(url, JoinLink.url(JoinLink.codeFrom(read.text)!!))
    }

    @Test
    fun `the link stays a small code that phone cameras read easily`() {
        val matrix = encodeQr(JoinLink.url("AbCdEfGhIjKlMnOpQrStUv"))!!
        // 58 characters at medium error correction: version 4 (33 modules) or 5 (37), never a dense code.
        assert(matrix.width <= 37) { "QR is ${matrix.width} modules wide" }
    }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val DARK = 0xFF111111.toInt()
    }
}
