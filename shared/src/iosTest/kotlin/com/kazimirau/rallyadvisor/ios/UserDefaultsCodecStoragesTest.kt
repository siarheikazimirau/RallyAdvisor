package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.recce.GradeConfig
import com.kazimirau.rallyadvisor.recce.GradeConfigCodec
import com.kazimirau.rallyadvisor.recce.RecceSettings
import com.kazimirau.rallyadvisor.recce.RecceSettingsCodec
import com.kazimirau.rallyadvisor.recce.ScaleLibrary
import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserDefaultsCodecStoragesTest {
    private val suite = "ra_test_codec_storages"

    private fun clear() = NSUserDefaults.standardUserDefaults.removePersistentDomainForName(suite)

    /** A second handle on the same suite, to write a value of a type the storages never write. */
    private fun raw(): NSUserDefaults = NSUserDefaults(suiteName = suite)

    @BeforeTest fun setUp() = clear()

    @AfterTest fun tearDown() = clear()

    @Test
    fun empty_suites_load_null_or_the_defaults() {
        assertNull(UserDefaultsGradeConfigStorage(suite).load())
        assertNull(UserDefaultsScaleLibraryStorage(suite).load())
        assertEquals(RecceSettings(), UserDefaultsRecceSettingsStorage(suite).load())
    }

    @Test
    fun grade_config_survives_a_second_instance() {
        val config = GradeConfig(hysteresisDeg = 3f)
        UserDefaultsGradeConfigStorage(suite).save(config)
        assertEquals(config, UserDefaultsGradeConfigStorage(suite).load())
    }

    @Test
    fun saving_a_smaller_grade_scale_leaves_no_stale_key() {
        val storage = UserDefaultsGradeConfigStorage(suite)
        storage.save(GradeConfig())
        val smaller = GradeConfig(gradeUpperBoundsDeg = listOf(20f, 40f, 90f))
        storage.save(smaller)
        assertEquals(smaller, UserDefaultsGradeConfigStorage(suite).load())
        assertEquals(GradeConfigCodec.encode(smaller).keys, NsPrefs(suite).all().keys)
    }

    @Test
    fun a_mistyped_grade_value_loads_as_null() {
        UserDefaultsGradeConfigStorage(suite).save(GradeConfig())
        raw().setBool(true, forKey = "scale_v2_dead_zone_deg")
        assertNull(UserDefaultsGradeConfigStorage(suite).load())
    }

    @Test
    fun recce_settings_survive_a_second_instance_with_an_int_delay() {
        val settings = RecceSettings(volumeKeysSetStraight = false, showPeak = false, peakDelayMs = 2500, showAngle = false)
        UserDefaultsRecceSettingsStorage(suite).save(settings)
        assertEquals(settings, UserDefaultsRecceSettingsStorage(suite).load())
    }

    @Test
    fun a_mistyped_recce_setting_falls_back_on_its_own() {
        UserDefaultsRecceSettingsStorage(suite).save(RecceSettings(showPeak = false, showAngle = false))
        raw().setObject("no", forKey = RecceSettingsCodec.KEY_SHOW_ANGLE)
        val loaded = UserDefaultsRecceSettingsStorage(suite).load()
        assertFalse(loaded.showPeak)
        assertTrue(loaded.showAngle)
    }

    @Test
    fun scale_library_survives_a_second_instance() {
        val library = ScaleLibrary.seeded().saveAs("Mine", GradeConfig(hysteresisDeg = 3f))
        UserDefaultsScaleLibraryStorage(suite).save(library)
        assertEquals(library, UserDefaultsScaleLibraryStorage(suite).load())
    }

    @Test
    fun a_mistyped_library_value_loads_as_null() {
        UserDefaultsScaleLibraryStorage(suite).save(ScaleLibrary.seeded())
        raw().setObject("two", forKey = "scales_v3_count")
        assertNull(UserDefaultsScaleLibraryStorage(suite).load())
    }
}
