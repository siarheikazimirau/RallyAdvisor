package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals

class DebugTextTest {
    @Test
    fun formatsDegreesWithOneDecimal() {
        assertEquals("12.3°", formatDeg(12.34f))
        assertEquals("0.0°", formatDeg(0f))
        assertEquals("-5.3°", formatDeg(-5.26f))
        assertEquals("0.0°", formatDeg(-0.04f))
        assertEquals("540.0°", formatDeg(540f))
    }

    @Test
    fun nonFiniteDegreesShowAsNotAvailable() {
        assertEquals("n/a", formatDeg(Float.NaN))
        assertEquals("n/a", formatDeg(Float.POSITIVE_INFINITY))
        assertEquals("n/a", formatDeg(Float.NEGATIVE_INFINITY))
    }
}
