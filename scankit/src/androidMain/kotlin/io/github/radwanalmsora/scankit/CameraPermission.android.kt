package io.github.radwanalmsora.scankit

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@Composable
actual fun rememberCameraPermissionState(): CameraPermissionState {
    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }
    val state = remember(context) { AndroidCameraPermissionState(context) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        state.onPermissionResult(granted)
    }

    DisposableEffect(launcher) {
        state.launchRequest = { launcher.launch(Manifest.permission.CAMERA) }
        onDispose { state.launchRequest = null }
    }

    // The user may change the permission in system settings and come back.
    DisposableEffect(lifecycleOwner, state) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state.refresh()
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    return state
}

private class AndroidCameraPermissionState(
    private val context: Context,
) : CameraPermissionState {

    private var granted by mutableStateOf(hasCameraPermission(context))

    var launchRequest: (() -> Unit)? = null

    override val isGranted: Boolean
        get() = granted

    override fun request() {
        if (granted) return
        launchRequest?.invoke()
    }

    override fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            // No settings app available; nothing else to do.
        }
    }

    fun onPermissionResult(result: Boolean) {
        granted = result
    }

    fun refresh() {
        granted = hasCameraPermission(context)
    }
}
