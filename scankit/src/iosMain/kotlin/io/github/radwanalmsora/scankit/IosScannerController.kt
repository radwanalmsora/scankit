package io.github.radwanalmsora.scankit

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cValue
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureDevicePositionFront
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureTorchModeOff
import platform.AVFoundation.AVCaptureTorchModeOn
import platform.AVFoundation.AVCaptureVideoOrientationLandscapeLeft
import platform.AVFoundation.AVCaptureVideoOrientationLandscapeRight
import platform.AVFoundation.AVCaptureVideoOrientationPortrait
import platform.AVFoundation.AVCaptureVideoOrientationPortraitUpsideDown
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.AVMetadataObjectType
import platform.AVFoundation.AVMetadataObjectTypeAztecCode
import platform.AVFoundation.AVMetadataObjectTypeCode128Code
import platform.AVFoundation.AVMetadataObjectTypeCode39Code
import platform.AVFoundation.AVMetadataObjectTypeCode93Code
import platform.AVFoundation.AVMetadataObjectTypeDataMatrixCode
import platform.AVFoundation.AVMetadataObjectTypeEAN13Code
import platform.AVFoundation.AVMetadataObjectTypeEAN8Code
import platform.AVFoundation.AVMetadataObjectTypePDF417Code
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.AVFoundation.AVMetadataObjectTypeUPCECode
import platform.AVFoundation.hasTorch
import platform.AVFoundation.position
import platform.AVFoundation.setTorchMode
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSError
import platform.QuartzCore.CATransaction
import platform.QuartzCore.kCATransactionDisableActions
import platform.UIKit.UIInterfaceOrientation
import platform.UIKit.UIInterfaceOrientationLandscapeLeft
import platform.UIKit.UIInterfaceOrientationLandscapeRight
import platform.UIKit.UIInterfaceOrientationPortrait
import platform.UIKit.UIInterfaceOrientationPortraitUpsideDown
import platform.UIKit.UIView
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create

/**
 * Owns one AVCaptureSession that feeds a preview layer and an AVCaptureMetadataOutput.
 * All session start/stop and torch changes run on a private serial queue.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class IosScannerController(
    private val formats: Set<BarcodeFormat>,
    private val facing: CameraFacing,
    private val onResult: (ScanResult) -> Unit,
) : NSObject(), AVCaptureMetadataOutputObjectsDelegateProtocol {

    private val session = AVCaptureSession()
    private val sessionQueue = dispatch_queue_create("io.github.radwanalmsora.scankit.session", null)
    private var device: AVCaptureDevice? = null
    private var previewLayer: AVCaptureVideoPreviewLayer? = null
    private var stopped = false
    private var torchRequested = false

    /** Creates the preview view and starts the capture session (when permission is granted). */
    fun createView(): UIView {
        val view = ScannerPreviewView(this)
        if (isCameraAuthorized() && configureSession()) {
            val layer = AVCaptureVideoPreviewLayer(session = session)
            layer.videoGravity = AVLayerVideoGravityResizeAspectFill
            layer.frame = view.layer.bounds
            view.layer.addSublayer(layer)
            previewLayer = layer
            dispatch_async(sessionQueue) {
                if (!stopped) {
                    session.startRunning()
                    applyTorch(torchRequested)
                }
            }
        }
        return view
    }

    fun setTorch(enabled: Boolean) {
        torchRequested = enabled
        dispatch_async(sessionQueue) {
            if (!stopped) {
                applyTorch(enabled)
            }
        }
    }

    fun stop() {
        stopped = true
        dispatch_async(sessionQueue) {
            applyTorch(false)
            session.stopRunning()
        }
    }

    fun onLayout(bounds: CValue<CGRect>, orientation: UIInterfaceOrientation?) {
        previewLayer?.setFrame(bounds)
        applyVideoOrientation(orientation ?: UIInterfaceOrientationPortrait)
    }

    private fun configureSession(): Boolean {
        return try {
            val camera = findDevice() ?: return false
            val input = memScoped {
                val error = alloc<ObjCObjectVar<NSError?>>()
                val created = AVCaptureDeviceInput(device = camera, error = error.ptr)
                if (error.value != null) null else created
            } ?: return false
            if (!session.canAddInput(input)) return false
            session.addInput(input)

            val output = AVCaptureMetadataOutput()
            if (!session.canAddOutput(output)) return false
            session.addOutput(output)

            // Types can only be assigned after the output belongs to a session with an input,
            // and only types the device really supports (otherwise AVFoundation raises).
            val available = output.availableMetadataObjectTypes.map { it.toString() }.toSet()
            val types = formats.map { it.toMetadataType() }.filter { it.toString() in available }
            if (types.isEmpty()) return false

            output.setMetadataObjectsDelegate(this, queue = dispatch_get_main_queue())
            output.metadataObjectTypes = types
            device = camera
            true
        } catch (e: Throwable) {
            println("ScanKit: could not configure the capture session: $e")
            false
        }
    }

    private fun findDevice(): AVCaptureDevice? {
        if (facing == CameraFacing.FRONT) {
            val front = AVCaptureDevice.devicesWithMediaType(AVMediaTypeVideo)
                .map { it as AVCaptureDevice }
                .firstOrNull { it.position == AVCaptureDevicePositionFront }
            if (front != null) return front
        }
        return AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo)
    }

    private fun applyTorch(enabled: Boolean) {
        val camera = device ?: return
        if (!camera.hasTorch()) return
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            if (camera.lockForConfiguration(error.ptr)) {
                camera.setTorchMode(if (enabled) AVCaptureTorchModeOn else AVCaptureTorchModeOff)
                camera.unlockForConfiguration()
            }
        }
    }

    private fun applyVideoOrientation(orientation: UIInterfaceOrientation) {
        val connection = previewLayer?.connection ?: return
        val videoOrientation = when (orientation) {
            UIInterfaceOrientationLandscapeLeft -> AVCaptureVideoOrientationLandscapeLeft
            UIInterfaceOrientationLandscapeRight -> AVCaptureVideoOrientationLandscapeRight
            UIInterfaceOrientationPortraitUpsideDown -> AVCaptureVideoOrientationPortraitUpsideDown
            else -> AVCaptureVideoOrientationPortrait
        }
        if (connection.videoOrientation != videoOrientation) {
            connection.videoOrientation = videoOrientation
        }
    }

    override fun captureOutput(
        output: AVCaptureOutput,
        didOutputMetadataObjects: List<*>,
        fromConnection: AVCaptureConnection,
    ) {
        if (stopped) return
        for (item in didOutputMetadataObjects) {
            val code = item as? AVMetadataMachineReadableCodeObject ?: continue
            val text = code.stringValue ?: continue
            val format = code.type.toBarcodeFormat() ?: continue
            onResult(ScanResult(text, format))
        }
    }
}

/** A UIView that keeps the preview layer sized to its bounds. */
@OptIn(ExperimentalForeignApi::class)
internal class ScannerPreviewView(
    private val controller: IosScannerController,
) : UIView(frame = cValue { CGRectZero }) {

    override fun layoutSubviews() {
        super.layoutSubviews()
        CATransaction.begin()
        CATransaction.setValue(true, kCATransactionDisableActions)
        controller.onLayout(bounds, window?.windowScene?.interfaceOrientation)
        CATransaction.commit()
    }
}

private fun BarcodeFormat.toMetadataType(): AVMetadataObjectType = when (this) {
    BarcodeFormat.QR_CODE -> AVMetadataObjectTypeQRCode
    BarcodeFormat.AZTEC -> AVMetadataObjectTypeAztecCode
    BarcodeFormat.DATA_MATRIX -> AVMetadataObjectTypeDataMatrixCode
    BarcodeFormat.PDF_417 -> AVMetadataObjectTypePDF417Code
    BarcodeFormat.CODE_39 -> AVMetadataObjectTypeCode39Code
    BarcodeFormat.CODE_93 -> AVMetadataObjectTypeCode93Code
    BarcodeFormat.CODE_128 -> AVMetadataObjectTypeCode128Code
    BarcodeFormat.EAN_8 -> AVMetadataObjectTypeEAN8Code
    BarcodeFormat.EAN_13 -> AVMetadataObjectTypeEAN13Code
    BarcodeFormat.UPC_E -> AVMetadataObjectTypeUPCECode
}

private fun AVMetadataObjectType?.toBarcodeFormat(): BarcodeFormat? = when (this) {
    AVMetadataObjectTypeQRCode -> BarcodeFormat.QR_CODE
    AVMetadataObjectTypeAztecCode -> BarcodeFormat.AZTEC
    AVMetadataObjectTypeDataMatrixCode -> BarcodeFormat.DATA_MATRIX
    AVMetadataObjectTypePDF417Code -> BarcodeFormat.PDF_417
    AVMetadataObjectTypeCode39Code -> BarcodeFormat.CODE_39
    AVMetadataObjectTypeCode93Code -> BarcodeFormat.CODE_93
    AVMetadataObjectTypeCode128Code -> BarcodeFormat.CODE_128
    AVMetadataObjectTypeEAN8Code -> BarcodeFormat.EAN_8
    AVMetadataObjectTypeEAN13Code -> BarcodeFormat.EAN_13
    AVMetadataObjectTypeUPCECode -> BarcodeFormat.UPC_E
    else -> null
}
