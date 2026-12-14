package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertEquals

class TimeFormatTest {
    @Test
    fun formatsATimeOfDay() {
        assertEquals("00:00:00", formatTimeOfDay(0))
        assertEquals("14:32:08", formatTimeOfDay(14 * 3600 + 32 * 60 + 8))
    }

    @Test
    fun formatsTheClockInLocalTime() {
        assertEquals("14:32:08", formatClock(time(11, 32, 8), FakeWallClock(offsetMillis = 3 * 3_600_000L)))
    }

    @Test
    fun formatsDurationsWithASignForOvertime() {
        assertEquals("00:27:52", formatDuration(1672))
        assertEquals("00:00:00", formatDuration(0))
        assertEquals("-00:01:05", formatDuration(-65))
        assertEquals("-99:59:59", formatDuration(-ArrivalTime.MAX_OVERTIME_SECONDS))
    }

    @Test
    fun noTimeIsThreeDashPairs() {
        assertEquals("--:--:--", NO_TIME)
    }
}
