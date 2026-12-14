package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals

class PeakHoldTest {
    private val clock = FakeClock()
    private val peak = PeakHold(LegacyConfig, clock)

    private fun at(ms: Long, live: Grade): Grade {
        clock.now = ms
        return peak.update(live)
    }

    @Test
    fun startsNeutral() {
        assertEquals(Grade.Neutral, at(0, Grade.Neutral))
    }

    @Test
    fun holdsTheMostSevereGrade() {
        assertEquals(legacyGrade(5), at(0, legacyGrade(5)))
        assertEquals(legacyGrade(3), at(10, legacyGrade(3)))
        assertEquals(legacyGrade(3), at(20, legacyGrade(4)))
    }

    @Test
    fun doesNotResetOnABriefStraight() {
        at(0, legacyGrade(3))
        at(100, Grade.Neutral)
        assertEquals(legacyGrade(3), at(600, Grade.Neutral))
        assertEquals(legacyGrade(3), at(700, legacyGrade(5)))   // back in a turn: the straight timer restarts
        at(800, Grade.Neutral)
        assertEquals(legacyGrade(3), at(1700, Grade.Neutral))  // only 900 ms straight
        assertEquals(Grade.Neutral, at(1800, Grade.Neutral))  // 1000 ms straight
    }

    @Test
    fun resetsAfterPeakResetMsNearStraight() {
        at(0, legacyGrade(3))
        at(100, Grade.Neutral)
        assertEquals(legacyGrade(3), at(1099, Grade.Neutral))
        assertEquals(Grade.Neutral, at(1100, Grade.Neutral))
    }

    @Test
    fun acceptsAMilderTurnAfterTheReset() {
        at(0, legacyGrade(2))
        at(100, Grade.Neutral)
        at(1100, Grade.Neutral)
        assertEquals(legacyGrade(5), at(1200, legacyGrade(5)))
    }

    @Test
    fun resetClearsThePeakImmediately() {
        at(0, legacyGrade(2))
        peak.reset()
        assertEquals(Grade.Neutral, at(10, Grade.Neutral))
    }

    @Test
    fun theSharpestLevelWinsWhateverTheLabelsSay() {
        // A scale labelled the other way round: "1" is the mildest turn and "6" the sharpest.
        val mild = Grade.Level(index = 0, count = 6, label = "1")
        val middle = Grade.Level(index = 3, count = 6, label = "4")
        val sharp = Grade.Level(index = 5, count = 6, label = "6")
        assertEquals(middle, at(0, middle))
        assertEquals(middle, at(10, mild))
        assertEquals(sharp, at(20, sharp))
        assertEquals(sharp, at(30, middle))
    }
}
