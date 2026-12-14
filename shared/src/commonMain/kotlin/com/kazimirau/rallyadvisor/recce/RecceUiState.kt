package com.kazimirau.rallyadvisor.recce

enum class SensorStatus { Unavailable, Stale, Live }

data class RecceUiState(
    val status: SensorStatus = SensorStatus.Stale,
    /** Wheel angle relative to the zero reference, CCW positive, not wrapped. */
    val angleDeg: Float = 0f,
    /** Angle before the zero reference is applied (debug). */
    val rawAngleDeg: Float = 0f,
    val liveGrade: Grade = Grade.Neutral,
    val peakGrade: Grade = Grade.Neutral,
    val zeroOffsetDeg: Float = 0f,
    val isCalibrated: Boolean = false,
    val sampleRateHz: Int = 0,
)
