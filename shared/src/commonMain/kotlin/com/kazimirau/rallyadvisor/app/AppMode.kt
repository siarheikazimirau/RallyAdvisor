package com.kazimirau.rallyadvisor.app

import com.kazimirau.rallyadvisor.liaison.SlotColors
import com.kazimirau.rallyadvisor.liaison.SlotLayout
import com.kazimirau.rallyadvisor.liaison.SlotStyles
import com.kazimirau.rallyadvisor.liaison.SlotType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppMode(val title: String) {
    Recce("Recce"),
    Liaison("Liaison"),
}

/**
 * Small app-wide settings. A value that was never saved loads as `true` (and the last mode as null), except
 * [loadUseMiles], [loadOsmandWidgets] and [loadPreviousTrackResets], which load as `false`.
 */
interface AppSettingsStorage {
    fun loadLastMode(): AppMode?
    fun saveLastMode(mode: AppMode)
    fun loadLaunchInLastMode(): Boolean
    fun saveLaunchInLastMode(on: Boolean)
    fun loadKeepScreenOn(): Boolean
    fun saveKeepScreenOn(on: Boolean)
    fun loadVolumeKeyResets(): Boolean
    fun saveVolumeKeyResets(on: Boolean)
    fun loadPreviousTrackResets(): Boolean
    fun savePreviousTrackResets(on: Boolean)
    fun loadUseMiles(): Boolean
    fun saveUseMiles(on: Boolean)
    fun loadOsmandWidgets(): Boolean
    fun saveOsmandWidgets(on: Boolean)
    fun loadSlotLayout(): SlotLayout
    fun saveSlotLayout(layout: SlotLayout)
    fun loadSlotStyles(): SlotStyles
    fun saveSlotStyles(styles: SlotStyles)
}

sealed interface AppScreen {
    /** The mode selection. [cameFrom] is the mode that was open when Switch mode was tapped (shown as current); null on a launch. */
    data class Selecting(val cameFrom: AppMode?) : AppScreen

    data class Running(val mode: AppMode) : AppScreen
}

/** The mode whose work should be going on: the running mode, or the one a selection was opened from. */
val AppScreen.activeMode: AppMode?
    get() = when (this) {
        is AppScreen.Running -> mode
        is AppScreen.Selecting -> cameFrom
    }

/**
 * On the Recce screen the hardware volume keys do what "Set straight" does. Elsewhere (its settings, the other mode,
 * the mode selection) they keep changing the volume.
 */
fun AppScreen.volumeKeysSetStraight(settingsOpen: Boolean): Boolean =
    this == AppScreen.Running(AppMode.Recce) && !settingsOpen

/** On the Liaison main screen the volume keys reset Odometer 1; in its settings and elsewhere they change the volume. */
fun AppScreen.volumeKeyResetsOdometer(settingsOpen: Boolean): Boolean =
    this == AppScreen.Running(AppMode.Liaison) && !settingsOpen

/** Recce is built for a phone upright on the wheel; every other screen follows the phone. */
fun AppScreen.requiresPortrait(): Boolean = this is AppScreen.Running && mode == AppMode.Recce

class AppNavigator(private val storage: AppSettingsStorage) {
    private val _launchInLastMode = MutableStateFlow(storage.loadLaunchInLastMode())
    private val _keepScreenOn = MutableStateFlow(storage.loadKeepScreenOn())
    private val _volumeKeyResets = MutableStateFlow(storage.loadVolumeKeyResets())
    private val _previousTrackResets = MutableStateFlow(storage.loadPreviousTrackResets())
    private val _useMiles = MutableStateFlow(storage.loadUseMiles())
    private val _osmandWidgets = MutableStateFlow(storage.loadOsmandWidgets())
    private val _slotLayout = MutableStateFlow(storage.loadSlotLayout())
    private val _slotStyles = MutableStateFlow(storage.loadSlotStyles())
    private val _screen = MutableStateFlow(initialScreen())

    val screen: StateFlow<AppScreen> = _screen.asStateFlow()
    val launchInLastMode: StateFlow<Boolean> = _launchInLastMode.asStateFlow()
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()
    val volumeKeyResets: StateFlow<Boolean> = _volumeKeyResets.asStateFlow()
    /** "Previous track" from a headset or a remote resets Odometer 1 while tracking runs (Android only). */
    val previousTrackResets: StateFlow<Boolean> = _previousTrackResets.asStateFlow()
    val useMiles: StateFlow<Boolean> = _useMiles.asStateFlow()

    /** The trip meters are shown as widgets on the OsmAnd map (Android). Off by default: OsmAnd is not even contacted. */
    val osmandWidgets: StateFlow<Boolean> = _osmandWidgets.asStateFlow()
    val slotLayout: StateFlow<SlotLayout> = _slotLayout.asStateFlow()
    val slotStyles: StateFlow<SlotStyles> = _slotStyles.asStateFlow()

    /** Set by [exitRequested]; in memory only. The next [onLaunch] then behaves like a fresh start. */
    private var coldLaunchPending = false

    private fun initialScreen(): AppScreen = launchScreen(active = null)

    /**
     * What a launch shows, from the stored last mode and launch setting: the last mode directly, or the selection.
     * [active] is the mode already doing work (a warm launch); the selection then keeps it as `cameFrom`.
     */
    private fun launchScreen(active: AppMode?): AppScreen {
        val last = storage.loadLastMode()
        return if (last != null && _launchInLastMode.value) {
            AppScreen.Running(last)
        } else {
            AppScreen.Selecting(cameFrom = active)
        }
    }

    /**
     * Called when the activity is launched afresh while the process (and this navigator) is still alive: re-reads the
     * settings and shows what a cold start would. The previously active mode stays the `cameFrom` of the selection, so
     * work in progress (the GPS session) is not stopped and Back returns to it.
     */
    fun onLaunch() {
        val active = if (coldLaunchPending) null else _screen.value.activeMode
        coldLaunchPending = false
        _launchInLastMode.value = storage.loadLaunchInLastMode()
        _keepScreenOn.value = storage.loadKeepScreenOn()
        _volumeKeyResets.value = storage.loadVolumeKeyResets()
        _previousTrackResets.value = storage.loadPreviousTrackResets()
        _useMiles.value = storage.loadUseMiles()
        _osmandWidgets.value = storage.loadOsmandWidgets()
        _slotLayout.value = storage.loadSlotLayout()
        _slotStyles.value = storage.loadSlotStyles()
        _screen.value = launchScreen(active)
    }

    /**
     * Close app: the process may stay alive, so the next [onLaunch] must not keep the previously active mode (that would
     * restart its work). Does not change the visible screen. Consumed by the next [onLaunch] only.
     */
    fun exitRequested() {
        coldLaunchPending = true
    }

    /** Tapping a mode card: the mode becomes the running and the remembered mode at once. */
    fun selectMode(mode: AppMode) {
        if (_screen.value !is AppScreen.Selecting) return
        storage.saveLastMode(mode)
        _screen.value = AppScreen.Running(mode)
    }

    /** Switch mode. */
    fun openSelection() {
        val s = _screen.value as? AppScreen.Running ?: return
        _screen.value = AppScreen.Selecting(cameFrom = s.mode)
    }

    /** True when Back was used up by returning from a selection to the mode it was opened from. */
    fun back(): Boolean {
        val s = _screen.value as? AppScreen.Selecting ?: return false
        val from = s.cameFrom ?: return false
        _screen.value = AppScreen.Running(from)
        return true
    }

    fun setLaunchInLastMode(on: Boolean) {
        storage.saveLaunchInLastMode(on)
        _launchInLastMode.value = on
    }

    fun setKeepScreenOn(on: Boolean) {
        storage.saveKeepScreenOn(on)
        _keepScreenOn.value = on
    }

    fun setVolumeKeyResets(on: Boolean) {
        storage.saveVolumeKeyResets(on)
        _volumeKeyResets.value = on
    }

    fun setPreviousTrackResets(on: Boolean) {
        storage.savePreviousTrackResets(on)
        _previousTrackResets.value = on
    }

    fun setUseMiles(on: Boolean) {
        storage.saveUseMiles(on)
        _useMiles.value = on
    }

    fun setOsmandWidgets(on: Boolean) {
        storage.saveOsmandWidgets(on)
        _osmandWidgets.value = on
    }

    /** A pick in a slot's menu: [type] goes to [slot], the type that was there takes [type]'s old place. */
    fun chooseSlot(slot: Int, type: SlotType) {
        val layout = _slotLayout.value.choose(slot, type)
        storage.saveSlotLayout(layout)
        _slotLayout.value = layout
    }

    /** The colors of [type] (they follow the type, not the slot it is in). */
    fun setSlotColors(type: SlotType, colors: SlotColors) {
        val styles = _slotStyles.value.with(type, colors)
        storage.saveSlotStyles(styles)
        _slotStyles.value = styles
    }
}
