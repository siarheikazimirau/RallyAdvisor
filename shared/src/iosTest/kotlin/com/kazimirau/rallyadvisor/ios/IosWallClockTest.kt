package com.kazimirau.rallyadvisor.ios

import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IosWallClockTest {
    @Test
    fun now_is_close_to_the_system_clock() {
        val system = (NSDate().timeIntervalSince1970 * 1000).toLong()
        assertTrue(abs(IosWallClock.nowMillis() - system) < 5_000)
    }

    @Test
    fun utc_offset_follows_the_time_zone_in_january_and_july() {
        for (seconds in listOf(1_704_067_200.0, 1_719_792_000.0)) {
            val expected = NSTimeZone.localTimeZone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(seconds)) * 1000L
            assertEquals(expected, IosWallClock.utcOffsetMillis((seconds * 1000).toLong()))
        }
    }

    @Test
    fun the_orientation_source_can_be_collected_without_throwing() = runBlocking {
        // The simulator has no gyroscope: the flow is empty or yields; either way nothing is thrown.
        withTimeoutOrNull(1_000) { IosOrientationSource().samples().firstOrNull() }
        Unit
    }
}
