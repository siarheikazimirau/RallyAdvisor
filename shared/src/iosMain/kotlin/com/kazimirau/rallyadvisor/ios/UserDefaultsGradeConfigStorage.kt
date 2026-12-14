package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.recce.GradeConfig
import com.kazimirau.rallyadvisor.recce.GradeConfigCodec
import com.kazimirau.rallyadvisor.recce.GradeConfigStorage

/** The twin of `SharedPrefsGradeConfigStorage`: stale keys of a larger scale go before the new ones are written. */
class UserDefaultsGradeConfigStorage(prefsName: String = DEFAULT_PREFS_NAME) : GradeConfigStorage {
    private val prefs = NsPrefs(prefsName)

    override fun load(): GradeConfig? = GradeConfigCodec.decode(prefs.all())

    override fun save(config: GradeConfig) {
        for (key in prefs.all().keys) {
            if (key.startsWith(GradeConfigCodec.NEW_PREFIX)) prefs.remove(key)
        }
        prefs.putAll(GradeConfigCodec.encode(config))
    }

    companion object {
        const val DEFAULT_PREFS_NAME = "recce_grade_config"
    }
}
