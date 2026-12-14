package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.liaison.WallClock
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970

object IosWallClock : WallClock {
    override fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

    // Asked at the given instant, so it honours daylight saving then and not now.
    override fun utcOffsetMillis(atMillis: Long): Long =
        NSTimeZone.localTimeZone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(atMillis / 1000.0)) * 1000L
}
