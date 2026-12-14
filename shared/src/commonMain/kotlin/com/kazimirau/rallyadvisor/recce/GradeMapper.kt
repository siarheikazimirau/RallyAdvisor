package com.kazimirau.rallyadvisor.recce

import kotlin.math.abs

/**
 * Maps a wheel angle to a [Grade]. Stateful: the current level is remembered so that hysteresis can stop the result
 * flickering around a threshold. Level 0 is Neutral; level k (1..N) is the grade with index k - 1, so a larger angle
 * always gives a higher index, whatever the labels say.
 */
class GradeMapper(private val config: GradeConfig) {
    private val edges = config.edgesDeg
    private val labels = config.labels
    private var level = 0

    fun map(angleDeg: Float): Grade {
        val a = abs(angleDeg)
        val h = config.hysteresisDeg
        while (level < edges.size && a >= edges[level] + h) level++
        while (level > 0 && a < edges[level - 1] - h) level--
        return if (level == 0) Grade.Neutral else Grade.Level(level - 1, labels.size, labels[level - 1])
    }

    fun reset() {
        level = 0
    }
}
