package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ClockTest {
    @Test
    fun monotonicClockNeverGoesBackwards() {
        val first = MonotonicClock.nowMs()
        val second = MonotonicClock.nowMs()
        assertTrue(second >= first)
    }

    @Test
    fun fakeClockReturnsTheTimeItWasSetTo() {
        val clock = FakeClock()
        clock.now = 42L
        assertEquals(42L, clock.nowMs())
    }
}
