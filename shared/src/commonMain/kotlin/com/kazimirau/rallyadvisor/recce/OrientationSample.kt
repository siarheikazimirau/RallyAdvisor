package com.kazimirau.rallyadvisor.recce

import kotlinx.coroutines.flow.Flow

/**
 * One reading of the phone's orientation sensors.
 * (gx, gy, gz): gravity vector in the device frame, m/s². A phone standing upright at rest reads (0, +9.81, 0).
 * [gyroZRadPerSec]: rotation rate about the screen normal, counter-clockwise positive.
 */
data class OrientationSample(
    val timestampNanos: Long,
    val gx: Float,
    val gy: Float,
    val gz: Float,
    val gyroZRadPerSec: Float,
)

interface OrientationSource {
    /** False when the device lacks the gravity or gyroscope sensor. */
    val isAvailable: Boolean

    /** Cold flow: sensors are registered on collect and unregistered when the collector is cancelled. */
    fun samples(): Flow<OrientationSample>
}
