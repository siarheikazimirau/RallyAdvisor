package com.kazimirau.rallyadvisor.recce

sealed interface Grade {
    data object Neutral : Grade

    /**
     * One grade of a scale of [count] grades. [index] 0 is the mildest turn and `count - 1` the sharpest: it orders
     * severity. [label] is only what is shown.
     */
    data class Level(val index: Int, val count: Int, val label: String) : Grade {
        init {
            require(count in GradeScale.MIN_GRADES..GradeScale.MAX_GRADES) {
                "A scale has ${GradeScale.MIN_GRADES} to ${GradeScale.MAX_GRADES} grades, was $count"
            }
            require(index in 0 until count) { "Grade index must be 0 until $count, was $index" }
        }
    }
}
