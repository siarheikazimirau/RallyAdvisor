package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals

class AnglesTest {
    @Test
    fun wrapsIntoMinus180ExclusiveToPlus180Inclusive() {
        assertEquals(0f, wrapDegrees(0f))
        assertEquals(0f, wrapDegrees(360f))
        assertEquals(-170f, wrapDegrees(190f))
        assertEquals(170f, wrapDegrees(-190f))
        assertEquals(180f, wrapDegrees(180f))
        assertEquals(180f, wrapDegrees(-180f))
        assertEquals(180f, wrapDegrees(540f))
        assertEquals(10f, wrapDegrees(-710f))
    }
}
