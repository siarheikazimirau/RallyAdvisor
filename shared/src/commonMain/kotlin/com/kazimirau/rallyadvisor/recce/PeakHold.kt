package com.kazimirau.rallyadvisor.recce

/**
 * Keeps the sharpest [Grade.Level] (highest index) seen since the wheel last left the "grade nothing" zone.
 * The peak clears once the live grade has been [Grade.Neutral] for `config.peakResetMs`.
 * Not real corner detection.
 */
class PeakHold(private val config: GradeConfig, private val clock: Clock) {
    private var peak: Grade = Grade.Neutral
    private var straightSinceMs: Long? = null

    fun update(live: Grade): Grade {
        when (live) {
            is Grade.Level -> {
                straightSinceMs = null
                val held = peak
                if (held !is Grade.Level || live.index > held.index) peak = live
            }
            Grade.Neutral -> if (peak is Grade.Level) {
                val now = clock.nowMs()
                val since = straightSinceMs ?: now.also { straightSinceMs = it }
                if (now - since >= config.peakResetMs) reset()
            }
        }
        return peak
    }

    fun reset() {
        peak = Grade.Neutral
        straightSinceMs = null
    }
}
