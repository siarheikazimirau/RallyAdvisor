package com.kazimirau.rallyadvisor.recce

import kotlin.time.TimeSource

fun interface Clock {
    fun nowMs(): Long
}

object MonotonicClock : Clock {
    private val origin = TimeSource.Monotonic.markNow()

    override fun nowMs(): Long = origin.elapsedNow().inWholeMilliseconds
}
