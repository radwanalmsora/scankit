package io.github.radwanalmsora.scankit

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Shows a live camera preview and continuously scans it for barcodes.
 *
 * The camera permission must already be granted when this composable enters the composition
 * (see [rememberCameraPermissionState]); otherwise nothing is started.
 *
 * @param onResult called on the main thread for every newly detected barcode. The same barcode
 * that stays in view is reported only once.
 * @param modifier layout modifier for the preview.
 * @param formats the symbologies to look for. Must not be empty.
 * @param facing which camera to use.
 * @param torchEnabled turns the flashlight on or off when the device has one.
 */
@Composable
expect fun CameraScanner(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier = Modifier,
    formats: Set<BarcodeFormat> = setOf(BarcodeFormat.QR_CODE),
    facing: CameraFacing = CameraFacing.BACK,
    torchEnabled: Boolean = false,
)
