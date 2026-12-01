package com.example

import com.example.domain.BarcodeClassification
import com.example.domain.BarcodePayloadAnalyzer
import com.example.scanner.YuvBarcodeDecoder
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeAnalyzerAndPayloadTest {

    @Test
    fun `numeric barcode payload is classified as NumericCandidate preserving leading zeros`() {
        val result = BarcodePayloadAnalyzer.analyze("0004567890123", "CODE_128")
        assertTrue(result is BarcodeClassification.NumericCandidate)
        assertEquals("0004567890123", result.rawText)
        assertEquals("CODE_128", result.formatName)
    }

    @Test
    fun `mixed alphanumeric or symbol payload is NOT guessed as card digits`() {
        listOf(
            "CARD-00123456",
            "https://libyana.ly/123456",
            "*120*123456#",
            "1234 5678 9012",
            "ABC"
        ).forEach { raw ->
            val result = BarcodePayloadAnalyzer.analyze(raw, "QR_CODE")
            assertTrue("Expected NonNumericRawData for $raw", result is BarcodeClassification.NonNumericRawData)
            assertEquals(raw, result.rawText)
        }
    }

    @Test
    fun `YuvBarcodeDecoder decodes generated CODE_128 barcode horizontally and rotated`() {
        val payload = "00123456789012"
        val width = 360
        val height = 140
        val matrix = MultiFormatWriter().encode(payload, BarcodeFormat.CODE_128, width, height)

        val yPlane = ByteArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                yPlane[y * width + x] = if (matrix.get(x, y)) 0x10.toByte() else 0xF0.toByte()
            }
        }

        val decoder = YuvBarcodeDecoder()
        val horizontal = decoder.decode(yPlane, width, height)
        assertNotNull(horizontal)
        assertEquals(payload, horizontal?.rawText)
        assertEquals("CODE_128", horizontal?.formatName)

        // Rotate 90 degrees clockwise to test vertical orientation fallback
        val rotated = ByteArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                rotated[x * height + (height - 1 - y)] = yPlane[y * width + x]
            }
        }
        val vertical = decoder.decode(rotated, height, width)
        assertNotNull(vertical)
        assertEquals(payload, vertical?.rawText)
    }

    @Test
    fun `YuvBarcodeDecoder decodes generated QR_CODE with non-numeric payload as-is`() {
        val payload = "LIBYANA-TEST-9988"
        val size = 240
        val matrix = MultiFormatWriter().encode(payload, BarcodeFormat.QR_CODE, size, size)

        val yPlane = ByteArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                yPlane[y * size + x] = if (matrix.get(x, y)) 0x10.toByte() else 0xF0.toByte()
            }
        }

        val decoded = YuvBarcodeDecoder().decode(yPlane, size, size)
        assertNotNull(decoded)
        assertEquals(payload, decoded?.rawText)
        assertEquals("QR_CODE", decoded?.formatName)

        val classified = BarcodePayloadAnalyzer.analyze(decoded!!.rawText, decoded.formatName)
        assertTrue(classified is BarcodeClassification.NonNumericRawData)
    }
}
