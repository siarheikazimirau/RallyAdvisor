package com.kazimirau.rallyadvisor.app

import com.kazimirau.rallyadvisor.liaison.SlotLayout
import com.kazimirau.rallyadvisor.liaison.SlotStyles

class FakeAppSettingsStorage(
    var lastMode: AppMode? = null,
    var launchInLastMode: Boolean = true,
    var keepScreenOn: Boolean = true,
    var volumeKeyResets: Boolean = true,
    var bleButtonResets: Boolean = false,
    var useMiles: Boolean = false,
    var slotLayout: SlotLayout = SlotLayout(),
    var slotStyles: SlotStyles = SlotStyles(),
) : AppSettingsStorage {
    override fun loadLastMode() = lastMode
    override fun saveLastMode(mode: AppMode) { lastMode = mode }
    override fun loadLaunchInLastMode() = launchInLastMode
    override fun saveLaunchInLastMode(on: Boolean) { launchInLastMode = on }
    override fun loadKeepScreenOn() = keepScreenOn
    override fun saveKeepScreenOn(on: Boolean) { keepScreenOn = on }
    override fun loadVolumeKeyResets() = volumeKeyResets
    override fun saveVolumeKeyResets(on: Boolean) { volumeKeyResets = on }
    override fun loadBleButtonResets() = bleButtonResets
    override fun saveBleButtonResets(on: Boolean) { bleButtonResets = on }
    override fun loadUseMiles() = useMiles
    override fun saveUseMiles(on: Boolean) { useMiles = on }
    override fun loadSlotLayout() = slotLayout
    override fun saveSlotLayout(layout: SlotLayout) { slotLayout = layout }
    override fun loadSlotStyles() = slotStyles
    override fun saveSlotStyles(styles: SlotStyles) { slotStyles = styles }
}
