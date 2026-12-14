package com.kazimirau.rallyadvisor.android

import android.content.Context
import com.kazimirau.rallyadvisor.recce.ScaleLibrary
import com.kazimirau.rallyadvisor.recce.ScaleLibraryCodec
import com.kazimirau.rallyadvisor.recce.ScaleLibraryStorage

/**
 * Stores the saved grade scales with [ScaleLibraryCodec] in a preferences file of its own, so it can never clash with
 * the applied scale in `recce_grade_config`. Missing, partial, mistyped or invalid stored values load as null. Saving
 * removes every old `scales_v3_` key and writes the new ones in one batch. [prefsName] is the SharedPreferences file;
 * the app always uses the default. Tests pass a file of their own, so that running them can never clear a user's scales.
 */
class SharedPrefsScaleLibraryStorage(context: Context, prefsName: String = DEFAULT_PREFS_NAME) : ScaleLibraryStorage {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun load(): ScaleLibrary? = ScaleLibraryCodec.decode(prefs.all)

    override fun save(library: ScaleLibrary) {
        val editor = prefs.edit()
        // Every key of the new library is written again below, so it survives whichever way the Editor orders
        // removals and puts (its documentation says all removals are applied first).
        for (key in prefs.all.keys) {
            if (key.startsWith(ScaleLibraryCodec.PREFIX)) editor.remove(key)
        }
        editor.putAll(ScaleLibraryCodec.encode(library))
        editor.apply()
    }

    companion object {
        /** The file the app really uses. Renaming it would silently drop every user's saved scales. */
        const val DEFAULT_PREFS_NAME = "recce_scale_library"
    }
}
