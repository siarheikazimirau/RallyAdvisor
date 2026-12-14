package com.kazimirau.rallyadvisor.liaison

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DistanceTrackerTest {
    private val tracker = DistanceTracker()

    @Test
    fun aStraightTrackAddsItsLength() {
        var total = 0L
        for (i in 0..9) total += tracker.onFix(testFix(i))   // 9 steps of 0.0001 degrees
        // 0.0009 degrees of latitude is 100.075 m on a 6371 km sphere
        assertTrue(abs(total - 100_075) <= 100, "total was $total mm")
    }

    @Test
    fun theFirstFixAddsNothing() {
        assertEquals(0L, tracker.onFix(testFix(0)))
    }

    @Test
    fun aFixWorseThanTheAccuracyLimitIsDroppedAndDoesNotMoveTheReference() {
        tracker.onFix(testFix(0))
        assertEquals(0L, tracker.onFix(testFix(1, accuracy = 30f)))
        // the next good fix measures from fix 0, two seconds earlier: still a normal step
        val step = tracker.onFix(testFix(2))
        assertTrue(abs(step - 22_239) <= 100, "step was $step mm")
    }

    @Test
    fun theDefaultAccuracyLimitIsTwentyFiveMetres() {
        assertEquals(25f, GpsFilterConfig().maxAccuracyM)
    }

    @Test
    fun theDefaultMinimumSpeedIsHalfAMetrePerSecond() {
        assertEquals(0.5f, GpsFilterConfig().minSpeedMps)
    }

    @Test
    fun aFixOfExactlyTwentyFiveMetresIsAcceptedAndOneJustOverIsDropped() {
        tracker.onFix(testFix(0))
        assertTrue(tracker.onFix(testFix(1, accuracy = 25f)) > 0)       // at the limit: counts
        assertEquals(0L, tracker.onFix(testFix(2, accuracy = 25.5f)))   // over it: dropped, the reference stays fix 1
        val step = tracker.onFix(testFix(3))
        assertTrue(abs(step - 22_239) <= 100, "step was $step mm")      // measured from fix 1, two seconds earlier
    }

    @Test
    fun aFixOfTwentyMetresIsAcceptedThoughTheTenMetreLimitDroppedIt() {
        tracker.onFix(testFix(0))
        assertTrue(tracker.onFix(testFix(1, accuracy = 20f)) > 0)
    }

    @Test
    fun aReportedSpeedOfHalfAMetrePerSecondCountsAndBelowItDoesNot() {
        tracker.onFix(testFix(0))
        assertTrue(tracker.onFix(testFix(1, speed = 0.5f)) > 0)     // at the limit: counts
        assertTrue(tracker.onFix(testFix(2, speed = 0.8f)) > 0)     // between 0.5 and 1 m/s: counted now, dropped before
        assertEquals(0L, tracker.onFix(testFix(3, speed = 0.4f)))   // below the limit: dropped as drift
    }

    @Test
    fun driftWhileStationaryIsIgnored() {
        tracker.onFix(testFix(0, speed = 0.2f))
        assertEquals(0L, tracker.onFix(testFix(1, lat = 0.00004, speed = 0.3f)))   // 4.4 m of drift at 0.3 m/s
        assertEquals(0L, tracker.onFix(testFix(2, lat = 0.00004)))                   // no movement at all
    }

    @Test
    fun aJumpOverSeventyMetresPerSecondIsDropped() {
        tracker.onFix(testFix(0))
        assertEquals(0L, tracker.onFix(testFix(1, lat = 0.01)))   // about 1.1 km in one second
    }

    @Test
    fun aGapOverTenSecondsIsNotBridged() {
        tracker.onFix(testFix(0))
        assertEquals(0L, tracker.onFix(testFix(11, lat = 0.0011, timeMs = 11_000)))   // 11 s later
        // the new fix is the new reference: the next step counts again
        assertTrue(tracker.onFix(testFix(12, lat = 0.0012, timeMs = 12_000)) > 0)
    }

    @Test
    fun aGapOfExactlyTenSecondsIsStillBridged() {
        tracker.onFix(testFix(0))
        assertTrue(tracker.onFix(testFix(10, lat = 0.0010, timeMs = 10_000)) > 0)
    }

    @Test
    fun resetForgetsTheReferenceSoTheNextFixAddsNothing() {
        tracker.onFix(testFix(0))
        tracker.reset()
        assertEquals(0L, tracker.onFix(testFix(1)))
    }

    @Test
    fun aFixThatGoesBackInTimeAddsNothingAndKeepsTheReference() {
        tracker.onFix(testFix(5))
        assertEquals(0L, tracker.onFix(testFix(4)))
        // the reference is still fix 5, so fix 6 is a normal step
        assertTrue(abs(tracker.onFix(testFix(6)) - 11_119) <= 50)
    }

    // The bad fixes below are stamped 11 s after fix 0. If one of them were accepted as the reference, the normal
    // fix at 1 s would be out of order and add nothing, so a counted step proves the reference did not move.

    @Test
    fun aNonFiniteOrOutOfRangeLatitudeOrLongitudeIsIgnoredAndDoesNotMoveTheReference() {
        val bad = listOf(
            testFix(1, lat = Double.NaN, timeMs = 11_000),
            testFix(1, lat = Double.POSITIVE_INFINITY, timeMs = 11_000),
            testFix(1, lat = 91.0, timeMs = 11_000),
            testFix(1, lat = 0.0001, timeMs = 11_000).copy(longitude = Double.POSITIVE_INFINITY),
            testFix(1, lat = 0.0001, timeMs = 11_000).copy(longitude = 181.0),
        )
        for (fix in bad) {
            val t = DistanceTracker()
            t.onFix(testFix(0))
            assertEquals(0L, t.onFix(fix), "fix $fix")
            assertTrue(abs(t.onFix(testFix(1)) - 11_119) <= 100, "after $fix")
        }
    }

    @Test
    fun aNanAccuracyIsIgnoredAndDoesNotMoveTheReference() {
        tracker.onFix(testFix(0))
        assertEquals(0L, tracker.onFix(testFix(11, lat = 0.0011, accuracy = Float.NaN, timeMs = 11_000)))
        assertTrue(abs(tracker.onFix(testFix(1)) - 11_119) <= 100)
    }

    @Test
    fun aNanReportedSpeedFallsBackToTheDerivedSpeed() {
        tracker.onFix(testFix(0))
        assertTrue(abs(tracker.onFix(testFix(1, speed = Float.NaN)) - 11_119) <= 100)
    }

    @Test
    fun aDuplicateTimestampAddsNothingAndKeepsTheReference() {
        tracker.onFix(testFix(0))
        assertEquals(0L, tracker.onFix(testFix(1, timeMs = 0L)))
        // the reference is still fix 0, two seconds earlier: a 22.24 m step, not 11.12 m
        assertTrue(abs(tracker.onFix(testFix(2)) - 22_239) <= 100)
    }

    // --- speed samples ---

    @Test
    fun theReportedSpeedIsRecordedWithTheFixTime() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(1, speed = 5f))
        assertEquals(SpeedSample(5.0, 1_000L), tracker.lastSpeed)
    }

    @Test
    fun theFirstFixRecordsItsReportedSpeedButNothingWithoutOne() {
        tracker.onFix(testFix(0))
        assertNull(tracker.lastSpeed)
        val t = DistanceTracker()
        t.onFix(testFix(0, speed = 3f))
        assertEquals(SpeedSample(3.0, 0L), t.lastSpeed)
    }

    @Test
    fun withoutAReportedSpeedTheSpeedIsDerivedFromThePreviousFix() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(2))   // 22.24 m in 2 s
        val sample = tracker.lastSpeed!!
        assertEquals(2_000L, sample.timeMs)
        assertTrue(abs(sample.speedMps - 11.12) < 0.05, "speed ${sample.speedMps}")
    }

    @Test
    fun aNanReportedSpeedFallsBackToTheDerivedSpeedInTheSample() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(1, speed = Float.NaN))
        val sample = tracker.lastSpeed!!
        assertTrue(abs(sample.speedMps - 11.12) < 0.05, "speed ${sample.speedMps}")
    }

    @Test
    fun aSlowSpeedIsStillRecordedSoTheScreenCanShowZero() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(1, lat = 0.00001, speed = 0.2f))
        assertEquals(SpeedSample(0.2f.toDouble(), 1_000L), tracker.lastSpeed)
    }

    @Test
    fun anOutOfOrderFixRecordsNoSpeedAndClearsTheLastSample() {
        tracker.onFix(testFix(5, speed = 3f))
        assertEquals(SpeedSample(3.0, 5_000L), tracker.lastSpeed)
        tracker.onFix(testFix(4, speed = 9f))
        assertNull(tracker.lastSpeed)   // lastSpeed describes the latest call only
    }

    @Test
    fun aDuplicateTimestampRecordsNoSpeedAndClearsTheLastSample() {
        tracker.onFix(testFix(5, speed = 3f))
        tracker.onFix(testFix(5, speed = 3f))
        assertNull(tracker.lastSpeed)
    }

    @Test
    fun aFixThatCountsFollowedByOneThatIsDroppedLeavesNoSample() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(1, speed = 5f))
        assertEquals(SpeedSample(5.0, 1_000L), tracker.lastSpeed)
        tracker.onFix(testFix(2, accuracy = 40f, speed = 5f))
        assertNull(tracker.lastSpeed)
    }

    @Test
    fun aReportedSpeedOverTheMaximumRecordsNoSpeed() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(1, speed = 200f))
        assertNull(tracker.lastSpeed)
        val first = DistanceTracker()
        first.onFix(testFix(0, speed = 200f))
        assertNull(first.lastSpeed)
        tracker.onFix(testFix(30, lat = 0.0030, timeMs = 30_000, speed = 200f))   // after a gap
        assertNull(tracker.lastSpeed)
    }

    @Test
    fun aReportedSpeedOfExactlyTheMaximumIsRecorded() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(1, speed = 70f))
        assertEquals(SpeedSample(70.0, 1_000L), tracker.lastSpeed)
    }

    @Test
    fun aJumpRecordsNoSpeedEvenWithAReportedOne() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(1, lat = 0.01, speed = 5f))   // 1.1 km in 1 s
        assertNull(tracker.lastSpeed)
    }

    @Test
    fun fixesWithBadAccuracyOrCoordinatesRecordNoSpeed() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(1, accuracy = 30f, speed = 5f))
        assertNull(tracker.lastSpeed)
        tracker.onFix(testFix(1, accuracy = Float.NaN, speed = 5f))
        assertNull(tracker.lastSpeed)
        tracker.onFix(testFix(1, lat = 91.0, speed = 5f))
        assertNull(tracker.lastSpeed)
        tracker.onFix(testFix(1, lat = Double.NaN, speed = 5f))
        assertNull(tracker.lastSpeed)
    }

    @Test
    fun afterAGapOverTheLimitOnlyAReportedSpeedIsRecorded() {
        tracker.onFix(testFix(0))
        tracker.onFix(testFix(11, lat = 0.0011, timeMs = 11_000))   // derived speed is not trusted across a gap
        assertNull(tracker.lastSpeed)
        tracker.onFix(testFix(23, lat = 0.0012, timeMs = 23_000, speed = 4f))
        assertEquals(SpeedSample(4.0, 23_000L), tracker.lastSpeed)
    }

    @Test
    fun resetForgetsTheLastSpeed() {
        tracker.onFix(testFix(0, speed = 3f))
        tracker.reset()
        assertNull(tracker.lastSpeed)
    }
}
