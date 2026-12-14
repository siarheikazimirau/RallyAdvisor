package com.kazimirau.rallyadvisor.android

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.kazimirau.rallyadvisor.recce.RecceSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test

class SharedPrefsRecceSettingsStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** A file of the tests' own, never the one the app uses, so running the tests cannot clear saved settings. */
    private val testPrefsName = "recce_test_app_settings"
    private val prefs = context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE)

    /** Named like the grade config tests' file; a save must leave it alone. */
    private val otherPrefsName = "recce_test_grade_config"
    private val otherPrefs = context.getSharedPreferences(otherPrefsName, Context.MODE_PRIVATE)

    private fun storage() = SharedPrefsRecceSettingsStorage(context, testPrefsName)

    @Before
    fun clear() {
        prefs.edit().clear().commit()
        otherPrefs.edit().clear().commit()
    }

    @Test
    fun nothingStoredLoadsDefaults() {
        assertEquals(RecceSettings(), storage().load())
    }

    @Test
    fun saveThenLoadRoundTrips() {
        val settings = RecceSettings(
            volumeKeysSetStraight = false,
            showPeak = false,
            peakDelayMs = 2500,
            showAngle = false,
        )
        storage().save(settings)
        assertEquals(settings, storage().load())
    }

    @Test
    fun badValueFallsBackPerField() {
        storage().save(RecceSettings(volumeKeysSetStraight = false, showPeak = true, peakDelayMs = 3000, showAngle = false))
        prefs.edit()
            .putString("peak_delay_ms", "fast")
            .putInt("show_peak", 1)
            .commit()
        assertEquals(
            RecceSettings(volumeKeysSetStraight = false, showPeak = true, peakDelayMs = RecceSettings.DEFAULT_PEAK_DELAY_MS, showAngle = false),
            storage().load(),
        )
    }

    @Test
    fun outOfRangeDelayLoadsDefault() {
        for (bad in listOf(50, 9999)) {
            prefs.edit().clear().putInt("peak_delay_ms", bad).putBoolean("show_angle", false).commit()
            val loaded = storage().load()
            assertEquals(RecceSettings.DEFAULT_PEAK_DELAY_MS, loaded.peakDelayMs)
            assertEquals(false, loaded.showAngle)
        }
    }

    @Test
    fun testFileIsNotTheRealOne() {
        assertNotEquals(SharedPrefsRecceSettingsStorage.DEFAULT_PREFS_NAME, testPrefsName)
    }

    @Test
    fun doesNotTouchOtherFiles() {
        otherPrefs.edit().putInt("some_key", 7).commit()
        storage().save(RecceSettings(peakDelayMs = 200))
        assertEquals(7, otherPrefs.getInt("some_key", -1))
        assertEquals(setOf("some_key"), otherPrefs.all.keys)
    }
}
