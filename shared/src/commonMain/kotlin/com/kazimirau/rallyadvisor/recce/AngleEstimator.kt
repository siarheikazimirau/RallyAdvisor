package com.kazimirau.rallyadvisor.recce

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

private val RAD_TO_DEG = (180.0 / PI).toFloat()

data class FusionConfig(
    /** Time constant of the gravity correction, seconds. */
    val tauSec: Float = 0.5f,
    /** Longest time step the gyro is integrated over, seconds. */
    val maxIntegrationDtSec: Float = 0.1f,
    /** Longest time step used to weight the gravity correction, seconds (long gaps re-sync to gravity). */
    val maxGainDtSec: Float = 2f,
    /** In-plane gravity (m/s²) below which gravity is ignored. */
    val minInPlaneGravity: Float = 1.5f,
    /** In-plane gravity (m/s²) above which gravity is fully trusted. */
    val fullInPlaneGravity: Float = 4f,
)

/**
 * Complementary filter: integrates the gyro and slowly pulls the result towards the gravity direction.
 * [angleDeg] is relative to [zeroDeg], counter-clockwise positive, and NOT wrapped (the wheel turns more
 * than one full rotation lock to lock). Not thread-safe; call from one thread.
 */
class AngleEstimator(
    private val fusion: FusionConfig = FusionConfig(),
    zeroDeg: Float = 0f,
) {
    var zeroDeg: Float = zeroDeg
        private set
    var angleDeg: Float = 0f
        private set
    var isInitialized: Boolean = false
        private set
    private var lastTimestampNanos = 0L

    fun reset(zeroDeg: Float = this.zeroDeg) {
        this.zeroDeg = zeroDeg
        angleDeg = 0f
        isInitialized = false
    }

    /**
     * Use [newZeroDeg] as the straight-ahead reference; the current angle becomes 0.
     * [newZeroDeg] must equal the current [zeroDeg] + [angleDeg] (mod 360), otherwise the angle jumps on the next
     * sample. Only a caller that has just captured the displayed angle ([ZeroReference.setStraight]) may use it.
     */
    fun rebase(newZeroDeg: Float) {
        zeroDeg = newZeroDeg
        angleDeg = 0f
    }

    fun update(sample: OrientationSample): Float {
        if (!sample.isFinite()) return angleDeg
        val measured = wrapDegrees(atan2(sample.gx, sample.gy) * RAD_TO_DEG - zeroDeg)
        if (!isInitialized) {
            angleDeg = measured
            lastTimestampNanos = sample.timestampNanos
            isInitialized = true
            return angleDeg
        }
        val dtSec = ((sample.timestampNanos - lastTimestampNanos) / 1_000_000_000f).coerceAtLeast(0f)
        if (sample.timestampNanos > lastTimestampNanos) lastTimestampNanos = sample.timestampNanos

        val predicted = angleDeg + sample.gyroZRadPerSec * RAD_TO_DEG * minOf(dtSec, fusion.maxIntegrationDtSec)
        val gainDt = minOf(dtSec, fusion.maxGainDtSec)
        val gain = gainDt / (fusion.tauSec + gainDt) * confidence(sample)
        angleDeg = predicted + gain * wrapDegrees(measured - predicted)
        return angleDeg
    }

    private fun confidence(sample: OrientationSample): Float {
        val inPlane = hypot(sample.gx, sample.gy)
        val span = fusion.fullInPlaneGravity - fusion.minInPlaneGravity
        return ((inPlane - fusion.minInPlaneGravity) / span).coerceIn(0f, 1f)
    }

    private fun OrientationSample.isFinite() =
        gx.isFinite() && gy.isFinite() && gz.isFinite() && gyroZRadPerSec.isFinite()
}
