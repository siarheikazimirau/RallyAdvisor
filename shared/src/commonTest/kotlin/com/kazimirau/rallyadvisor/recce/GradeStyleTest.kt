package com.kazimirau.rallyadvisor.recce

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GradeStyleTest {
    private fun scale(count: Int) = (0 until count).map { Grade.Level(it, count, it.toString()) }
    private fun redOf(color: Color) = (color.toArgb() shr 16) and 0xFF
    private fun greenOf(color: Color) = (color.toArgb() shr 8) and 0xFF

    @Test
    fun labelsAreTheGradeLabelOrADash() {
        assertEquals("–", gradeLabel(Grade.Neutral))
        assertEquals("1", gradeLabel(legacyGrade(1)))
        assertEquals("6", gradeLabel(legacyGrade(6)))
        assertEquals("FLAT", gradeLabel(Grade.Level(0, 3, "FLAT")))
    }

    @Test
    fun everyLevelOfAScaleHasADistinctColorDifferentFromNeutral() {
        for (count in listOf(2, 6, 9, 12)) {
            val colors = scale(count).map { gradeColor(it) } + gradeColor(Grade.Neutral)
            assertEquals(colors.size, colors.toSet().size, "count=$count")
        }
    }

    @Test
    fun colorsRunFromGreenForTheMildestToRedForTheSharpest() {
        for (count in listOf(2, 6, 12)) {
            val mildest = gradeColor(Grade.Level(0, count, "a"))
            val sharpest = gradeColor(Grade.Level(count - 1, count, "b"))
            assertTrue(greenOf(mildest) > redOf(mildest), "the mildest level should be green, count=$count")
            assertTrue(redOf(sharpest) > greenOf(sharpest), "the sharpest level should be red, count=$count")
        }
    }

    @Test
    fun theBigLabelDependsOnTheSmallerSideOfTheFreeArea() {
        // Same smaller side, any aspect ratio: the same size.
        assertEquals(gradeLabelFontSizeDp("6", 328f, 600f), gradeLabelFontSizeDp("6", 328f, 900f))
        assertEquals(gradeLabelFontSizeDp("6", 328f, 600f), gradeLabelFontSizeDp("6", 600f, 328f))
        // A bigger area gets a bigger label.
        assertTrue(gradeLabelFontSizeDp("6", 500f, 800f) > gradeLabelFontSizeDp("6", 328f, 600f))
        assertTrue(gradeLabelFontSizeDp("6", 400f, 900f) > gradeLabelFontSizeDp("6", 328f, 900f))
    }

    @Test
    fun theBigLabelShrinksWithItsLength() {
        val sizes = listOf("6", "12", "abc", "WWWW").map { gradeLabelFontSizeDp(it, 328f, 600f) }
        assertEquals(sizes.sortedDescending(), sizes)
        assertTrue(sizes.first() > sizes.last())
        assertEquals(gradeLabelFontSizeDp("", 328f, 600f), gradeLabelFontSizeDp("6", 328f, 600f))   // empty counts as one character
    }

    @Test
    fun wideLettersGetASmallerLabelThanDigitsOfTheSameLength() {
        assertTrue(gradeLabelFontSizeDp("WWWW", 328f, 600f) < gradeLabelFontSizeDp("1234", 328f, 600f))
        assertTrue(gradeLabelFontSizeDp("A", 328f, 600f) < gradeLabelFontSizeDp("6", 328f, 600f))
        // The model must cover a real wide glyph: four W at the chosen size fit the width of the area (about 0.78 em each).
        val size = gradeLabelFontSizeDp("WWWW", 328f, 600f)
        assertTrue(4 * 0.78f * size <= 328f, "size=$size")
    }

    @Test
    fun theWholeBlockFitsTheAreaAtAnyRotation() {
        // The block (label, peak and angle lines) turns with the wheel, so its diagonal must stay inside the smaller side.
        for (label in listOf("6", "–", "12", "abc", "WWWW")) {
            for (side in listOf(240f, 328f, 400f, 560f, 700f)) {
                val size = gradeLabelFontSizeDp(label, side, side * 1.8f)
                if (size <= BIG_GRADE_MIN_DP || size >= BIG_GRADE_MAX_DP) continue
                val (w, h) = gradeBlockSizeDp(label, size)
                assertTrue(sqrt(w * w + h * h) <= side + 0.5f, "label=$label side=$side size=$size")
            }
        }
    }

    @Test
    fun theBigLabelStaysInItsSafeRange() {
        assertEquals(BIG_GRADE_MIN_DP, gradeLabelFontSizeDp("6", 0f, 0f))
        assertEquals(BIG_GRADE_MIN_DP, gradeLabelFontSizeDp("6", -50f, 600f))
        assertEquals(BIG_GRADE_MIN_DP, gradeLabelFontSizeDp("6", 60f, 600f))
        assertEquals(BIG_GRADE_MIN_DP, gradeLabelFontSizeDp("6", Float.NaN, 600f))
        assertEquals(BIG_GRADE_MAX_DP, gradeLabelFontSizeDp("6", 5000f, 5000f))
    }

    @Test
    fun theBigLabelGrowsWhenThePeakAndAngleLinesAreOff() {
        val withLines = gradeLabelFontSizeDp("6", 328f, 600f)
        val noLines = gradeLabelFontSizeDp("6", 328f, 600f, otherLinesDp = 0f)
        assertTrue(noLines > withLines, "noLines=$noLines withLines=$withLines")
        val (w, h) = gradeBlockSizeDp("6", noLines, otherLinesDp = 0f)
        assertTrue(sqrt(w * w + h * h) <= 328f + 0.5f)
    }
}
