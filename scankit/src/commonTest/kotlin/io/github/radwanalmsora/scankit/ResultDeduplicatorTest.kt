package io.github.radwanalmsora.scankit

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class ResultDeduplicatorTest {
    private val a = ScanResult("A", BarcodeFormat.QR_CODE)
    private val b = ScanResult("B", BarcodeFormat.QR_CODE)

    @Test
    fun firstResultIsDelivered() {
        val dedup = ResultDeduplicator(1000, TestTimeSource())
        assertTrue(dedup.shouldDeliver(a))
    }

    @Test
    fun sameResultInsideWindowIsSuppressed() {
        val time = TestTimeSource()
        val dedup = ResultDeduplicator(1000, time)
        assertTrue(dedup.shouldDeliver(a))
        time += 500.milliseconds
        assertFalse(dedup.shouldDeliver(a))
    }

    @Test
    fun sameResultAfterWindowIsDeliveredAgain() {
        val time = TestTimeSource()
        val dedup = ResultDeduplicator(1000, time)
        assertTrue(dedup.shouldDeliver(a))
        time += 1001.milliseconds
        assertTrue(dedup.shouldDeliver(a))
    }

    @Test
    fun differentResultIsDeliveredImmediately() {
        val time = TestTimeSource()
        val dedup = ResultDeduplicator(1000, time)
        assertTrue(dedup.shouldDeliver(a))
        time += 10.milliseconds
        assertTrue(dedup.shouldDeliver(b))
    }

    @Test
    fun continuousSightingKeepsExtendingTheWindow() {
        val time = TestTimeSource()
        val dedup = ResultDeduplicator(1000, time)
        assertTrue(dedup.shouldDeliver(a))
        time += 800.milliseconds
        assertFalse(dedup.shouldDeliver(a))
        time += 800.milliseconds
        assertFalse(dedup.shouldDeliver(a))
    }

    @Test
    fun emptyFormatsAreRejected() {
        assertFailsWith<IllegalArgumentException> { validateFormats(emptySet()) }
        validateFormats(setOf(BarcodeFormat.EAN_13))
    }
}
