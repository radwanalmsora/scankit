package io.github.radwanalmsora.scankit

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Suppresses repeated reports of the same barcode while it stays in front of the camera.
 *
 * A result is considered a repeat when it equals the previous one and the previous sighting was
 * less than [windowMillis] ago. Every sighting restarts the window.
 */
internal class ResultDeduplicator(
    private val windowMillis: Long = 1500,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private var lastResult: ScanResult? = null
    private var lastSeen: TimeMark? = null

    fun shouldDeliver(result: ScanResult): Boolean {
        val seen = lastSeen
        val isRepeat = result == lastResult && seen != null && seen.elapsedNow() < windowMillis.milliseconds
        lastResult = result
        lastSeen = timeSource.markNow()
        return !isRepeat
    }
}

internal fun validateFormats(formats: Set<BarcodeFormat>) {
    require(formats.isNotEmpty()) { "CameraScanner: 'formats' must contain at least one BarcodeFormat." }
}
