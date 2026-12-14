package com.kazimirau.rallyadvisor.recce

/**
 * Persists the grade scale: the "grade nothing to" angle, the hysteresis, the bounds and the labels. Angles are whole
 * degrees; the timing values are always the [GradeConfig] defaults. See [GradeConfigCodec] for the format.
 */
interface GradeConfigStorage {
    /** The stored config, or null when nothing valid is stored (missing, partial or invalid values). */
    fun load(): GradeConfig?

    fun save(config: GradeConfig)
}
