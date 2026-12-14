package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertEquals

class ArrivalTimeTest {
    private val utc = FakeWallClock()

    @Test
    fun aTimeLaterTodayStaysToday() {
        val now = time(14, 32, 8)
        assertEquals(time(15, 0, 0), ArrivalTime.resolve(15 * 3600, now, utc))
    }

    @Test
    fun aTimeEarlierThanNowMeansTomorrow() {
        val now = time(14, 32, 8)
        assertEquals(time(13, 0, 0) + DAY_MS, ArrivalTime.resolve(13 * 3600, now, utc))
    }

    @Test
    fun theSameSecondAsNowCountsAsNow() {
        val now = time(14, 32, 8) + 700
        val arrival = ArrivalTime.resolve(14 * 3600 + 32 * 60 + 8, now, utc)
        assertEquals(time(14, 32, 8), arrival)
        assertEquals(0L, ArrivalTime.remainingSeconds(arrival, now))
    }

    @Test
    fun aTimeAfterMidnightSetBeforeMidnightIsTheNextDay() {
        val now = time(23, 50, 0)
        val arrival = ArrivalTime.resolve(10 * 60, now, utc)
        assertEquals(1200L, ArrivalTime.remainingSeconds(arrival, now))
    }

    @Test
    fun aPositiveUtcOffsetShiftsTheInstant() {
        val clock = FakeWallClock(offsetMillis = 3 * 3_600_000L)
        val now = time(11, 32, 8)   // 14:32:08 local
        val arrival = ArrivalTime.resolve(15 * 3600, now, clock)
        assertEquals(time(12, 0, 0), arrival)
        assertEquals(1672L, ArrivalTime.remainingSeconds(arrival, now))
    }

    @Test
    fun aNegativeUtcOffsetAcrossTheEpochDayStillWorks() {
        val clock = FakeWallClock(offsetMillis = -5 * 3_600_000L)
        val now = time(3, 0, 0)   // 22:00:00 the previous local day
        val arrival = ArrivalTime.resolve(23 * 3600, now, clock)
        assertEquals(time(4, 0, 0), arrival)
        assertEquals(3600L, ArrivalTime.remainingSeconds(arrival, now))
    }

    @Test
    fun overtimeIsNegativeAndStopsAtNinetyNineHours() {
        val arrival = time(15, 0, 0)
        assertEquals(-65L, ArrivalTime.remainingSeconds(arrival, time(15, 1, 5)))
        assertEquals(-ArrivalTime.MAX_OVERTIME_SECONDS, ArrivalTime.remainingSeconds(arrival, arrival + 400_000_000L))
    }

    @Test
    fun secondsOfDayIsReadInLocalTime() {
        val clock = FakeWallClock(offsetMillis = 3 * 3_600_000L)
        assertEquals(14 * 3600 + 32 * 60 + 8, ArrivalTime.secondsOfDay(time(11, 32, 8), clock))
        assertEquals(22 * 3600, ArrivalTime.secondsOfDay(time(3, 0, 0), FakeWallClock(offsetMillis = -5 * 3_600_000L)))
    }
}
