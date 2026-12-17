# ScanKit

Camera preview and barcode / QR code scanner for **Kotlin Multiplatform + Compose Multiplatform**
(Android and iOS). One composable, one result callback.

- Android: CameraX + ML Kit (bundled model, works offline, no Google Play services needed)
- iOS: AVFoundation (`AVCaptureMetadataOutput`)
- Formats: QR, Aztec, Data Matrix, PDF417, Code 39, Code 93, Code 128, EAN-8, EAN-13, UPC-E
- Torch, front/back camera, camera permission helper

## Install

Gradle (Kotlin Multiplatform project):

```kotlin
// build.gradle.kts of your shared module
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.radwanalmsora:scankit:0.1.0")
        }
    }
}
```

Maven (Android-only project): use the Android artifact.

```xml
<dependency>
    <groupId>io.github.radwanalmsora</groupId>
    <artifactId>scankit-android</artifactId>
    <version>0.1.0</version>
    <type>aar</type>
</dependency>
```

iOS support is consumed through Gradle (Kotlin/Native klibs); Maven can only consume the Android artifact.

## Platform setup

**Android** – nothing to do: the `CAMERA` permission is declared in the library manifest and merged
into your app. Min SDK 24.

**iOS** – add a usage description to your app `Info.plist`, otherwise iOS terminates the app when the
camera is accessed:

```xml
<key>NSCameraUsageDescription</key>
<string>The camera is used to scan barcodes.</string>
```

## Usage

```kotlin
@Composable
fun ScannerScreen() {
    val permission = rememberCameraPermissionState()
    var torch by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!permission.isGranted) permission.request()
    }

    if (permission.isGranted) {
        CameraScanner(
            onResult = { result ->
                println("${result.format}: ${result.text}")
            },
            modifier = Modifier.fillMaxSize(),
            formats = setOf(BarcodeFormat.QR_CODE, BarcodeFormat.EAN_13),
            facing = CameraFacing.BACK,
            torchEnabled = torch,
        )
    } else {
        Button(onClick = { permission.openAppSettings() }) { Text("Open settings") }
    }
}
```

`onResult` is called on the main thread. A code that stays in front of the camera is reported once;
it is reported again after it left the view for about 1.5 seconds, or when a different code appears.
To scan only once, hide `CameraScanner` (or navigate away) inside `onResult`.

## Behavior notes and limits

- `CameraScanner` must enter the composition **after** the permission is granted (see the example).
- UPC-A codes are reported as `EAN_13` with a leading zero on both platforms.
- Prebuilt iOS targets: `iosArm64` and `iosSimulatorArm64` (no Intel simulator).
- The Android preview uses `PreviewView` in compatibility mode (TextureView) so Compose content can
  be drawn above it.
- On iOS the preview follows the interface orientation; a 180° rotation without a size change is not
  detected until the next layout pass.

## Build

```
./gradlew :scankit:assemble
```

Requires JDK 17+, the Android SDK (platform 37) and, for the iOS targets, macOS with Xcode.

## License

Apache License 2.0. ML Kit is subject to Google's ML Kit terms.
