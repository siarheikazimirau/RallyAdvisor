package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.app.AppMode
import com.kazimirau.rallyadvisor.app.AppSettingsStorage
import com.kazimirau.rallyadvisor.liaison.SlotLayout
import com.kazimirau.rallyadvisor.liaison.SlotStyles

/** The twin of `SharedPrefsAppSettingsStorage`: the same file name, keys and defaults. */
class UserDefaultsAppSettingsStorage(prefsName: String = DEFAULT_PREFS_NAME) : AppSettingsStorage {
    private val prefs = NsPrefs(prefsName)

    override fun loadLastMode(): AppMode? =
        prefs.getString(KEY_MODE)?.let { name -> AppMode.entries.firstOrNull { it.name == name } }

    override fun saveLastMode(mode: AppMode) = prefs.putString(KEY_MODE, mode.name)

    override fun loadLaunchInLastMode(): Boolean = prefs.getBoolean(KEY_LAUNCH_LAST) ?: true

    override fun saveLaunchInLastMode(on: Boolean) = prefs.putBoolean(KEY_LAUNCH_LAST, on)

    override fun loadKeepScreenOn(): Boolean = prefs.getBoolean(KEY_KEEP_ON) ?: true

    override fun saveKeepScreenOn(on: Boolean) = prefs.putBoolean(KEY_KEEP_ON, on)

    override fun loadVolumeKeyResets(): Boolean = prefs.getBoolean(KEY_VOLUME_RESETS) ?: true

    override fun saveVolumeKeyResets(on: Boolean) = prefs.putBoolean(KEY_VOLUME_RESETS, on)

    override fun loadPreviousTrackResets(): Boolean = prefs.getBoolean(KEY_PREVIOUS_TRACK_RESETS) ?: false

    override fun savePreviousTrackResets(on: Boolean) = prefs.putBoolean(KEY_PREVIOUS_TRACK_RESETS, on)

    override fun loadUseMiles(): Boolean = prefs.getBoolean(KEY_USE_MILES) ?: false

    override fun saveUseMiles(on: Boolean) = prefs.putBoolean(KEY_USE_MILES, on)

    override fun loadOsmandWidgets(): Boolean = prefs.getBoolean(KEY_OSMAND_WIDGETS) ?: false

    override fun saveOsmandWidgets(on: Boolean) = prefs.putBoolean(KEY_OSMAND_WIDGETS, on)

    override fun loadSlotLayout(): SlotLayout = SlotLayout.decode(prefs.getString(KEY_SLOTS))

    override fun saveSlotLayout(layout: SlotLayout) = prefs.putString(KEY_SLOTS, layout.encode())

    override fun loadSlotStyles(): SlotStyles = SlotStyles.decode(prefs.getString(KEY_COLORS))

    override fun saveSlotStyles(styles: SlotStyles) = prefs.putString(KEY_COLORS, styles.encode())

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
