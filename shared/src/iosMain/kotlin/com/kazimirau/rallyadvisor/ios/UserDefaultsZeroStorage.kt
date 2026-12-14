package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.recce.ZeroStorage

/** The twin of `SharedPrefsZeroStorage`. A mistyped stored value loads as "nothing stored". */
class UserDefaultsZeroStorage(prefsName: String = DEFAULT_PREFS_NAME) : ZeroStorage {
    private val prefs = NsPrefs(prefsName)

    override fun load(): Float? = prefs.getFloat(KEY)

    override fun save(offsetDeg: Float) = prefs.putFloat(KEY, offsetDeg)

    companion object {
        const val DEFAULT_PREFS_NAME = "recce"
        private const val KEY = "zero_offset_deg"
    }
}
