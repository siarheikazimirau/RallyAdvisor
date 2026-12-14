package com.kazimirau.rallyadvisor.liaison

/** The time of day on the wall. Separate from the monotonic [com.kazimirau.rallyadvisor.recce.Clock] used for intervals. */
interface WallClock {
    /** Milliseconds since 1970-01-01 UTC. */
    fun nowMillis(): Long

    /** Local time minus UTC, in milliseconds, at the instant [atMillis]. */
    fun utcOffsetMillis(atMillis: Long): Long
}
