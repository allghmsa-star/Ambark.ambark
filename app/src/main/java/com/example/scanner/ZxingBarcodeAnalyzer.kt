package com.example.scanner

import android.graphics.ImageFormat
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.HybridBinarizer
import java.util.EnumMap

data class DecodedBarcode(
    val rawText: String,
    val formatName: String
)

class YuvBarcodeDecoder {

    private val reader = MultiFormatReader().apply {
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java)
        hints[DecodeHintType.POSSIBLE_FORMATS] = listOf(
            BarcodeFormat.CODE_128,
            BarcodeFormat.CODE_39,
            BarcodeFormat.CODE_93,
            BarcodeFormat.EAN_13,
            BarcodeFormat.EAN_8,
            BarcodeFormat.UPC_A,
            BarcodeFormat.UPC_E,
            BarcodeFormat.ITF,
            BarcodeFormat.CODABAR,
            BarcodeFormat.QR_CODE,
            BarcodeFormat.DATA_MATRIX,
            BarcodeFormat.AZTEC,
            BarcodeFormat.PDF_417
        )
        hints[DecodeHintType.TRY_HARDER] = true
        setHints(hints)
    }

    fun decode(yPlane: ByteArray, width: Int, height: Int): DecodedBarcode? {
        if (width <= 0 || height <= 0 || yPlane.size < width * height) return null

        val horizontalResult = decodeLuminance(yPlane, width, height)
        if (horizontalResult != null) {
            return DecodedBarcode(
                rawText = horizontalResult.text,
                formatName = horizontalResult.barcodeFormat.name
            )
        }

        // Fallback: rotate 90 degrees clockwise to catch vertically held 1D barcodes
        val rotated = rotate90Clockwise(yPlane, width, height)
        val verticalResult = decodeLuminance(rotated, height, width)
        if (verticalResult != null) {
            return DecodedBarcode(
                rawText = verticalResult.text,
                formatName = verticalResult.barcodeFormat.name
            )
        }

        return null
    }

    private fun decodeLuminance(data: ByteArray, width: Int, height: Int): Result? {
        val source = PlanarYUVLuminanceSource(
            data,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        return try {
            reader.decodeWithState(bitmap)
        } catch (_: NotFoundException) {
            null
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }

    private fun rotate90Clockwise(src: ByteArray, width: Int, height: Int): ByteArray {
        val dst = ByteArray(width * height)
        for (y in 0 until height) {
            val rowOffset = y * width
            val targetCol = height - 1 - y
            for (x in 0 until width) {
                dst[x * height + targetCol] = src[rowOffset + x]
            }
        }
        return dst
    }
}

class ZxingBarcodeAnalyzer(
    private val isScanningEnabled: () -> Boolean,
    private val onBarcodeDecoded: (DecodedBarcode) -> Unit,
    private val dedupWindowMs: Long = 2000L
) : ImageAnalysis.Analyzer {

    private val decoder = YuvBarcodeDecoder()
    @Volatile
    private var lastDecodedText: String? = null
    @Volatile
    private var lastDecodedTimeMs: Long = 0L

    fun resetDeduplication() {
        lastDecodedText = null
        lastDecodedTimeMs = 0L
    }

    override fun analyze(imageProxy: ImageProxy) {
        try {
            if (!isScanningEnabled()) return
            if (imageProxy.format != ImageFormat.YUV_420_888 &&
                imageProxy.format != ImageFormat.YUV_422_888 &&
                imageProxy.format != ImageFormat.YUV_444_888
            ) {
                return
            }

            val yPlane = extractContiguousYPlane(imageProxy) ?: return
            val decoded = decoder.decode(yPlane, imageProxy.width, imageProxy.height) ?: return

            val now = System.currentTimeMillis()
            val isDuplicate = decoded.rawText == lastDecodedText &&
                (now - lastDecodedTimeMs) < dedupWindowMs

            if (!isDuplicate) {
                lastDecodedText = decoded.rawText
                lastDecodedTimeMs = now
                onBarcodeDecoded(decoded)
            }
        } finally {
            imageProxy.close()
        }
    }

    private fun extractContiguousYPlane(imageProxy: ImageProxy): ByteArray? {
        val plane = imageProxy.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val width = imageProxy.width
        val height = imageProxy.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride

        buffer.rewind()
        if (pixelStride == 1 && rowStride == width) {
            val bytes = ByteArray(width * height)
            buffer.get(bytes)
            return bytes
        }

        val bytes = ByteArray(width * height)
        val rowBuffer = ByteArray(rowStride)
        for (row in 0 until height) {
            val remaining = buffer.remaining()
            if (remaining <= 0) break
            val bytesToRead = minOf(rowStride, remaining)
            buffer.get(rowBuffer, 0, bytesToRead)
            if (pixelStride == 1) {
                System.arraycopy(rowBuffer, 0, bytes, row * width, minOf(width, bytesToRead))
            } else {
                for (col in 0 until width) {
                    val srcIdx = col * pixelStride
                    if (srcIdx < bytesToRead) {
                        bytes[row * width + col] = rowBuffer[srcIdx]
                    }
                }
            }
        }
        return bytes
    }
}
