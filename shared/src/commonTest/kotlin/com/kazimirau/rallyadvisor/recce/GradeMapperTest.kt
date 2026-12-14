package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GradeMapperTest {
    private val exact = LegacyConfig.copy(hysteresisDeg = 0f)

    @Test
    fun mapsEveryBoundaryExactlyWithoutHysteresis() {
        val cases = listOf(
            0f to Grade.Neutral,
            14.9f to Grade.Neutral,
            15f to legacyGrade(6),
            44.9f to legacyGrade(6),
            45f to legacyGrade(5),
            89.9f to legacyGrade(5),
            90f to legacyGrade(4),
            149.9f to legacyGrade(4),
            150f to legacyGrade(3),
            239.9f to legacyGrade(3),
            240f to legacyGrade(2),
            359.9f to legacyGrade(2),
            360f to legacyGrade(1),
            1000f to legacyGrade(1),
        )
        for ((angle, expected) in cases) {
            for (sign in listOf(1f, -1f)) {
                assertEquals(expected, GradeMapper(exact).map(angle * sign), "angle=${angle * sign}")
            }
        }
    }

    @Test
    fun freshMapperJumpsStraightToTheRightGrade() {
        val mapper = GradeMapper(LegacyConfig)
        assertEquals(legacyGrade(5), mapper.map(-60f))
    }

    @Test
    fun hysteresisStopsFlickerOnTheWayUp() {
        val mapper = GradeMapper(LegacyConfig)
        assertEquals(legacyGrade(5), mapper.map(50f))   // 45 + 5 reached
        assertEquals(legacyGrade(5), mapper.map(44f))   // still inside the band
        assertEquals(legacyGrade(6), mapper.map(39f))   // below 45 - 5
        assertEquals(legacyGrade(6), mapper.map(46f))   // not yet 50
        assertEquals(legacyGrade(5), mapper.map(50f))
    }

    @Test
    fun hysteresisAppliesToTheDeadZoneToo() {
        val mapper = GradeMapper(LegacyConfig)
        assertEquals(Grade.Neutral, mapper.map(14f))
        assertEquals(Grade.Neutral, mapper.map(19f))
        assertEquals(legacyGrade(6), mapper.map(20f))
        assertEquals(legacyGrade(6), mapper.map(12f))
        assertEquals(Grade.Neutral, mapper.map(9f))
    }

    @Test
    fun resetReturnsToNeutralState() {
        val mapper = GradeMapper(LegacyConfig)
        mapper.map(200f)
        mapper.reset()
        assertEquals(Grade.Neutral, mapper.map(0f))
    }

    @Test
    fun customConfigIsUsed() {
        val config = GradeConfig(deadZoneDeg = 5f, gradeUpperBoundsDeg = listOf(10f, 20f, 30f, 40f, 50f), hysteresisDeg = 0f)
        assertEquals(legacyGrade(3), GradeMapper(config).map(35f))
    }

    @Test
    fun levelRejectsAnIndexOrCountOutsideTheScale() {
        assertFailsWith<IllegalArgumentException> { Grade.Level(index = -1, count = 6, label = "x") }
        assertFailsWith<IllegalArgumentException> { Grade.Level(index = 6, count = 6, label = "x") }
        assertFailsWith<IllegalArgumentException> { Grade.Level(index = 0, count = 1, label = "x") }
        assertFailsWith<IllegalArgumentException> { Grade.Level(index = 0, count = 13, label = "x") }
    }

    @Test
    fun configRejectsThresholdsThatAreNotIncreasing() {
        assertFailsWith<IllegalArgumentException> {
            GradeConfig(gradeUpperBoundsDeg = listOf(45f, 40f, 150f, 240f, 360f))
        }
        assertFailsWith<IllegalArgumentException> { GradeConfig(deadZoneDeg = 50f) }
    }

    @Test
    fun configRejectsHysteresisThatIsNotSmallerThanTheDeadZone() {
        assertFailsWith<IllegalArgumentException> { GradeConfig(deadZoneDeg = 5f, hysteresisDeg = 5f) }
        assertFailsWith<IllegalArgumentException> { GradeConfig(deadZoneDeg = 5f, hysteresisDeg = 8f) }
        assertFailsWith<IllegalArgumentException> { GradeConfig(deadZoneDeg = 0f, hysteresisDeg = 0f) }
    }

    @Test
    fun configRejectsWrongThresholdCountAndNegativeValues() {
        assertFailsWith<IllegalArgumentException> { GradeConfig(gradeUpperBoundsDeg = emptyList()) }
        assertFailsWith<IllegalArgumentException> { GradeConfig(hysteresisDeg = -1f) }
        assertFailsWith<IllegalArgumentException> { GradeConfig(peakResetMs = 0L) }
        assertFailsWith<IllegalArgumentException> { GradeConfig(staleAfterMs = 0L) }
    }

    @Test
    fun theLabelsOnlyChangeWhatIsShownNotTheLevelReached() {
        val reversed = exact.copy(labels = listOf("1", "2", "3", "4", "5", "6"))
        for (angle in listOf(0f, 20f, 60f, 100f, 200f, 300f, 500f)) {
            val a = GradeMapper(exact).map(angle)
            val b = GradeMapper(reversed).map(angle)
            if (a is Grade.Level && b is Grade.Level) {
                assertEquals(a.index, b.index, "angle=$angle")
                assertEquals(6, b.count)
                assertEquals((b.index + 1).toString(), b.label)
            } else {
                assertEquals(a, b, "angle=$angle")
            }
        }
    }

    @Test
    fun aTwoGradeScaleHasOneBound() {
        val config = GradeConfig(deadZoneDeg = 10f, gradeUpperBoundsDeg = listOf(50f), labels = listOf("OK", "SLOW"), hysteresisDeg = 0f)
        val mapper = GradeMapper(config)
        assertEquals(Grade.Neutral, mapper.map(5f))
        assertEquals(Grade.Level(0, 2, "OK"), mapper.map(10f))
        assertEquals(Grade.Level(0, 2, "OK"), mapper.map(49f))
        assertEquals(Grade.Level(1, 2, "SLOW"), mapper.map(50f))
        assertEquals(Grade.Level(1, 2, "SLOW"), mapper.map(900f))
    }

    @Test
    fun aTwelveGradeScaleReachesTheSharpestLevel() {
        val config = GradeConfig(deadZoneDeg = 20f, gradeUpperBoundsDeg = (1..11).map { 20f + 10f * it }, hysteresisDeg = 0f)
        assertEquals(Grade.Level(11, 12, "1"), GradeMapper(config).map(1000f))
        assertEquals(Grade.Level(0, 12, "12"), GradeMapper(config).map(20f))
    }
}
