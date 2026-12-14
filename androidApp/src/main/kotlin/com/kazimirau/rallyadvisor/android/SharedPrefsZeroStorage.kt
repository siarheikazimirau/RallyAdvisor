package com.kazimirau.rallyadvisor.android

import android.content.Context
import com.kazimirau.rallyadvisor.recce.ZeroStorage

/**
 * Stores the zero offset. [prefsName] is the SharedPreferences file; the app always uses the default. Tests pass a
 * file of their own, so that running them can never clear the offset a user has saved.
 */
class SharedPrefsZeroStorage(context: Context, prefsName: String = DEFAULT_PREFS_NAME) : ZeroStorage {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    // A mistyped value must load as "nothing stored", not throw: this runs in MainActivity.onCreate.
    override fun load(): Float? = prefs.all[KEY] as? Float

    override fun save(offsetDeg: Float) {
        prefs.edit().putFloat(KEY, offsetDeg).apply()
    }

    companion object {
        /** The file the app really uses. Renaming it would silently drop every user's saved offset. */
        const val DEFAULT_PREFS_NAME = "recce"
        private const val KEY = "zero_offset_deg"
    }
}
