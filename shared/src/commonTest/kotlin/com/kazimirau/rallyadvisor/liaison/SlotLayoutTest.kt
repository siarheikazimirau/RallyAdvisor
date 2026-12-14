package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SlotLayoutTest {
    private val o1 = SlotType.Odometer1
    private val o2 = SlotType.Odometer2
    private val speed = SlotType.Speed

    @Test
    fun defaultOrderIsOdometer1Odometer2Speed() {
        assertEquals(listOf(o1, o2, speed), SlotLayout().slots)
    }

    @Test
    fun choosingAnotherTypeSwapsItWithItsHolder() {
        assertEquals(listOf(o2, o1, speed), SlotLayout().choose(0, o2).slots)
        assertEquals(listOf(speed, o2, o1), SlotLayout().choose(2, o1).slots)
        assertEquals(listOf(o1, speed, o2), SlotLayout().choose(1, speed).slots)
    }

    @Test
    fun choosingTheCurrentTypeChangesNothing() {
        assertEquals(SlotLayout(), SlotLayout().choose(1, o2))
    }

    @Test
    fun everyChoiceKeepsAPermutation() {
        var layout = SlotLayout()
        for (step in 0 until 20) {
            layout = layout.choose(step % 3, SlotType.entries[(step * 2 + 1) % 3])
            assertEquals(3, layout.slots.toSet().size)
        }
    }

    @Test
    fun theConstructorRejectsAnythingButAPermutation() {
        assertFailsWith<IllegalArgumentException> { SlotLayout(listOf(speed, speed, o1)) }
        assertFailsWith<IllegalArgumentException> { SlotLayout(listOf(speed)) }
    }

    @Test
    fun encodeAndDecodeRoundTripForEveryOrder() {
        assertEquals("odometer1,odometer2,speed", SlotLayout().encode())
        val all = listOf(
            listOf(o1, o2, speed), listOf(o1, speed, o2), listOf(o2, o1, speed),
            listOf(o2, speed, o1), listOf(speed, o1, o2), listOf(speed, o2, o1),
        )
        for (order in all) assertEquals(SlotLayout(order), SlotLayout.decode(SlotLayout(order).encode()))
    }

    @Test
    fun decodeGivesTheDefaultForDamagedText() {
        val damaged = listOf(
            null, "", "speed,speed,odometer1", "odometer1,odometer2", "odometer1,odometer2,speed,speed",
            "odometer1,odometer2,clock", "speed, odometer1, odometer2",
        )
        for (text in damaged) assertEquals(SlotLayout(), SlotLayout.decode(text), "text=$text")
    }
}
