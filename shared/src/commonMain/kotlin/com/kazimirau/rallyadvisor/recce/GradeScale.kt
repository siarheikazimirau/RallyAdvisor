package com.kazimirau.rallyadvisor.recce

/** Limits of a grade scale, and the default labels. */
object GradeScale {
    const val MIN_GRADES = 2
    const val MAX_GRADES = 12
    const val MAX_LABEL_LENGTH = 4

    /** "N", "N-1", ..., "1": the mildest grade gets the highest number, as in the 0.1.0 scale. */
    fun descendingLabels(count: Int): List<String> = (count downTo 1).map { it.toString() }
}
