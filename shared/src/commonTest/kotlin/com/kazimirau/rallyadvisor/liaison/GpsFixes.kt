package com.kazimirau.rallyadvisor.liaison

/** Fix number [i] of a track going north at 0.0001 degrees (about 11.12 m) per second. */
fun testFix(
    i: Int,
    lat: Double = i * 0.0001,
    accuracy: Float = 5f,
    speed: Float? = null,
    timeMs: Long = i * 1000L,
): GpsFix = GpsFix(timeMs = timeMs, latitude = lat, longitude = 10.0, accuracyM = accuracy, speedMps = speed)
