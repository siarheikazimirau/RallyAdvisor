package com.kazimirau.rallyadvisor.liaison

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/** A speed in metres per second taken from the fix at [timeMs] (the fix's own time). */
data class SpeedSample(val speedMps: Double, val timeMs: Long)

/** Great-circle distance in metres on a sphere of radius 6371 km. */
internal fun haversineMeters(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
    val p1 = aLat * PI / 180
    val p2 = bLat * PI / 180
    val dp = (bLat - aLat) * PI / 180
    val dl = (bLon - aLon) * PI / 180
    val h = sin(dp / 2).pow(2) + cos(p1) * cos(p2) * sin(dl / 2).pow(2)
    return 2 * 6_371_000.0 * asin(sqrt(h))
}

/**
 * Turns a stream of fixes into distance. Not thread-safe: call it from one thread. A fix with poor accuracy is dropped
 * and does not become the reference; a fix older than the reference is ignored; a gap longer than the filter allows is
 * not bridged; a step at a standstill or at an impossible speed counts for nothing.
 */
class DistanceTracker(private val config: GpsFilterConfig = GpsFilterConfig()) {
    private var last: GpsFix? = null

    /**
     * The speed sample produced by the latest [onFix] call, or null when that call produced none (it is cleared at the
     * start of every call). A fix produces a sample when it passes the coordinate and accuracy checks and is not out of
     * order, a duplicate or a jump: the receiver's speed if it is finite and not above the maximum speed, otherwise
     * (no reported speed) the speed derived from the previous accepted fix, not across a gap and not for the first fix.
     * A reported speed above the maximum speed is implausible and gives no sample. A sample is recorded also when the
     * speed is below the minimum speed.
     */
    var lastSpeed: SpeedSample? = null
        private set

    /** The distance, in millimetres, to add for [fix]. */
    fun onFix(fix: GpsFix): Long {
        lastSpeed = null
        // Invalid input is ignored before it can touch the reference. The negated comparisons also reject NaN.
        if (!(fix.latitude in -90.0..90.0)) return 0L
        if (!(fix.longitude in -180.0..180.0)) return 0L
        if (!(fix.accuracyM <= config.maxAccuracyM)) return 0L
        // A non-finite reported speed is treated as absent; one above the maximum speed is implausible (no sample).
        val reported = fix.speedMps?.takeIf { it.isFinite() }?.toDouble()
        val implausible = reported != null && reported > config.maxSpeedMps
        val previous = last
        if (previous == null) {
            last = fix
            if (reported != null && !implausible) lastSpeed = SpeedSample(reported, fix.timeMs)
            return 0L
        }
        val dtMs = fix.timeMs - previous.timeMs
        if (dtMs <= 0L) return 0L   // out of order or duplicate: ignored, the reference stays
        last = fix
        if (dtMs > config.maxGapMs) {
            if (reported != null && !implausible) lastSpeed = SpeedSample(reported, fix.timeMs)
            return 0L
        }
        val meters = haversineMeters(previous.latitude, previous.longitude, fix.latitude, fix.longitude)
        if (!meters.isFinite()) return 0L
        val derivedSpeed = meters / (dtMs / 1000.0)
        if (derivedSpeed > config.maxSpeedMps) return 0L
        val speed = reported ?: derivedSpeed
        if (!implausible) lastSpeed = SpeedSample(speed, fix.timeMs)
        if (speed < config.minSpeedMps) return 0L
        return (meters * 1000).roundToLong()
    }

    /** Forget the reference and the last speed sample, so the next fix only starts a new step. */
    fun reset() {
        last = null
        lastSpeed = null
    }
}
