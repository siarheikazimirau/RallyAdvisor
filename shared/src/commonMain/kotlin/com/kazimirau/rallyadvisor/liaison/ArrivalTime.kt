package com.kazimirau.rallyadvisor.liaison

object ArrivalTime {
    /** Overtime stops here so the display never needs more than two hour digits: 99:59:59. */
    const val MAX_OVERTIME_SECONDS = 99L * 3600 + 59 * 60 + 59

    private const val DAY_MS = 86_400_000L

    /**
     * The next occurrence, at or after the current second, of the local time of day [secondsOfDay], as an instant.
     * The offset at "now" is used for the whole day: a daylight-saving switch before the arrival is not handled.
     */
    fun resolve(secondsOfDay: Int, nowMillis: Long, clock: WallClock): Long {
        val offset = clock.utcOffsetMillis(nowMillis)
        val localNow = nowMillis + offset
        val candidate = localNow.floorDiv(DAY_MS) * DAY_MS + secondsOfDay * 1000L - offset
        val nowSecond = nowMillis.floorDiv(1000L) * 1000L
        return if (candidate < nowSecond) candidate + DAY_MS else candidate
    }

    /** Whole seconds from now to the arrival (negative after it), compared by whole seconds like the clock display. */
    fun remainingSeconds(arrivalMillis: Long, nowMillis: Long): Long =
        (arrivalMillis.floorDiv(1000L) - nowMillis.floorDiv(1000L)).coerceAtLeast(-MAX_OVERTIME_SECONDS)

    /** Local seconds since midnight of [millis]. */
    fun secondsOfDay(millis: Long, clock: WallClock): Int =
        ((millis + clock.utcOffsetMillis(millis)).floorDiv(1000L)).mod(86_400L).toInt()
}
