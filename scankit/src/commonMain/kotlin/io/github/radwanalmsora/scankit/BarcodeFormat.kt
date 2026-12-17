package io.github.radwanalmsora.scankit

/**
 * Barcode symbologies supported on both Android and iOS.
 *
 * Note: UPC-A symbols are reported as [EAN_13] with a leading zero on both platforms.
 */
enum class BarcodeFormat {
    QR_CODE,
    AZTEC,
    DATA_MATRIX,
    PDF_417,
    CODE_39,
    CODE_93,
    CODE_128,
    EAN_8,
    EAN_13,
    UPC_E,
}
