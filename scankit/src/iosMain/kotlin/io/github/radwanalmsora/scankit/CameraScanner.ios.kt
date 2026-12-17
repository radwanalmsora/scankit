package io.github.radwanalmsora.scankit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView

@Composable
actual fun CameraScanner(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier,
    formats: Set<BarcodeFormat>,
    facing: CameraFacing,
    torchEnabled: Boolean,
) {
    validateFormats(formats)

    val currentOnResult by rememberUpdatedState(onResult)
    val deduplicator = remember { ResultDeduplicator() }
    val controller = remember(formats, facing) {
        IosScannerController(formats, facing) { result ->
            if (deduplicator.shouldDeliver(result)) {
                currentOnResult(result)
            }
        }
    }

    DisposableEffect(controller) {
        onDispose { controller.stop() }
    }

    LaunchedEffect(controller, torchEnabled) {
        controller.setTorch(torchEnabled)
    }

    key(controller) {
        UIKitView(
            factory = { controller.createView() },
            modifier = modifier,
        )
    }
}
