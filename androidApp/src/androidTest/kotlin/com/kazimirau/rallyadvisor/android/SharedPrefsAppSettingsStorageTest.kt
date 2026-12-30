package com.kazimirau.rallyadvisor.android

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.kazimirau.rallyadvisor.app.AppMode
import com.kazimirau.rallyadvisor.liaison.SlotBackground
import com.kazimirau.rallyadvisor.liaison.SlotColors
import com.kazimirau.rallyadvisor.liaison.SlotDigits
import com.kazimirau.rallyadvisor.liaison.SlotLayout
import com.kazimirau.rallyadvisor.liaison.SlotStyles
import com.kazimirau.rallyadvisor.liaison.SlotType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SharedPrefsAppSettingsStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val testPrefsName = "app_settings_test"

    private fun storage() = SharedPrefsAppSettingsStorage(context, testPrefsName)

    @Before
    fun clear() {
        context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun defaultsWhenNothingWasSaved() {
        assertNull(storage().loadLastMode())
        assertTrue(storage().loadLaunchInLastMode())
        assertTrue(storage().loadKeepScreenOn())
        assertTrue(storage().loadVolumeKeyResets())
        assertFalse(storage().loadPreviousTrackResets())
        assertFalse(storage().loadUseMiles())
        assertFalse(storage().loadOsmandWidgets())
        assertEquals(SlotLayout(), storage().loadSlotLayout())
        assertEquals(SlotStyles(), storage().loadSlotStyles())
    }

    @Test
    fun valuesSurviveANewInstance() {
        storage().saveLastMode(AppMode.Liaison)
        storage().saveLaunchInLastMode(false)
        storage().saveKeepScreenOn(false)
        storage().saveVolumeKeyResets(false)
        storage().savePreviousTrackResets(true)
        storage().saveUseMiles(true)
        storage().saveOsmandWidgets(true)
        val custom = SlotLayout(listOf(SlotType.Speed, SlotType.Odometer1, SlotType.Odometer2))
        storage().saveSlotLayout(custom)
        val styles = SlotStyles().with(SlotType.Odometer1, SlotColors(SlotBackground.Navy, SlotDigits.Teal))
        storage().saveSlotStyles(styles)
        assertEquals(AppMode.Liaison, storage().loadLastMode())
        assertFalse(storage().loadLaunchInLastMode())
        assertFalse(storage().loadKeepScreenOn())
        assertFalse(storage().loadVolumeKeyResets())
        assertTrue(storage().loadPreviousTrackResets())
        assertTrue(storage().loadUseMiles())
        assertTrue(storage().loadOsmandWidgets())
        assertEquals(custom, storage().loadSlotLayout())
        assertEquals(styles, storage().loadSlotStyles())
    }

    @Test
    fun anUnknownModeNameLoadsAsNull() {
        context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE).edit().putString("last_mode", "Race").commit()
        assertNull(storage().loadLastMode())
    }

    @Test
    fun aMistypedValueLoadsAsTheDefault() {
        context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE).edit()
            .putString("volume_key_resets", "yes").putString("use_miles", "yes")
            .putString("previous_track_resets", "yes").putString("osmand_widgets", "yes").commit()
        assertTrue(storage().loadVolumeKeyResets())
        assertFalse(storage().loadPreviousTrackResets())
        assertFalse(storage().loadUseMiles())
        assertFalse(storage().loadOsmandWidgets())
    }

    @Test
    fun aDamagedLayoutLoadsAsTheDefault() {
        val prefs = context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE)
        prefs.edit().putString("liaison_slots", "speed,speed,odometer1").commit()
        assertEquals(SlotLayout(), storage().loadSlotLayout())
        prefs.edit().remove("liaison_slots").putInt("liaison_slots", 3).commit()
        assertEquals(SlotLayout(), storage().loadSlotLayout())
    }

    @Test
    fun damagedColorsLoadAsTheDefault() {
        val prefs = context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE)
        prefs.edit().putString("liaison_slot_colors", "speed=slate").commit()
        assertEquals(SlotStyles(), storage().loadSlotStyles())
        prefs.edit().remove("liaison_slot_colors").putInt("liaison_slot_colors", 3).commit()
        assertEquals(SlotStyles(), storage().loadSlotStyles())
    }
}
