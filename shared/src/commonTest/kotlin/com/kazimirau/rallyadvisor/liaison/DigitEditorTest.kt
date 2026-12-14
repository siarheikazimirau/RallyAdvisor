package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertEquals

class DigitEditorTest {
    @Test
    fun anOdometerEditorStartsFromTheValue() {
        assertEquals(listOf(1, 2, 3, 4, 5), DigitEditor.odometer(12345).digits)
        assertEquals(listOf(0, 0, 0, 0, 7), DigitEditor.odometer(7).digits)
    }

    @Test
    fun upWrapsFromNineToZeroWithoutCarry() {
        assertEquals(listOf(1, 2, 3, 9, 0), DigitEditor.odometer(12399).up(4).digits)
    }

    @Test
    fun downWrapsFromZeroToNineWithoutBorrow() {
        assertEquals(listOf(1, 2, 3, 0, 9), DigitEditor.odometer(12300).down(4).digits)
    }

    @Test
    fun anArrowChangesOnlyItsOwnCell() {
        assertEquals(listOf(2, 2, 3, 4, 5), DigitEditor.odometer(12345).up(0).digits)
        assertEquals(22345, DigitEditor.odometer(12345).up(0).asNumber)
    }

    @Test
    fun resetSetsAllCellsToZero() {
        assertEquals(listOf(0, 0, 0, 0, 0), DigitEditor.odometer(12345).reset().digits)
    }

    @Test
    fun aTimeEditorHoldsHhMmSs() {
        assertEquals(listOf(1, 5, 0, 0, 0, 0), DigitEditor.time(15 * 3600).digits)
        assertEquals(14 * 3600 + 32 * 60 + 8, DigitEditor.time(14 * 3600 + 32 * 60 + 8).secondsOfDay)
    }

    @Test
    fun hourTensAtTwoLimitsHourUnitsToThree() {
        // 15 -> tens up -> 25 is not a time: the units are clamped to 3
        assertEquals(listOf(2, 3, 0, 0, 0, 0), DigitEditor.time(15 * 3600).up(0).digits)
        // tens 2: units wrap 3 -> 0 on the way up and 0 -> 3 on the way down
        assertEquals(listOf(2, 0, 0, 0, 0, 0), DigitEditor.time(23 * 3600).up(1).digits)
        assertEquals(listOf(2, 3, 0, 0, 0, 0), DigitEditor.time(20 * 3600).down(1).digits)
        // tens 1: units go to 9
        assertEquals(listOf(1, 9, 0, 0, 0, 0), DigitEditor.time(10 * 3600).down(1).digits)
        // tens down from 0 wraps to 2 and clamps the units
        assertEquals(listOf(2, 3, 0, 0, 0, 0), DigitEditor.time(5 * 3600).down(0).digits)
    }

    @Test
    fun minuteAndSecondTensStopAtFive() {
        assertEquals(listOf(0, 0, 5, 0, 0, 0), DigitEditor.time(0).down(2).digits)
        assertEquals(listOf(0, 0, 0, 0, 0, 0), DigitEditor.time(50 * 60).up(2).digits)
        assertEquals(listOf(0, 0, 0, 0, 5, 0), DigitEditor.time(0).down(4).digits)
    }
}
