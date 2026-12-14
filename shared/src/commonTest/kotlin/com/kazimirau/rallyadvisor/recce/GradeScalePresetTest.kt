package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class GradeScalePresetTest {
    private val six = listOf(GradeScalePreset.ONE_TO_SIX, GradeScalePreset.SIX_TO_ONE)
    private val nine = listOf(GradeScalePreset.ONE_TO_NINE, GradeScalePreset.NINE_TO_ONE)

    @Test
    fun eachPresetBuildsAValidConfigWithItsTitle() {
        assertEquals(listOf("1 to 6", "6 to 1", "1 to 9", "9 to 1"), GradeScalePreset.entries.map { it.title })
        for (preset in GradeScalePreset.entries) {
            val config = preset.config()
            assertEquals(preset.labels, config.labels, preset.title)
            assertEquals(1000L, config.peakResetMs, preset.title)
            assertEquals(500L, config.staleAfterMs, preset.title)
        }
    }

    @Test
    fun theDefaultConfigIsTheOneToSixPreset() {
        assertEquals(GradeScalePreset.ONE_TO_SIX.config(), GradeConfig())
    }

    @Test
    fun theSixGradePresetsUseTheAgreedNumbers() {
        for (preset in six) {
            val config = preset.config()
            assertEquals(10f, config.deadZoneDeg, preset.title)
            assertEquals(listOf(20f, 33f, 55f, 90f, 140f), config.gradeUpperBoundsDeg, preset.title)
            assertEquals(4f, config.hysteresisDeg, preset.title)
        }
    }

    @Test
    fun theNineGradePresetsUseTheAgreedNumbers() {
        for (preset in nine) {
            val config = preset.config()
            assertEquals(10f, config.deadZoneDeg, preset.title)
            assertEquals(listOf(16f, 22f, 30f, 41f, 55f, 75f, 103f, 140f), config.gradeUpperBoundsDeg, preset.title)
            assertEquals(2f, config.hysteresisDeg, preset.title)
        }
    }

    @Test
    fun labelsRunFromTheMildestGradeToTheSharpest() {
        assertEquals(listOf("6", "5", "4", "3", "2", "1"), GradeScalePreset.ONE_TO_SIX.labels)
        assertEquals(listOf("1", "2", "3", "4", "5", "6"), GradeScalePreset.SIX_TO_ONE.labels)
        assertEquals(listOf("9", "8", "7", "6", "5", "4", "3", "2", "1"), GradeScalePreset.ONE_TO_NINE.labels)
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9"), GradeScalePreset.NINE_TO_ONE.labels)
    }

    @Test
    fun theMirroredPresetsShareTheirAnglesAndReverseTheLabels() {
        for ((a, b) in listOf(six[0] to six[1], nine[0] to nine[1])) {
            assertEquals(a.boundsDeg, b.boundsDeg)
            assertEquals(a.deadZoneDeg, b.deadZoneDeg)
            assertEquals(a.hysteresisDeg, b.hysteresisDeg)
            assertEquals(a.labels, b.labels.reversed())
        }
    }

    @Test
    fun theSameAngleReachesTheSameLevelOnMirroredPresets() {
        val a = GradeScalePreset.ONE_TO_SIX.config()
        val b = GradeScalePreset.SIX_TO_ONE.config()
        for (angle in listOf(0f, 9f, 12f, 25f, 40f, 60f, 100f, 150f, 400f)) {
            val x = GradeMapper(a).map(angle)
            val y = GradeMapper(b).map(angle)
            if (x is Grade.Level && y is Grade.Level) {
                assertEquals(x.index, y.index, "angle=$angle")
                assertEquals(6, y.count)
                assertEquals(x.label, b.labels[5 - y.index], "angle=$angle: the labels are mirrored")
            } else {
                assertEquals(x, y, "angle=$angle")
            }
        }
        // The sharpest turn is the last level; on 6 to 1 it is labelled "6".
        assertEquals(Grade.Level(5, 6, "6"), GradeMapper(b).map(500f))
        assertEquals(Grade.Level(5, 6, "1"), GradeMapper(a).map(500f))
    }

    @Test
    fun matchingFindsAPresetOnlyOnAnExactMatch() {
        for (preset in GradeScalePreset.entries) assertEquals(preset, GradeScalePreset.matching(preset.config()))
        val base = GradeScalePreset.ONE_TO_SIX.config()
        assertNull(GradeScalePreset.matching(base.copy(hysteresisDeg = 3f)))
        assertNull(GradeScalePreset.matching(base.copy(labels = listOf("6", "5", "4", "3", "2", "X"))))
        assertNull(GradeScalePreset.matching(base.copy(gradeUpperBoundsDeg = listOf(20f, 33f, 55f, 90f, 141f))))
        assertNull(GradeScalePreset.matching(base.copy(deadZoneDeg = 11f)))
    }

    @Test
    fun theHysteresisOfEachPresetIsTheLargestTheRuleAllows() {
        val nineConfig = GradeScalePreset.ONE_TO_NINE.config()
        assertEquals(6f, nineConfig.smallestGapDeg)
        assertFailsWith<IllegalArgumentException> { nineConfig.copy(hysteresisDeg = 3f) }
        val sixConfig = GradeScalePreset.ONE_TO_SIX.config()
        assertEquals(10f, sixConfig.smallestGapDeg)
        assertFailsWith<IllegalArgumentException> { sixConfig.copy(hysteresisDeg = 5f) }
    }
}
