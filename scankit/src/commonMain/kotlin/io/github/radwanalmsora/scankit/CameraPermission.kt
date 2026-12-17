package io.github.radwanalmsora.scankit

import androidx.compose.runtime.Composable

/** Observable camera permission state. [isGranted] is backed by Compose state, so reading it recomposes. */
interface CameraPermissionState {
    /** `true` when the app is allowed to use the camera. */
    val isGranted: Boolean

    /** Shows the system permission prompt. Does nothing if the permission is already granted. */
    fun request()

    /** Opens the system settings page of the app (useful after the user denied the permission). */
    fun openAppSettings()
}

/** Remembers a [CameraPermissionState] for the current composition. */
@Composable
expect fun rememberCameraPermissionState(): CameraPermissionState
