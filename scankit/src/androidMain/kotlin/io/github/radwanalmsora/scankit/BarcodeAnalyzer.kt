package io.github.radwanalmsora.scankit

import android.annotation.SuppressLint
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/** CameraX analyzer that decodes barcodes with the bundled ML Kit model. */
internal class BarcodeAnalyzer(
    formats: Set<BarcodeFormat>,
    private val onResult: (ScanResult) -> Unit,
) : ImageAnalysis.Analyzer {

    @Volatile
    private var closed = false

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(formats.toMlKitMask())
            .build(),
    )

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (closed || mediaImage == null) {
            imageProxy.close()
            return
        }
        try {
            val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(input)
                .addOnSuccessListener { barcodes ->
                    if (!closed) {
                        for (barcode in barcodes) {
                            barcode.toScanResult()?.let(onResult)
                        }
                    }
                }
                .addOnCompleteListener { imageProxy.close() }
        } catch (e: Exception) {
            Log.w(TAG, "Barcode analysis failed", e)
            imageProxy.close()
        }
    }

    fun close() {
        closed = true
        scanner.close()
    }

    private companion object {
        const val TAG = "ScanKit"
    }
}

private fun Set<BarcodeFormat>.toMlKitMask(): Int {
    var mask = 0
    for (format in this) {
        mask = mask or when (format) {
            BarcodeFormat.QR_CODE -> Barcode.FORMAT_QR_CODE
            BarcodeFormat.AZTEC -> Barcode.FORMAT_AZTEC
            BarcodeFormat.DATA_MATRIX -> Barcode.FORMAT_DATA_MATRIX
            BarcodeFormat.PDF_417 -> Barcode.FORMAT_PDF417
            BarcodeFormat.CODE_39 -> Barcode.FORMAT_CODE_39
            BarcodeFormat.CODE_93 -> Barcode.FORMAT_CODE_93
            BarcodeFormat.CODE_128 -> Barcode.FORMAT_CODE_128
            BarcodeFormat.EAN_8 -> Barcode.FORMAT_EAN_8
            // UPC-A is a subset of EAN-13; iOS reports it as EAN-13, so request it here too.
            BarcodeFormat.EAN_13 -> Barcode.FORMAT_EAN_13 or Barcode.FORMAT_UPC_A
            BarcodeFormat.UPC_E -> Barcode.FORMAT_UPC_E
        }
    }
    return mask
}

private fun Barcode.toScanResult(): ScanResult? {
    val value = rawValue ?: return null
    return when (format) {
        Barcode.FORMAT_QR_CODE -> ScanResult(value, BarcodeFormat.QR_CODE)
        Barcode.FORMAT_AZTEC -> ScanResult(value, BarcodeFormat.AZTEC)
        Barcode.FORMAT_DATA_MATRIX -> ScanResult(value, BarcodeFormat.DATA_MATRIX)
        Barcode.FORMAT_PDF417 -> ScanResult(value, BarcodeFormat.PDF_417)
        Barcode.FORMAT_CODE_39 -> ScanResult(value, BarcodeFormat.CODE_39)
        Barcode.FORMAT_CODE_93 -> ScanResult(value, BarcodeFormat.CODE_93)
        Barcode.FORMAT_CODE_128 -> ScanResult(value, BarcodeFormat.CODE_128)
        Barcode.FORMAT_EAN_8 -> ScanResult(value, BarcodeFormat.EAN_8)
        Barcode.FORMAT_EAN_13 -> ScanResult(value, BarcodeFormat.EAN_13)
        // UPC-A (12 digits) == EAN-13 with a leading zero, which is how iOS reports it.
        Barcode.FORMAT_UPC_A -> ScanResult("0$value", BarcodeFormat.EAN_13)
        Barcode.FORMAT_UPC_E -> ScanResult(value, BarcodeFormat.UPC_E)
        else -> null
    }
}
