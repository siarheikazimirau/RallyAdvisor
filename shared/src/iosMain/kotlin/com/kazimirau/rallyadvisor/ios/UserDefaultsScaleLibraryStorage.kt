package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.recce.ScaleLibrary
import com.kazimirau.rallyadvisor.recce.ScaleLibraryCodec
import com.kazimirau.rallyadvisor.recce.ScaleLibraryStorage

/** The twin of `SharedPrefsScaleLibraryStorage`: every old `scales_v3_` key goes before the new ones are written. */
class UserDefaultsScaleLibraryStorage(prefsName: String = DEFAULT_PREFS_NAME) : ScaleLibraryStorage {
    private val prefs = NsPrefs(prefsName)

    override fun load(): ScaleLibrary? = ScaleLibraryCodec.decode(prefs.all())

    override fun save(library: ScaleLibrary) {
        for (key in prefs.all().keys) {
            if (key.startsWith(ScaleLibraryCodec.PREFIX)) prefs.remove(key)
        }
        prefs.putAll(ScaleLibraryCodec.encode(library))
    }

    companion object {
        const val DEFAULT_PREFS_NAME = "recce_scale_library"
    }
}
