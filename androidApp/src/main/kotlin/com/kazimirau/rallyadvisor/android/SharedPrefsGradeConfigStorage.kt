package com.kazimirau.rallyadvisor.android

import android.content.Context
import com.kazimirau.rallyadvisor.recce.GradeConfig
import com.kazimirau.rallyadvisor.recce.GradeConfigCodec
import com.kazimirau.rallyadvisor.recce.GradeConfigStorage

/**
 * Stores the grade scale with [GradeConfigCodec]. A missing, partial, mistyped or invalid stored config loads as null,
 * so the caller falls back to the defaults. Saving writes only the new `scale_v2_` keys (in one batch) and never touches
 * the 0.1.0 keys. [prefsName] is the SharedPreferences file; the app always uses the default. Tests pass a file of their
 * own, so that running them can never clear a user's saved scale.
 */
class SharedPrefsGradeConfigStorage(context: Context, prefsName: String = DEFAULT_PREFS_NAME) : GradeConfigStorage {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun load(): GradeConfig? = GradeConfigCodec.decode(prefs.all)

    override fun save(config: GradeConfig) {
        val editor = prefs.edit()
        // Stale keys of a larger scale go. Every key of the new scale is written again below, so it survives whichever
        // way the Editor orders removals and puts (its documentation says all removals are applied first).
        for (key in prefs.all.keys) {
            if (key.startsWith(GradeConfigCodec.NEW_PREFIX)) editor.remove(key)
        }
        editor.putAll(GradeConfigCodec.encode(config))
        editor.apply()
    }

    companion object {
        /** The file the app really uses. Renaming it would silently drop every user's saved scale. */
        const val DEFAULT_PREFS_NAME = "recce_grade_config"
    }
}
