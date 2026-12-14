package com.kazimirau.rallyadvisor.recce

import androidx.compose.ui.graphics.Color
import kotlin.math.sqrt

fun gradeLabel(grade: Grade): String = when (grade) {
    Grade.Neutral -> "–"
    is Grade.Level -> grade.label
}

/**
 * Bright colors on a black screen: a gradient from green (the mildest level) to red (the sharpest) by position, for any
 * number of grades; grey when neutral.
 */
fun gradeColor(grade: Grade): Color = when (grade) {
    Grade.Neutral -> Color(0xFF9E9E9E)
    is Grade.Level -> {
        val position = grade.index.toFloat() / (grade.count - 1)   // 0 = mildest, 1 = sharpest
        Color.hsv(hue = 120f * (1f - position), saturation = 0.85f, value = 1f)
    }
}

/** Smallest and largest size of the big grade label, in dp (text sizes here ignore the system font scale). */
const val BIG_GRADE_MIN_DP = 60f
const val BIG_GRADE_MAX_DP = 400f

/**
 * Height of the box above the label (the peak line, 40 dp text) and of the equal box below it (the angle line, 14 dp
 * text), in dp. Equal heights put the label at the exact centre of the block, so it stays at the centre of the screen
 * while the block turns with the wheel.
 */
const val BIG_GRADE_SIDE_LINE_DP = 52f

/** Room for the two boxes beside the label. */
const val BIG_GRADE_OTHER_LINES_DP = 2 * BIG_GRADE_SIDE_LINE_DP

private const val DIGIT_WIDTH_EM = 0.55f    // a digit or dash of the condensed bold font, as a share of the font size
private const val LETTER_WIDTH_EM = 0.82f   // any other character, sized for the widest letters such as W and M
private const val LINE_HEIGHT_EM = 1.25f

/** Width of a label in em: digits and dashes are narrow, letters are taken as wide; an empty label counts as one digit. */
private fun labelWidthEm(label: String): Float =
    if (label.isEmpty()) DIGIT_WIDTH_EM else label.sumOf { (if (it.isDigit() || it == '–' || it == '-') DIGIT_WIDTH_EM else LETTER_WIDTH_EM).toDouble() }.toFloat()

/** Width and height of the whole grade block (big label plus the peak and angle lines) for a label size, in dp. */
fun gradeBlockSizeDp(label: String, labelSizeDp: Float, otherLinesDp: Float = BIG_GRADE_OTHER_LINES_DP): Pair<Float, Float> =
    Pair(labelWidthEm(label) * labelSizeDp, LINE_HEIGHT_EM * labelSizeDp + otherLinesDp)

/**
 * Size in dp of the big grade label for a free area of the given size. The phone turns with the wheel and the block is
 * turned back to stay upright, so inside the phone it can be at any angle: the largest size is the one whose block has
 * a diagonal no longer than the smaller side of the area, which fits at every rotation. A bigger or squarer screen
 * therefore gets a bigger label, and a longer label a smaller one. Kept within [BIG_GRADE_MIN_DP]..[BIG_GRADE_MAX_DP].
 */
fun gradeLabelFontSizeDp(
    label: String,
    availableWidthDp: Float,
    availableHeightDp: Float,
    otherLinesDp: Float = BIG_GRADE_OTHER_LINES_DP,   // 0 when the peak and angle lines are off
): Float {
    val side = minOf(availableWidthDp, availableHeightDp)
    if (!(side > 0f)) return BIG_GRADE_MIN_DP
    val width = labelWidthEm(label)
    // Largest s with (width * s)^2 + (LINE_HEIGHT_EM * s + below)^2 <= side^2, a quadratic in s.
    val a = width * width + LINE_HEIGHT_EM * LINE_HEIGHT_EM
    val b = 2f * LINE_HEIGHT_EM * otherLinesDp
    val c = otherLinesDp * otherLinesDp - side * side
    val size = (-b + sqrt(maxOf(b * b - 4f * a * c, 0f))) / (2f * a)
    return size.coerceIn(BIG_GRADE_MIN_DP, BIG_GRADE_MAX_DP)
}
