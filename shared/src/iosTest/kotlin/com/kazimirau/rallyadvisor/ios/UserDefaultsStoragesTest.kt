package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.app.AppMode
import com.kazimirau.rallyadvisor.liaison.LiaisonSnapshot
import com.kazimirau.rallyadvisor.liaison.Odometer
import com.kazimirau.rallyadvisor.liaison.SlotColors
import com.kazimirau.rallyadvisor.liaison.SlotDigits
import com.kazimirau.rallyadvisor.liaison.SlotLayout
import com.kazimirau.rallyadvisor.liaison.SlotStyles
import com.kazimirau.rallyadvisor.liaison.SlotType
import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserDefaultsStoragesTest {
    private val suite = "ra_test_storages"

    private fun clear() = NSUserDefaults.standardUserDefaults.removePersistentDomainForName(suite)

    /** Writes a value of a type the storages never write, as a stale or damaged file would hold. */
    private fun raw(): NSUserDefaults = NSUserDefaults(suiteName = suite)

    @BeforeTest fun setUp() = clear()

    @AfterTest fun tearDown() = clear()

    @Test
    fun empty_app_settings_load_the_defaults() {
        val s = UserDefaultsAppSettingsStorage(suite)
        assertNull(s.loadLastMode())
        assertTrue(s.loadLaunchInLastMode())
        assertTrue(s.loadKeepScreenOn())
        assertTrue(s.loadVolumeKeyResets())
        assertFalse(s.loadPreviousTrackResets())
        assertFalse(s.loadUseMiles())
        assertFalse(s.loadOsmandWidgets())
        assertEquals(SlotLayout(), s.loadSlotLayout())
        assertEquals(SlotStyles(), s.loadSlotStyles())
    }

    @Test
    fun app_settings_survive_a_second_instance() {
        val layout = SlotLayout().choose(0, SlotType.Speed)
        val styles = SlotStyles().with(SlotType.Speed, SlotColors(digits = SlotDigits.entries.last()))
        UserDefaultsAppSettingsStorage(suite).apply {
            saveLastMode(AppMode.Liaison)
            saveLaunchInLastMode(false)
            saveKeepScreenOn(false)
            saveVolumeKeyResets(false)
            savePreviousTrackResets(true)
            saveUseMiles(true)
            saveOsmandWidgets(true)
            saveSlotLayout(layout)
            saveSlotStyles(styles)
        }
        val s = UserDefaultsAppSettingsStorage(suite)
        assertEquals(AppMode.Liaison, s.loadLastMode())
        assertFalse(s.loadLaunchInLastMode())
        assertFalse(s.loadKeepScreenOn())
        assertFalse(s.loadVolumeKeyResets())
        assertTrue(s.loadPreviousTrackResets())
        assertTrue(s.loadUseMiles())
        assertTrue(s.loadOsmandWidgets())
        assertEquals(layout, s.loadSlotLayout())
        assertEquals(styles, s.loadSlotStyles())
    }

    @Test
    fun a_mistyped_app_setting_loads_its_default() {
        raw().setObject("yes", forKey = "launch_in_last_mode")
        raw().setBool(true, forKey = "last_mode")
        assertTrue(UserDefaultsAppSettingsStorage(suite).loadLaunchInLastMode())
        assertNull(UserDefaultsAppSettingsStorage(suite).loadLastMode())
    }

    @Test
    fun zero_offset_survives_a_second_instance_as_a_float() {
        assertNull(UserDefaultsZeroStorage(suite).load())
        UserDefaultsZeroStorage(suite).save(3.5f)
        assertEquals(3.5f, UserDefaultsZeroStorage(suite).load())
    }

    @Test
    fun a_mistyped_zero_offset_loads_as_null() {
        raw().setBool(true, forKey = "zero_offset_deg")
        assertNull(UserDefaultsZeroStorage(suite).load())
        raw().setObject("3.5", forKey = "zero_offset_deg")
        assertNull(UserDefaultsZeroStorage(suite).load())
    }

    @Test
    fun liaison_snapshot_survives_a_second_instance() {
        assertNull(UserDefaultsLiaisonStorage(suite).load())
        val snapshot = LiaisonSnapshot(1_234_567L, 89L, 1_700_000_000_000L, true)
        UserDefaultsLiaisonStorage(suite).save(snapshot)
        assertEquals(snapshot, UserDefaultsLiaisonStorage(suite).load())
    }

    @Test
    fun a_null_arrival_removes_the_stored_one() {
        UserDefaultsLiaisonStorage(suite).save(LiaisonSnapshot(1L, 2L, 5L))
        UserDefaultsLiaisonStorage(suite).save(LiaisonSnapshot(1L, 2L, null))
        assertNull(UserDefaultsLiaisonStorage(suite).load()?.arrivalMillis)
    }

    @Test
    fun a_mistyped_or_out_of_range_odometer_loads_as_null() {
        // 5, not 1: NSUserDefaults treats true as equal to 1 and would skip the write.
        UserDefaultsLiaisonStorage(suite).save(LiaisonSnapshot(5L, 2L, null))
        raw().setBool(true, forKey = "odo1_mm")
        assertNull(UserDefaultsLiaisonStorage(suite).load())
        raw().setInteger(Odometer.WRAP_MM, forKey = "odo1_mm")
        assertNull(UserDefaultsLiaisonStorage(suite).load())
    }
}
