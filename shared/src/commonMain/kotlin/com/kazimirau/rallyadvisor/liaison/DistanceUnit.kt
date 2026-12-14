package com.kazimirau.rallyadvisor.liaison

/**
 * The unit the trip meters and the speed are shown in. Distance is always stored in millimetres; [mmPerUnit] is the
 * length of one unit in millimetres and [speedPerMps] turns metres per second into km/h or mph.
 */
enum class DistanceUnit(val mmPerUnit: Long, val speedPerMps: Double) {
    Km(1_000_000L, 3.6),
    Mi(1_609_344L, 3600.0 / 1609.344),
}
