package com.kazimirau.rallyadvisor.recce

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

/** The six colours of the preview bar, mildest grade to sharpest, as in the design. */
private val PREVIEW_STOPS = listOf(0x8CE9CE, 0x73DFC0, 0x59D5AF, 0x43C99E, 0x29B98C, 0x079D70)

private fun channel(rgb: Int, shift: Int) = (rgb shr shift) and 0xFF

/**
 * The colour of grade [index] (0 is the mildest) out of [count]: the six design colours spread evenly over the grades,
 * mixed in RGB where a grade falls between two of them. With six grades each gets exactly one design colour.
 */
fun previewGradeColor(index: Int, count: Int): Color {
    val last = PREVIEW_STOPS.lastIndex
    val position = if (count <= 1) 0f else index.coerceIn(0, count - 1) * last / (count - 1f)
    val low = position.toInt().coerceAtMost(last - 1)
    val fraction = position - low
    fun mix(shift: Int): Int {
        val a = channel(PREVIEW_STOPS[low], shift)
        val b = channel(PREVIEW_STOPS[low + 1], shift)
        return (a + (b - a) * fraction).roundToInt()
    }
    return Color(red = mix(16), green = mix(8), blue = mix(0))
}
