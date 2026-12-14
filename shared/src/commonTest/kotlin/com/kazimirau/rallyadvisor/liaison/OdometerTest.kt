package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertEquals

class OdometerTest {
    @Test
    fun smallStepsAccumulateInsteadOfBeingRoundedAway() {
        var odometer = Odometer()
        repeat(3) { odometer = odometer.add(4_000) }   // 3 x 4 m
        assertEquals(1, odometer.hundredths)           // 12 m = one hundredth of a km
        assertEquals("0.01", odometer.display())
    }

    @Test
    fun displayShowsTwoDecimalsWithADot() {
        assertEquals("0.00", Odometer().display())
        assertEquals("0.05", Odometer.fromHundredths(5).display())
        assertEquals("123.45", Odometer.fromHundredths(12345).display())
        assertEquals("999.99", Odometer.fromHundredths(99_999).display())
    }

    @Test
    fun countingPastNineNineNineDotNineNineWrapsToZero() {
        assertEquals("0.00", Odometer.fromHundredths(99_999).add(10_000).display())
        assertEquals(Odometer(5_000), Odometer.fromHundredths(99_999).add(15_000))   // 999.99 km + 15 m
    }

    @Test
    fun aNegativeStepIsIgnored() {
        assertEquals(Odometer(7_000), Odometer(7_000).add(-500))
    }

    @Test
    fun fromHundredthsClampsIntoRange() {
        assertEquals(99_999, Odometer.fromHundredths(250_000).hundredths)
        assertEquals(0, Odometer.fromHundredths(-4).hundredths)
    }

    @Test
    fun oneMileIsOneHundredHundredthsOfAMile() {
        assertEquals("1.00", Odometer(1_609_344).display(DistanceUnit.Mi))
        assertEquals("1.60", Odometer(1_609_344).display())
    }

    @Test
    fun milesRoundDown() {
        assertEquals("0.62", Odometer(1_000_000).display(DistanceUnit.Mi))
    }

    @Test
    fun fromHundredthsInMiles() {
        assertEquals(Odometer(1_609_344), Odometer.fromHundredths(100, DistanceUnit.Mi))
    }

    @Test
    fun milesInTheEditorRangeClampJustUnderTheWrap() {
        val odometer = Odometer.fromHundredths(99_999, DistanceUnit.Mi)
        assertEquals(Odometer(999_999_999), odometer)
        assertEquals("621.37", odometer.display(DistanceUnit.Mi))
    }

    @Test
    fun whatIsTypedInMilesReadsBackTheSame() {
        for (h in 0..62_137) assertEquals(h, Odometer.fromHundredths(h, DistanceUnit.Mi).hundredthsIn(DistanceUnit.Mi), "h=$h")
        for (h in 0..99_999 step 7) assertEquals(h, Odometer.fromHundredths(h).hundredthsIn(DistanceUnit.Km), "h=$h")
    }
}
