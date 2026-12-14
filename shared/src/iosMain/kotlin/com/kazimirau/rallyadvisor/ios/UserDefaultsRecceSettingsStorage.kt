package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.recce.RecceSettings
import com.kazimirau.rallyadvisor.recce.RecceSettingsCodec
import com.kazimirau.rallyadvisor.recce.RecceSettingsStorage

/** The twin of `SharedPrefsRecceSettingsStorage`: a bad value falls back to the default of that field only. */
class UserDefaultsRecceSettingsStorage(prefsName: String = DEFAULT_PREFS_NAME) : RecceSettingsStorage {
    private val prefs = NsPrefs(prefsName)

    override fun load(): RecceSettings = RecceSettingsCodec.decode(prefs.all())

    override fun save(settings: RecceSettings) = prefs.putAll(RecceSettingsCodec.encode(settings))

    companion object {
        const val DEFAULT_PREFS_NAME = "recce_app_settings"
    }
}
