package com.kazimirau.rallyadvisor.recce

private const val STANDARD_GRAVITY = 9.80665

/**
 * One CoreMotion device-motion reading as an [OrientationSample]. CoreMotion gravity is in g and points the other way
 * from Android's (an upright phone at rest reads (0, -1, 0), not (0, +9.81, 0)), so every axis is negated and scaled
 * to m/s². The rotation rate about z is counter-clockwise positive on both platforms and is kept as it is.
 */
fun orientationSampleFromCoreMotion(
    timestampSeconds: Double,
    gravityGx: Double,
    gravityGy: Double,
    gravityGz: Double,
    rotationZRadPerSec: Double,
): OrientationSample = OrientationSample(
    timestampNanos = (timestampSeconds * 1e9).toLong(),
    gx = (-gravityGx * STANDARD_GRAVITY).toFloat(),
    gy = (-gravityGy * STANDARD_GRAVITY).toFloat(),
    gz = (-gravityGz * STANDARD_GRAVITY).toFloat(),
    gyroZRadPerSec = rotationZRadPerSec.toFloat(),
)
