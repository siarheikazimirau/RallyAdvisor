package com.kazimirau.rallyadvisor.recce

/**
 * The four ready-made grade scales. The first number of a title marks the sharpest turn: in "1 to 6" grade 1 is the
 * sharpest, in "6 to 1" grade 6 is. The angles are the same for both directions of a size; only the labels are mirrored.
 */
enum class GradeScalePreset(val title: String, private val grades: Int, private val sharpestIsHighest: Boolean) {
    ONE_TO_SIX("1 to 6", 6, false),
    SIX_TO_ONE("6 to 1", 6, true),
    ONE_TO_NINE("1 to 9", 9, false),
    NINE_TO_ONE("9 to 1", 9, true);

    /** The "grade nothing to" angle; the same for every preset. */
    val deadZoneDeg: Int get() = 10

    /** Upper bounds of every grade except the sharpest, in whole degrees. */
    val boundsDeg: List<Int> get() = if (grades == 6) SIX_GRADE_BOUNDS else NINE_GRADE_BOUNDS

    /** The largest whole-degree hysteresis the gap rule allows for these bounds (smallest gap 10 or 6). */
    val hysteresisDeg: Int get() = if (grades == 6) 4 else 2

    /** Labels from the mildest grade to the sharpest. */
    val labels: List<String>
        get() = if (sharpestIsHighest) (1..grades).map { it.toString() } else (grades downTo 1).map { it.toString() }

    fun config(): GradeConfig = requireNotNull(gradeConfigFromWholeDegrees(deadZoneDeg, boundsDeg, hysteresisDeg, labels)) {
        "The preset $title is not a valid config"
    }

    companion object {
        private val SIX_GRADE_BOUNDS = listOf(20, 33, 55, 90, 140)
        private val NINE_GRADE_BOUNDS = listOf(16, 22, 30, 41, 55, 75, 103, 140)

        /** The preset whose config is exactly [config] (angles, labels and hysteresis), or null for a custom scale. */
        fun matching(config: GradeConfig): GradeScalePreset? = entries.firstOrNull { it.config() == config }
    }
}
