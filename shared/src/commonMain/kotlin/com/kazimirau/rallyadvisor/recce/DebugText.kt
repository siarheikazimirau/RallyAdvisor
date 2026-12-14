package com.kazimirau.rallyadvisor.recce

import kotlin.math.abs
import kotlin.math.roundToInt

fun formatDeg(value: Float): String {
    if (!value.isFinite()) return "n/a"
    val tenths = (value * 10f).roundToInt()
    val sign = if (tenths < 0) "-" else ""
    val a = abs(tenths)
    return "$sign${a / 10}.${a % 10}°"
}
