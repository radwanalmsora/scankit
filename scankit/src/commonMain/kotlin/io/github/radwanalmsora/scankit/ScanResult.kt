package io.github.radwanalmsora.scankit

/**
 * A single decoded barcode.
 *
 * @property text the decoded text content.
 * @property format the symbology of the barcode.
 */
data class ScanResult(
    val text: String,
    val format: BarcodeFormat,
)
