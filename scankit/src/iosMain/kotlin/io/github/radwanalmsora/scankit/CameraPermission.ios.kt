package io.github.radwanalmsora.scankit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

internal fun isCameraAuthorized(): Boolean =
    AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) == AVAuthorizationStatusAuthorized

@Composable
actual fun rememberCameraPermissionState(): CameraPermissionState {
    return remember { IosCameraPermissionState() }
}

private class IosCameraPermissionState : CameraPermissionState {

    private var granted by mutableStateOf(isCameraAuthorized())

    override val isGranted: Boolean
        get() = granted

    override fun request() {
        if (granted) return
        AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) {
            dispatch_async(dispatch_get_main_queue()) {
                granted = isCameraAuthorized()
            }
        }
    }

    override fun openAppSettings() {
        val settingsUrl = NSURL(string = UIApplicationOpenSettingsURLString)
        if (UIApplication.sharedApplication.canOpenURL(settingsUrl)) {
            UIApplication.sharedApplication.openURL(settingsUrl, emptyMap<Any?, Any>()) {}
        }
    }
}
