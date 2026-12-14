package com.kazimirau.rallyadvisor.liaison

const val NO_TIME = "--:--:--"

private fun two(value: Long): String = value.toString().padStart(2, '0')

fun formatTimeOfDay(secondsOfDay: Int): String =
    "${two(secondsOfDay / 3600L)}:${two(secondsOfDay % 3600 / 60L)}:${two(secondsOfDay % 60L)}"

fun formatClock(nowMillis: Long, clock: WallClock): String = formatTimeOfDay(ArrivalTime.secondsOfDay(nowMillis, clock))

/** `HH:MM:SS`, with a leading `-` for a negative duration. */
fun formatDuration(seconds: Long): String {
    val sign = if (seconds < 0) "-" else ""
    val a = if (seconds < 0) -seconds else seconds
    return "$sign${two(a / 3600)}:${two(a % 3600 / 60)}:${two(a % 60)}"
}
