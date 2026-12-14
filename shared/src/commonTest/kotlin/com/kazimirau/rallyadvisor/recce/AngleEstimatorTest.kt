package com.kazimirau.rallyadvisor.recce

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AngleEstimatorTest {
    private fun AngleEstimator.feed(samples: List<OrientationSample>): Float {
        var last = angleDeg
        for (s in samples) last = update(s)
        return last
    }

    @Test
    fun firstSampleInitialisesFromGravity() {
        val est = AngleEstimator()
        assertFalse(est.isInitialized)
        val a = est.update(Drive(angleDeg = 60f).first())
        assertTrue(est.isInitialized)
        assertEquals(60f, a, 0.05f)
    }

    @Test
    fun tracksSteadyRotation() {
        val d = Drive()
        val est = AngleEstimator()
        est.update(d.first())
        est.feed(d.hold(0.1f))
        val a = est.feed(d.rotateTo(90f, 2f))
        assertEquals(90f, a, 1f)
    }

    @Test
    fun rotationCounterClockwiseIsPositiveAndClockwiseIsNegative() {
        val ccw = AngleEstimator().also { it.update(Drive().first()) }
        assertTrue(ccw.feed(Drive().rotateTo(45f, 1f)) > 0f)
        val cw = AngleEstimator().also { it.update(Drive().first()) }
        assertTrue(cw.feed(Drive().rotateTo(-45f, 1f)) < 0f)
    }

    @Test
    fun unwrapsPastPlusAndMinus180WithoutJumps() {
        for (target in listOf(540f, -540f)) {
            val d = Drive()
            val est = AngleEstimator()
            est.update(d.first())
            var previous = est.angleDeg
            var maxStep = 0f
            for (s in d.rotateTo(target, 6f)) {
                val a = est.update(s)
                maxStep = maxOf(maxStep, abs(a - previous))
                previous = a
            }
            assertEquals(target, previous, 2f)
            assertTrue(maxStep < 5f, "max step was $maxStep for target $target")
        }
    }

    @Test
    fun gravityCorrectsGyroDrift() {
        val d = Drive(angleDeg = 30f, gyroBiasRadPerSec = 0.05f)
        val est = AngleEstimator()
        est.update(d.first())
        val a = est.feed(d.hold(20f))
        assertEquals(30f, a, 3f)   // uncorrected the gyro alone would drift ~57 degrees
    }

    @Test
    fun ignoresGravityWhenTheWheelPlaneIsNearlyHorizontal() {
        val d = Drive(angleDeg = 30f, gyroBiasRadPerSec = 0.05f, inPlane = 0.5f)
        val est = AngleEstimator()
        est.update(d.first())
        val a = est.feed(d.hold(10f))
        assertTrue(a > 50f, "expected pure gyro drift, got $a")
    }

    @Test
    fun largeTimeGapClampsIntegrationAndResyncsToGravity() {
        val est = AngleEstimator()
        est.update(OrientationSample(0L, 0f, 9.81f, 0f, 0f))
        val a = est.update(OrientationSample(10_000_000_000L, 0f, 9.81f, 0f, 10f))
        assertTrue(a in 5f..20f, "expected about 11.5, got $a")
    }

    @Test
    fun gravityCorrectionTakesTheShortWayAcrossPlusMinus180() {
        val est = AngleEstimator()
        est.update(Drive(angleDeg = 179f).first())
        val d = Drive(angleDeg = 181f)
        val a = est.update(d.hold(1f).last())   // gravity says 181 (= -179), gyro says 0
        assertTrue(a in 179f..182f, "expected a value just above 179, got $a")
    }

    @Test
    fun zeroOffsetIsSubtracted() {
        val est = AngleEstimator(zeroDeg = 20f)
        val a = est.update(Drive(angleDeg = 50f).first())
        assertEquals(30f, a, 0.05f)
    }

    @Test
    fun rebaseMakesTheCurrentAngleZero() {
        val d = Drive(angleDeg = 50f)
        val est = AngleEstimator()
        est.update(d.first())
        est.rebase(50f)
        assertEquals(0f, est.angleDeg)
        assertEquals(50f, est.zeroDeg)
        assertEquals(0f, est.feed(d.hold(0.2f)), 0.1f)
    }

    @Test
    fun resetReinitialisesFromTheNextSample() {
        val est = AngleEstimator()
        est.update(Drive(angleDeg = 40f).first())
        est.reset()
        assertFalse(est.isInitialized)
        assertEquals(-70f, est.update(Drive(angleDeg = -70f).first()), 0.05f)
    }

    @Test
    fun ignoresSamplesWithNonFiniteValues() {
        val est = AngleEstimator()
        est.update(Drive(angleDeg = 10f).first())
        val before = est.angleDeg
        assertEquals(before, est.update(OrientationSample(20_000_000L, Float.NaN, 9.81f, 0f, 0f)))
        assertEquals(before, est.update(OrientationSample(40_000_000L, 0f, 9.81f, 0f, Float.POSITIVE_INFINITY)))
        assertTrue(est.angleDeg.isFinite())
    }

    @Test
    fun duplicateOrBackwardsTimestampsDoNotMoveTheAngle() {
        val est = AngleEstimator()
        est.update(OrientationSample(1_000_000_000L, 0f, 9.81f, 0f, 0f))
        val before = est.angleDeg
        val sameTime = est.update(OrientationSample(1_000_000_000L, 0f, 9.81f, 0f, 5f))
        val earlier = est.update(OrientationSample(500_000_000L, 0f, 9.81f, 0f, 5f))
        assertEquals(before, sameTime)
        assertEquals(before, earlier)
        assertTrue(est.angleDeg.isFinite())
    }

    @Test
    fun allZeroGravityDoesNotProduceNaN() {
        val est = AngleEstimator()
        val a = est.update(OrientationSample(0L, 0f, 0f, 0f, 0f))
        assertTrue(a.isFinite())
        assertTrue(est.update(OrientationSample(20_000_000L, 0f, 0f, 0f, 1f)).isFinite())
    }
}
