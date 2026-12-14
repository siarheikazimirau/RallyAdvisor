package com.kazimirau.rallyadvisor.liaison

class FakeWallClock(var now: Long = 0L, private val offsetMillis: Long = 0L) : WallClock {
    override fun nowMillis(): Long = now
    override fun utcOffsetMillis(atMillis: Long): Long = offsetMillis
}

/** Milliseconds since the start of day 0 (1970-01-01 UTC) for the given time of day. */
fun time(h: Int, m: Int, s: Int): Long = (h * 3600L + m * 60 + s) * 1000

const val DAY_MS = 86_400_000L
