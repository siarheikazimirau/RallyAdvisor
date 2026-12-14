package com.kazimirau.rallyadvisor.android

import android.content.Context
import com.kazimirau.rallyadvisor.recce.RecceSettings
import com.kazimirau.rallyadvisor.recce.RecceSettingsCodec
import com.kazimirau.rallyadvisor.recce.RecceSettingsStorage

/**
 * Stores the Recce app settings with [RecceSettingsCodec] in a preferences file of its own. A missing, mistyped or
 * out-of-range value loads as the default of that field only. [prefsName] is the SharedPreferences file; the app
 * always uses the default. Tests pass a file of their own, so that running them can never clear a user's settings.
 */
class SharedPrefsRecceSettingsStorage(context: Context, prefsName: String = DEFAULT_PREFS_NAME) : RecceSettingsStorage {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun load(): RecceSettings = RecceSettingsCodec.decode(prefs.all)

    override fun save(settings: RecceSettings) {
        val editor = prefs.edit()
        editor.putAll(RecceSettingsCodec.encode(settings))
        editor.apply()
    }

    companion object {
        /** The file the app really uses. Renaming it would silently drop every user's saved settings. */
        const val DEFAULT_PREFS_NAME = "recce_app_settings"
    }
}
