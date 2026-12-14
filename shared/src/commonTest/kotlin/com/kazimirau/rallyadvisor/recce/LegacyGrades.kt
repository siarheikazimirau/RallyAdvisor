package com.kazimirau.rallyadvisor.recce

/**
 * The 0.1.0 scale had six grades numbered 6 (mildest) to 1 (sharpest). `legacyGrade(5)` is what the old Turn grade 5 used to
 * be, so older tests read the same.
 */
fun legacyGrade(number: Int): Grade.Level {
    require(number in 1..6) { "legacyGrade needs 1..6, was $number" }
    return Grade.Level(index = 6 - number, count = 6, label = number.toString())
}

/** The 0.1.0 default config: 15 / 45 90 150 240 360 / 5, labelled 6 to 1. Older tests keep their numbers through it. */
val LegacyConfig: GradeConfig
    get() = GradeConfig(
        deadZoneDeg = 15f,
        gradeUpperBoundsDeg = listOf(45f, 90f, 150f, 240f, 360f),
        hysteresisDeg = 5f,
    )
