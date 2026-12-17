package io.github.radwanalmsora.scankit

import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

private const val TAG = "ScanKit"

@Composable
actual fun CameraScanner(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier,
    formats: Set<BarcodeFormat>,
    facing: CameraFacing,
    torchEnabled: Boolean,
) {
    validateFormats(formats)

    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }
    val currentOnResult by rememberUpdatedState(onResult)
    val deduplicator = remember { ResultDeduplicator() }
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var camera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(lifecycleOwner, facing, formats, previewView) {
        val owner = lifecycleOwner
        if (owner == null || !hasCameraPermission(context)) {
            return@DisposableEffect onDispose { }
        }

        val analysisExecutor = Executors.newSingleThreadExecutor()
        val analyzer = BarcodeAnalyzer(formats) { result ->
            if (deduplicator.shouldDeliver(result)) {
                currentOnResult(result)
            }
        }
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null
        var boundUseCases: Array<UseCase> = emptyArray()
        var disposed = false

        providerFuture.addListener(
            {
                if (!disposed) {
                    try {
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build()
                        preview.setSurfaceProvider(previewView.surfaceProvider)
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(analysisExecutor, analyzer)
                        val selector = CameraSelector.Builder()
                            .requireLensFacing(facing.toLensFacing())
                            .build()

                        camera = provider.bindToLifecycle(owner, selector, preview, analysis)
                        boundProvider = provider
                        boundUseCases = arrayOf(preview, analysis)
                    } catch (e: Exception) {
                        Log.e(TAG, "Unable to start the camera", e)
                    }
                }
            },
            ContextCompat.getMainExecutor(context),
        )

        onDispose {
            disposed = true
            camera = null
            boundProvider?.unbind(*boundUseCases)
            analyzer.close()
            analysisExecutor.shutdown()
        }
    }

    LaunchedEffect(camera, torchEnabled) {
        val active = camera ?: return@LaunchedEffect
        if (active.cameraInfo.hasFlashUnit()) {
            active.cameraControl.enableTorch(torchEnabled)
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}

private fun CameraFacing.toLensFacing(): Int = when (this) {
    CameraFacing.BACK -> CameraSelector.LENS_FACING_BACK
    CameraFacing.FRONT -> CameraSelector.LENS_FACING_FRONT
}
