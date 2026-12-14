package com.kazimirau.rallyadvisor.recce

/**
 * Thresholds in wheel degrees and the labels of the grades.
 * [gradeUpperBoundsDeg] are the upper angle bounds of every grade except the sharpest; [labels] has one entry per
 * grade, mildest first. A larger angle is always a sharper turn, whatever the labels say.
 */
data class GradeConfig(
    val deadZoneDeg: Float = 10f,
    val gradeUpperBoundsDeg: List<Float> = listOf(20f, 33f, 55f, 90f, 140f),
    val labels: List<String> = GradeScale.descendingLabels(gradeUpperBoundsDeg.size + 1),
    val hysteresisDeg: Float = 4f,
    val peakResetMs: Long = 1000L,
    val staleAfterMs: Long = 500L,
) {
    init {
        val grades = gradeUpperBoundsDeg.size + 1
        require(grades in GradeScale.MIN_GRADES..GradeScale.MAX_GRADES) {
            "A scale needs ${GradeScale.MIN_GRADES} to ${GradeScale.MAX_GRADES} grades " +
                "(${GradeScale.MIN_GRADES - 1} to ${GradeScale.MAX_GRADES - 1} bounds), got $grades grades"
        }
        require(labels.size == grades) { "Needs one label per grade ($grades), got ${labels.size}" }
        for (label in labels) {
            require(label == label.trim() && label.length in 1..GradeScale.MAX_LABEL_LENGTH) {
                "A label must be 1 to ${GradeScale.MAX_LABEL_LENGTH} characters without leading or trailing spaces, was '$label'"
            }
        }
        require(labels.map { it.lowercase() }.toSet().size == labels.size) {
            "Labels must be unique ignoring case: $labels"
        }
        require(deadZoneDeg >= 0f) { "deadZoneDeg must be >= 0, was $deadZoneDeg" }
        require(hysteresisDeg >= 0f) { "hysteresisDeg must be >= 0, was $hysteresisDeg" }
        require(hysteresisDeg < deadZoneDeg) {
            "hysteresisDeg ($hysteresisDeg) must be < deadZoneDeg ($deadZoneDeg), otherwise the mapper can never return to Neutral"
        }
        require(peakResetMs > 0L) { "peakResetMs must be > 0, was $peakResetMs" }
        require(staleAfterMs > 0L) { "staleAfterMs must be > 0, was $staleAfterMs" }
        require(edgesDeg.zipWithNext().all { (a, b) -> a < b }) {
            "deadZoneDeg and gradeUpperBoundsDeg must be strictly increasing: $edgesDeg"
        }
        require(2f * hysteresisDeg < smallestGapDeg) {
            "hysteresisDeg ($hysteresisDeg) must be less than half of the smallest gap between thresholds ($smallestGapDeg), " +
                "otherwise the hysteresis bands of neighbouring thresholds overlap"
        }
    }

    /** The "grade nothing" angle followed by the grade bounds: one edge per grade, N edges for N grades. */
    val edgesDeg: List<Float> get() = listOf(deadZoneDeg) + gradeUpperBoundsDeg

    /** Smallest distance between two neighbouring edges (dead zone to first bound, and bound to bound). */
    val smallestGapDeg: Float get() = edgesDeg.zipWithNext { a, b -> b - a }.min()
}

/**
 * Builds a config from whole-degree values, or returns null when they are not a valid config. Without [labels] the
 * grades are labelled N down to 1. The timing values keep their defaults.
 */
fun gradeConfigFromWholeDegrees(
    deadZoneDeg: Int,
    boundsDeg: List<Int>,
    hysteresisDeg: Int,
    labels: List<String>? = null,
): GradeConfig? =
    try {
        GradeConfig(
            deadZoneDeg = deadZoneDeg.toFloat(),
            gradeUpperBoundsDeg = boundsDeg.map { it.toFloat() },
            labels = labels ?: GradeScale.descendingLabels(boundsDeg.size + 1),
            hysteresisDeg = hysteresisDeg.toFloat(),
        )
    } catch (e: IllegalArgumentException) {
        null
    }
