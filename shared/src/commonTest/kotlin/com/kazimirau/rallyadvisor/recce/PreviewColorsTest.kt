package com.kazimirau.rallyadvisor.recce

import androidx.compose.ui.graphics.toArgb
import kotlin.test.Test
import kotlin.test.assertEquals

class PreviewColorsTest {
    private val designStops = listOf(0xFF8CE9CE, 0xFF73DFC0, 0xFF59D5AF, 0xFF43C99E, 0xFF29B98C, 0xFF079D70).map { it.toInt() }

    @Test
    fun sixGradesUseTheSixDesignColoursExactly() {
        assertEquals(designStops, (0 until 6).map { previewGradeColor(it, 6).toArgb() })
    }

    @Test
    fun anyNumberOfGradesRunsFromTheFirstToTheLastDesignColour() {
        for (count in 2..12) {
            assertEquals(designStops.first(), previewGradeColor(0, count).toArgb(), "first of $count")
            assertEquals(designStops.last(), previewGradeColor(count - 1, count).toArgb(), "last of $count")
        }
    }

    @Test
    fun aSingleGradeAndOutOfRangeIndicesStayOnTheScale() {
        assertEquals(designStops.first(), previewGradeColor(0, 1).toArgb())
        assertEquals(designStops.first(), previewGradeColor(-3, 6).toArgb())
        assertEquals(designStops.last(), previewGradeColor(99, 6).toArgb())
    }

    @Test
    fun gradesBetweenTwoDesignColoursAreMixedInRgb() {
        // Three grades: the middle one sits halfway between the third and fourth design colours.
        assertEquals(0xFF4ECFA7.toInt(), previewGradeColor(1, 3).toArgb())
    }
}
