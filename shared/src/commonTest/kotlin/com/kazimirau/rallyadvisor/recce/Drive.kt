package com.kazimirau.rallyadvisor.recce

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates [OrientationSample]s for a phone whose in-plane angle is [angleDeg] (CCW positive).
 * [inPlane] is the gravity component in the screen plane (9.81 = screen vertical).
 * [gyroBiasRadPerSec] is added to every gyro reading to simulate drift.
 */
class Drive(
    var angleDeg: Float = 0f,
    private val inPlane: Float = 9.81f,
    private val gyroBiasRadPerSec: Float = 0f,
    private val hz: Int = 50,
) {
    var timestampNanos: Long = 0L
        private set

    private fun sampleAt(angle: Float, gyroRadPerSec: Float): OrientationSample {
        val r = angle.toDouble() * PI / 180.0
        val outOfPlane = sqrt(max(0f, 9.81f * 9.81f - inPlane * inPlane))
        return OrientationSample(
            timestampNanos = timestampNanos,
            gx = (inPlane * sin(r)).toFloat(),
            gy = (inPlane * cos(r)).toFloat(),
            gz = outOfPlane,
            gyroZRadPerSec = gyroRadPerSec + gyroBiasRadPerSec,
        )
    }

    /** The sample at the current time and angle (no time passes). */
    fun first(): OrientationSample = sampleAt(angleDeg, 0f)

    fun hold(seconds: Float): List<OrientationSample> = rotateTo(angleDeg, seconds)

    fun rotateTo(targetDeg: Float, seconds: Float): List<OrientationSample> {
        val steps = (seconds * hz).roundToInt()
        val from = angleDeg
        val gyro = ((targetDeg - from).toDouble() * PI / 180.0 / seconds).toFloat()
        val out = ArrayList<OrientationSample>(steps)
        for (i in 1..steps) {
            timestampNanos += 1_000_000_000L / hz
            angleDeg = from + (targetDeg - from) * i / steps
            out += sampleAt(angleDeg, gyro)
        }
        return out
    }
}
