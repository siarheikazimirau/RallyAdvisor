package com.kazimirau.rallyadvisor.recce

class FakeClock(var now: Long = 0L) : Clock {
    override fun nowMs(): Long = now
}
