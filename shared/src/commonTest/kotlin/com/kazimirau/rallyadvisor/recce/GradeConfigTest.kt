package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GradeConfigTest {
    /** Dead zone 50 and bounds 60..100: every gap is 10, so hysteresis must be below 5. */
    private fun evenGaps(hysteresisDeg: Float) = GradeConfig(
        deadZoneDeg = 50f,
        gradeUpperBoundsDeg = listOf(60f, 70f, 80f, 90f, 100f),
        hysteresisDeg = hysteresisDeg,
    )

    @Test
    fun theDefaultsHaveASmallestGapOfThirty() {
        assertEquals(30f, LegacyConfig.smallestGapDeg)
    }

    @Test
    fun hysteresisJustBelowHalfTheSmallestGapIsAccepted() {
        assertEquals(4.9f, evenGaps(4.9f).hysteresisDeg)   // 9.8 < 10
    }

    @Test
    fun hysteresisOfExactlyHalfTheSmallestGapIsRejected() {
        assertFailsWith<IllegalArgumentException> { evenGaps(5f) }   // 10 < 10 is false
    }

    @Test
    fun hysteresisAboveHalfTheSmallestGapIsRejected() {
        assertFailsWith<IllegalArgumentException> { evenGaps(8f) }
    }

    @Test
    fun theGapBetweenTheDeadZoneAndTheFirstBoundCounts() {
        // Gaps: 40 -> 46 is 6, the others are 30.
        val bounds = listOf(46f, 76f, 106f, 136f, 166f)
        assertEquals(6f, GradeConfig(deadZoneDeg = 40f, gradeUpperBoundsDeg = bounds, hysteresisDeg = 2f).smallestGapDeg)
        assertFailsWith<IllegalArgumentException> {
            GradeConfig(deadZoneDeg = 40f, gradeUpperBoundsDeg = bounds, hysteresisDeg = 3f)   // 6 < 6 is false
        }
    }

    @Test
    fun wholeDegreeValuesBuildAConfigWithDefaultTimings() {
        val config = gradeConfigFromWholeDegrees(20, listOf(50, 100, 160, 250, 370), 6)
        assertNotNull(config)
        assertEquals(20f, config.deadZoneDeg)
        assertEquals(listOf(50f, 100f, 160f, 250f, 370f), config.gradeUpperBoundsDeg)
        assertEquals(6f, config.hysteresisDeg)
        assertEquals(LegacyConfig.peakResetMs, config.peakResetMs)
        assertEquals(LegacyConfig.staleAfterMs, config.staleAfterMs)
    }

    @Test
    fun invalidWholeDegreeValuesGiveNull() {
        assertNull(gradeConfigFromWholeDegrees(15, listOf(45, 40, 150, 240, 360), 5))   // not increasing
        assertNull(gradeConfigFromWholeDegrees(15, emptyList(), 5))                  // wrong count
        assertNull(gradeConfigFromWholeDegrees(5, listOf(45, 90, 150, 240, 360), 5))    // hysteresis not below the dead zone
        assertNull(gradeConfigFromWholeDegrees(50, listOf(60, 70, 80, 90, 100), 5))     // breaks the gap rule
        assertNull(gradeConfigFromWholeDegrees(-1, listOf(45, 90, 150, 240, 360), 0))   // negative dead zone
    }

    @Test
    fun twoGradesAreTheSmallestScale() {
        val config = GradeConfig(deadZoneDeg = 10f, gradeUpperBoundsDeg = listOf(50f), labels = listOf("OK", "SLOW"), hysteresisDeg = 4f)
        assertEquals(2, config.labels.size)
        assertEquals(40f, config.smallestGapDeg)
    }

    @Test
    fun twelveGradesAreTheLargestScale() {
        val bounds = (1..11).map { 20f + 10f * it }
        val config = GradeConfig(deadZoneDeg = 20f, gradeUpperBoundsDeg = bounds, hysteresisDeg = 4f)
        assertEquals(12, config.labels.size)
        assertEquals("12", config.labels.first())
        assertEquals("1", config.labels.last())
    }

    @Test
    fun oneGradeAndThirteenGradesAreRejected() {
        assertFailsWith<IllegalArgumentException> { GradeConfig(gradeUpperBoundsDeg = emptyList()) }
        val twelveBounds = (1..12).map { 20f + 10f * it }
        assertFailsWith<IllegalArgumentException> {
            GradeConfig(deadZoneDeg = 20f, gradeUpperBoundsDeg = twelveBounds, hysteresisDeg = 4f)
        }
    }

    @Test
    fun labelsMustMatchTheNumberOfGrades() {
        assertFailsWith<IllegalArgumentException> { GradeConfig(labels = listOf("a", "b")) }
        assertFailsWith<IllegalArgumentException> { GradeConfig(labels = listOf("1", "2", "3", "4", "5", "6", "7")) }
    }

    @Test
    fun labelsMustBeShortTrimmedAndUniqueIgnoringCase() {
        fun withLabels(vararg labels: String) = GradeConfig(labels = labels.toList())
        assertFailsWith<IllegalArgumentException> { withLabels("", "5", "4", "3", "2", "1") }
        assertFailsWith<IllegalArgumentException> { withLabels("ABCDE", "5", "4", "3", "2", "1") }
        assertFailsWith<IllegalArgumentException> { withLabels(" 6", "5", "4", "3", "2", "1") }
        assertFailsWith<IllegalArgumentException> { withLabels("6", "5", "4", "3", "2", "6") }
        assertFailsWith<IllegalArgumentException> { withLabels("a", "5", "4", "3", "2", "A") }
        assertEquals(listOf("FLAT", "a b", "H", "x", "5", "1"), withLabels("FLAT", "a b", "H", "x", "5", "1").labels)
    }

    @Test
    fun defaultLabelsCountDownFromTheNumberOfGrades() {
        assertEquals(listOf("6", "5", "4", "3", "2", "1"), LegacyConfig.labels)
        assertEquals(listOf("3", "2", "1"), GradeConfig(deadZoneDeg = 15f, gradeUpperBoundsDeg = listOf(45f, 90f)).labels)
    }
}
