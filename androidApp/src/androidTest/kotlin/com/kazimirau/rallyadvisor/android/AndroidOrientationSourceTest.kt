package com.kazimirau.rallyadvisor.android

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.math.sqrt

class AndroidOrientationSourceTest {
    private val source = AndroidOrientationSource(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun emitsSamplesWithPlausibleGravityAndIncreasingTimestamps() {
        assumeTrue("device has no gravity sensor or gyroscope", source.isAvailable)
        val samples = runBlocking { withTimeout(10_000) { source.samples().take(5).toList() } }
        assertEquals(5, samples.size)
        for (s in samples) {
            val magnitude = sqrt(s.gx * s.gx + s.gy * s.gy + s.gz * s.gz)
            assertTrue("gravity magnitude was $magnitude", magnitude in 8f..11.5f)
        }
        assertTrue(samples.zipWithNext().all { (a, b) -> b.timestampNanos >= a.timestampNanos })
    }

    @Test
    fun canBeCollectedAgainAfterCancellation() {
        assumeTrue("device has no gravity sensor or gyroscope", source.isAvailable)
        repeat(2) {
            val samples = runBlocking { withTimeout(10_000) { source.samples().take(2).toList() } }
            assertEquals(2, samples.size)
        }
    }
}
