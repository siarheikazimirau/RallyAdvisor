package com.kazimirau.rallyadvisor.liaison

/**
 * A row of decimal digits edited one cell at a time. A cell goes up and down by one and wraps (9 up gives 0, 0 down
 * gives 9) without carrying into its neighbour. [maxFor] gives the largest digit a cell may hold given all digits, so a
 * time such as 29:00:00 cannot be typed: after each change the cells are clamped from left to right. Immutable.
 */
class DigitEditor private constructor(
    val digits: List<Int>,
    private val maxFor: (index: Int, digits: List<Int>) -> Int,
) {
    fun up(index: Int): DigitEditor = step(index, +1)

    fun down(index: Int): DigitEditor = step(index, -1)

    fun reset(): DigitEditor = DigitEditor(List(digits.size) { 0 }, maxFor)

    /** The digits read as one number: 12345 for an odometer showing 123.45 (hundredths of a kilometre). */
    val asNumber: Int get() = digits.fold(0) { acc, d -> acc * 10 + d }

    /** Six digits HHMMSS as seconds since midnight. */
    val secondsOfDay: Int
        get() {
            require(digits.size == 6) { "not a time editor" }
            return (digits[0] * 10 + digits[1]) * 3600 + (digits[2] * 10 + digits[3]) * 60 + digits[4] * 10 + digits[5]
        }

    private fun step(index: Int, delta: Int): DigitEditor {
        val max = maxFor(index, digits)
        val moved = digits[index] + delta
        val next = when {
            moved > max -> 0
            moved < 0 -> max
            else -> moved
        }
        val updated = digits.toMutableList().also { it[index] = next }
        for (i in updated.indices) updated[i] = updated[i].coerceAtMost(maxFor(i, updated))
        return DigitEditor(updated, maxFor)
    }

    override fun equals(other: Any?): Boolean = other is DigitEditor && other.digits == digits

    override fun hashCode(): Int = digits.hashCode()

    companion object {
        private val odometerMax: (Int, List<Int>) -> Int = { _, _ -> 9 }

        private val timeMax: (Int, List<Int>) -> Int = { index, digits ->
            when (index) {
                0 -> 2
                1 -> if (digits[0] == 2) 3 else 9
                2, 4 -> 5
                else -> 9
            }
        }

        /** Five cells: three integer digits and two decimals (hundredths of a kilometre, 0 to 99999). */
        fun odometer(hundredths: Int): DigitEditor {
            require(hundredths in 0..99_999)
            return DigitEditor(hundredths.toString().padStart(5, '0').map { it - '0' }, odometerMax)
        }

        /** Six cells HHMMSS from seconds since midnight (0 until 86400). */
        fun time(secondsOfDay: Int): DigitEditor {
            require(secondsOfDay in 0 until 86_400)
            val h = secondsOfDay / 3600
            val m = secondsOfDay % 3600 / 60
            val s = secondsOfDay % 60
            return DigitEditor(listOf(h / 10, h % 10, m / 10, m % 10, s / 10, s % 10), timeMax)
        }
    }
}
