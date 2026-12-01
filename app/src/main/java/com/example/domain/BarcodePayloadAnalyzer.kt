package com.example.domain

sealed interface BarcodeClassification {
    val rawText: String
    val formatName: String

    data class NumericCandidate(
        override val rawText: String,
        override val formatName: String
    ) : BarcodeClassification

    data class NonNumericRawData(
        override val rawText: String,
        override val formatName: String
    ) : BarcodeClassification
}

object BarcodePayloadAnalyzer {

    /**
     * Classifies decoded barcode text strictly without guessing or extracting digits
     * from mixed/unknown payloads, and without stripping leading zeros.
     */
    fun analyze(rawText: String, formatName: String): BarcodeClassification {
        return if (rawText.isNotEmpty() && rawText.all { it in '0'..'9' }) {
            BarcodeClassification.NumericCandidate(
                rawText = rawText,
                formatName = formatName
            )
        } else {
            BarcodeClassification.NonNumericRawData(
                rawText = rawText,
                formatName = formatName
            )
        }
    }
}
