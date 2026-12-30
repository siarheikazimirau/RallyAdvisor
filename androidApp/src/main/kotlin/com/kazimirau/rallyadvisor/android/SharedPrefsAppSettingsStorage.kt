package com.kazimirau.rallyadvisor.android

import android.content.Context
import com.kazimirau.rallyadvisor.app.AppMode
import com.kazimirau.rallyadvisor.app.AppSettingsStorage
import com.kazimirau.rallyadvisor.liaison.SlotLayout
import com.kazimirau.rallyadvisor.liaison.SlotStyles

class SharedPrefsAppSettingsStorage(context: Context, prefsName: String = DEFAULT_PREFS_NAME) : AppSettingsStorage {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun loadLastMode(): AppMode? =
        (prefs.all[KEY_MODE] as? String)?.let { name -> AppMode.entries.firstOrNull { it.name == name } }

    override fun saveLastMode(mode: AppMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
    }

    override fun loadLaunchInLastMode(): Boolean = prefs.all[KEY_LAUNCH_LAST] as? Boolean ?: true

    override fun saveLaunchInLastMode(on: Boolean) {
        prefs.edit().putBoolean(KEY_LAUNCH_LAST, on).apply()
    }

    override fun loadKeepScreenOn(): Boolean = prefs.all[KEY_KEEP_ON] as? Boolean ?: true

    override fun saveKeepScreenOn(on: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_ON, on).apply()
    }

    override fun loadVolumeKeyResets(): Boolean = prefs.all[KEY_VOLUME_RESETS] as? Boolean ?: true

    override fun saveVolumeKeyResets(on: Boolean) {
        prefs.edit().putBoolean(KEY_VOLUME_RESETS, on).apply()
    }

    override fun loadPreviousTrackResets(): Boolean = prefs.all[KEY_PREVIOUS_TRACK_RESETS] as? Boolean ?: false

    override fun savePreviousTrackResets(on: Boolean) {
        prefs.edit().putBoolean(KEY_PREVIOUS_TRACK_RESETS, on).apply()
    }

    override fun loadUseMiles(): Boolean = prefs.all[KEY_USE_MILES] as? Boolean ?: false

    override fun saveUseMiles(on: Boolean) {
        prefs.edit().putBoolean(KEY_USE_MILES, on).apply()
    }

    override fun loadOsmandWidgets(): Boolean = prefs.all[KEY_OSMAND_WIDGETS] as? Boolean ?: false

    override fun saveOsmandWidgets(on: Boolean) {
        prefs.edit().putBoolean(KEY_OSMAND_WIDGETS, on).apply()
    }

    override fun loadSlotLayout(): SlotLayout = SlotLayout.decode(prefs.all[KEY_SLOTS] as? String)

    override fun saveSlotLayout(layout: SlotLayout) {
        prefs.edit().putString(KEY_SLOTS, layout.encode()).apply()
    }

    override fun loadSlotStyles(): SlotStyles = SlotStyles.decode(prefs.all[KEY_COLORS] as? String)

    override fun saveSlotStyles(styles: SlotStyles) {
        prefs.edit().putString(KEY_COLORS, styles.encode()).apply()
    }

    companion object {
        const val DEFAULT_PREFS_NAME = "app_settings"
        private const val KEY_MODE = "last_mode"
        private const val KEY_LAUNCH_LAST = "launch_in_last_mode"
        private const val KEY_KEEP_ON = "keep_screen_on"
        private const val KEY_VOLUME_RESETS = "volume_key_resets"
        private const val KEY_PREVIOUS_TRACK_RESETS = "previous_track_resets"
        private const val KEY_USE_MILES = "use_miles"
        private const val KEY_OSMAND_WIDGETS = "osmand_widgets"
        private const val KEY_SLOTS = "liaison_slots"
        private const val KEY_COLORS = "liaison_slot_colors"
    }
}
