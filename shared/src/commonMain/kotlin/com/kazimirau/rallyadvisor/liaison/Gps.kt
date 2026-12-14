package com.kazimirau.rallyadvisor.liaison

/** One location fix. [timeMs] is a monotonic time (elapsed realtime); [speedMps] is null when the receiver gave none. */
data class GpsFix(
    val timeMs: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float,
    val speedMps: Float?,
)

/** Thresholds for turning fixes into distance. To be tuned on a real drive. */
data class GpsFilterConfig(
    val maxAccuracyM: Float = 25f,
    val minSpeedMps: Float = 0.5f,
    val maxSpeedMps: Float = 70f,
    val maxGapMs: Long = 10_000L,
    /** A fix older than this no longer counts as a current fix for the indicator. */
    val goodFixAgeMs: Long = 5_000L,
)

/** [LocationOff]: tracking runs, but the phone's location setting is switched off, so no fix can come. */
enum class GpsStatus { Off, NoPermission, LocationOff, Searching, Good }

/** True when the screen shows the GPS banner (and not the speed) instead of live numbers. */
val GpsStatus.showsBanner: Boolean get() = this == GpsStatus.NoPermission || this == GpsStatus.Off || this == GpsStatus.LocationOff
