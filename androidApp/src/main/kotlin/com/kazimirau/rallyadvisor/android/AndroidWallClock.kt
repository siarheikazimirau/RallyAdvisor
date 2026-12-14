package com.kazimirau.rallyadvisor.android

import com.kazimirau.rallyadvisor.liaison.WallClock
import java.util.TimeZone

object AndroidWallClock : WallClock {
    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun utcOffsetMillis(atMillis: Long): Long = TimeZone.getDefault().getOffset(atMillis).toLong()
}
