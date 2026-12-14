package com.kazimirau.rallyadvisor.recce

interface ZeroStorage {
    fun load(): Float?
    fun save(offsetDeg: Float)
}

/** The gravity-angle offset (degrees) that counts as "wheel straight". Persisted through [ZeroStorage]. */
class ZeroReference(private val storage: ZeroStorage) {
    private val stored: Float? = storage.load()?.takeIf { it.isFinite() }

    var offsetDeg: Float = stored ?: 0f
        private set

    var isCalibrated: Boolean = stored != null
        private set

    /**
     * [currentAngleDeg] is the angle currently displayed, i.e. relative to the present [offsetDeg].
     * A non-finite value is ignored (no change, nothing saved); a non-finite stored value counts as nothing stored.
     */
    fun setStraight(currentAngleDeg: Float) {
        if (!currentAngleDeg.isFinite()) return
        offsetDeg = wrapDegrees(offsetDeg + currentAngleDeg)
        isCalibrated = true
        storage.save(offsetDeg)
    }
}
