package com.kazimirau.rallyadvisor.recce

import kotlin.math.roundToInt

/**
 * Turns a [GradeConfig] into plain key/value entries and back, so that the format and the migration of the 0.1.0 keys
 * are testable without a device. All new keys start with [NEW_PREFIX]; the marker of the new format is [KEY_VERSION].
 * Only the angles, the hysteresis and the labels are stored; the timing values are always the defaults.
 */
object GradeConfigCodec {
    const val VERSION = 1
    const val NEW_PREFIX = "scale_v2_"
    const val KEY_VERSION = "scale_v2_version"
    private const val KEY_COUNT = "scale_v2_count"
    private const val KEY_DEAD_ZONE = "scale_v2_dead_zone_deg"
    private const val KEY_HYSTERESIS = "scale_v2_hysteresis_deg"
    private fun boundKey(i: Int) = "scale_v2_bound_${i}_deg"
    private fun labelKey(i: Int) = "scale_v2_label_$i"

    // The 0.1.0 keys: read for migration, never written.
    private const val OLD_DEAD_ZONE = "grade_dead_zone_deg"
    private const val OLD_HYSTERESIS = "grade_hysteresis_deg"
    private val OLD_BOUND_KEYS = (1..5).map { "grade_bound_${it}_deg" }

    fun encode(config: GradeConfig): Map<String, Any> {
        val entries = mutableMapOf<String, Any>()
        entries[KEY_VERSION] = VERSION
        entries[KEY_COUNT] = config.labels.size
        entries[KEY_DEAD_ZONE] = config.deadZoneDeg.roundToInt()
        entries[KEY_HYSTERESIS] = config.hysteresisDeg.roundToInt()
        config.gradeUpperBoundsDeg.forEachIndexed { i, bound -> entries[boundKey(i)] = bound.roundToInt() }
        config.labels.forEachIndexed { i, label -> entries[labelKey(i)] = label }
        return entries
    }

    /**
     * The stored config, or null when nothing valid is stored. If [KEY_VERSION] is present only the new format is read
     * (a problem gives null, never a fallback to the old keys); otherwise the 0.1.0 keys are tried.
     */
    fun decode(entries: Map<String, Any?>): GradeConfig? =
        if (KEY_VERSION in entries) decodeNew(entries) else decodeOld(entries)

    private fun decodeNew(e: Map<String, Any?>): GradeConfig? {
        if (e[KEY_VERSION] != VERSION) return null
        val count = e[KEY_COUNT] as? Int ?: return null
        if (count !in GradeScale.MIN_GRADES..GradeScale.MAX_GRADES) return null
        val deadZone = e[KEY_DEAD_ZONE] as? Int ?: return null
        val hysteresis = e[KEY_HYSTERESIS] as? Int ?: return null
        val bounds = (0 until count - 1).map { e[boundKey(it)] as? Int ?: return null }
        val labels = (0 until count).map { e[labelKey(it)] as? String ?: return null }
        return gradeConfigFromWholeDegrees(deadZone, bounds, hysteresis, labels)
    }

    private fun decodeOld(e: Map<String, Any?>): GradeConfig? {
        val deadZone = e[OLD_DEAD_ZONE] as? Int ?: return null
        val bounds = OLD_BOUND_KEYS.map { e[it] as? Int ?: return null }
        val hysteresis = e[OLD_HYSTERESIS] as? Int ?: return null
        return gradeConfigFromWholeDegrees(deadZone, bounds, hysteresis)   // labels default to 6 5 4 3 2 1
    }
}
