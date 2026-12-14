package com.kazimirau.rallyadvisor.recce

/** Maps any angle to the equivalent one in (-180, 180]. */
fun wrapDegrees(deg: Float): Float {
    var r = deg % 360f
    if (r > 180f) r -= 360f else if (r <= -180f) r += 360f
    return r
}
