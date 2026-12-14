package com.kazimirau.rallyadvisor.android

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.kazimirau.rallyadvisor.recce.GradeConfig
import com.kazimirau.rallyadvisor.recce.GradeScalePreset
import com.kazimirau.rallyadvisor.recce.gradeConfigFromWholeDegrees
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SharedPrefsGradeConfigStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** A file of the tests' own, never the one the app uses, so running the tests cannot clear saved thresholds. */
    private val testPrefsName = "recce_test_grade_config"
    private val prefs = context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE)

    private fun storage() = SharedPrefsGradeConfigStorage(context, testPrefsName)

    private val custom = GradeConfig(
        deadZoneDeg = 12f,
        gradeUpperBoundsDeg = listOf(30f, 80f),
        labels = listOf("FLAT", "a b", "H"),
        hysteresisDeg = 5f,
    )

    @Before
    fun clear() {
        prefs.edit().clear().commit()
    }

    private fun putOld(deadZone: Int, bounds: List<Int>, hysteresis: Int) {
        val editor = prefs.edit()
        editor.putInt("grade_dead_zone_deg", deadZone)
        bounds.forEachIndexed { i, v -> editor.putInt("grade_bound_${i + 1}_deg", v) }
        editor.putInt("grade_hysteresis_deg", hysteresis)
        editor.commit()
    }

    private fun putNew(deadZone: Int, bounds: List<Int>, hysteresis: Int, labels: List<String>) {
        val editor = prefs.edit()
        editor.putInt("scale_v2_version", 1)
        editor.putInt("scale_v2_count", labels.size)
        editor.putInt("scale_v2_dead_zone_deg", deadZone)
        editor.putInt("scale_v2_hysteresis_deg", hysteresis)
        bounds.forEachIndexed { i, v -> editor.putInt("scale_v2_bound_${i}_deg", v) }
        labels.forEachIndexed { i, v -> editor.putString("scale_v2_label_$i", v) }
        editor.commit()
    }

    @Test
    fun loadReturnsNullWhenNothingWasSaved() {
        assertNull(storage().load())
    }

    @Test
    fun aSavedPresetSurvivesANewInstance() {
        storage().save(GradeScalePreset.SIX_TO_ONE.config())
        assertEquals(GradeScalePreset.SIX_TO_ONE.config(), storage().load())
    }

    @Test
    fun aSavedCustomScaleSurvivesWithItsLabelsAndDefaultTimings() {
        storage().save(custom)
        val loaded = storage().load()
        assertNotNull(loaded)
        assertEquals(custom, loaded)
        assertEquals(1000L, loaded!!.peakResetMs)
        assertEquals(500L, loaded.staleAfterMs)
    }

    @Test
    fun storedValuesWrittenUnderTheDocumentedKeysLoadAsTheConfig() {
        // The literal key strings (via putNew), not the implementation's constants, so a renamed key fails here.
        putNew(20, listOf(50, 100, 160, 250, 370), 6, listOf("FLAT", "MED", "a", "b", "c", "HAIR"))
        val loaded = storage().load()
        assertNotNull(loaded)
        assertEquals(
            gradeConfigFromWholeDegrees(20, listOf(50, 100, 160, 250, 370), 6, listOf("FLAT", "MED", "a", "b", "c", "HAIR")),
            loaded,
        )
    }

    @Test
    fun saveWritesTheDocumentedKeys() {
        storage().save(custom)
        assertEquals(1, prefs.getInt("scale_v2_version", -1))
        assertEquals(3, prefs.getInt("scale_v2_count", -1))
        assertEquals(12, prefs.getInt("scale_v2_dead_zone_deg", -1))
        assertEquals(5, prefs.getInt("scale_v2_hysteresis_deg", -1))
        assertEquals(30, prefs.getInt("scale_v2_bound_0_deg", -1))
        assertEquals(80, prefs.getInt("scale_v2_bound_1_deg", -1))
        assertEquals("FLAT", prefs.getString("scale_v2_label_0", null))
        assertEquals("a b", prefs.getString("scale_v2_label_1", null))
        assertEquals("H", prefs.getString("scale_v2_label_2", null))
    }

    @Test
    fun theOldKeysMigrateToSixGradesLabelledSixDownToOne() {
        putOld(15, listOf(45, 90, 150, 240, 360), 5)
        val loaded = storage().load()
        assertNotNull(loaded)
        assertEquals(gradeConfigFromWholeDegrees(15, listOf(45, 90, 150, 240, 360), 5), loaded)
        assertEquals(listOf("6", "5", "4", "3", "2", "1"), loaded!!.labels)
    }

    @Test
    fun theNewFormatWinsOverTheOldKeys() {
        putOld(15, listOf(45, 90, 150, 240, 360), 5)
        storage().save(GradeScalePreset.ONE_TO_NINE.config())
        assertEquals(GradeScalePreset.ONE_TO_NINE.config(), storage().load())
    }

    @Test
    fun savingNeverWritesOrDeletesTheOldKeys() {
        putOld(15, listOf(45, 90, 150, 240, 360), 5)
        storage().save(GradeScalePreset.SIX_TO_ONE.config())
        assertEquals(15, prefs.getInt("grade_dead_zone_deg", -1))
        assertEquals(listOf(45, 90, 150, 240, 360), (1..5).map { prefs.getInt("grade_bound_${it}_deg", -1) })
        assertEquals(5, prefs.getInt("grade_hysteresis_deg", -1))
    }

    @Test
    fun savingASmallerScaleRemovesTheStaleKeysOfTheLargerOne() {
        storage().save(GradeScalePreset.ONE_TO_NINE.config())
        storage().save(custom)
        assertTrue(prefs.contains("scale_v2_label_2"))
        assertFalse(prefs.contains("scale_v2_label_3"))
        assertFalse(prefs.contains("scale_v2_label_8"))
        assertFalse(prefs.contains("scale_v2_bound_2_deg"))
        assertFalse(prefs.contains("scale_v2_bound_7_deg"))
        assertEquals(custom, storage().load())
    }

    @Test
    fun aMissingNewKeyGivesNull() {
        storage().save(GradeScalePreset.ONE_TO_SIX.config())
        prefs.edit().remove("scale_v2_label_2").commit()
        assertNull(storage().load())
    }

    @Test
    fun aValueOfTheWrongTypeGivesNull() {
        storage().save(GradeScalePreset.ONE_TO_SIX.config())
        prefs.edit().putString("scale_v2_count", "six").commit()
        assertNull(storage().load())
    }

    @Test
    fun theTestsDoNotUseTheFileTheAppUses() {
        assertNotEquals(SharedPrefsGradeConfigStorage.DEFAULT_PREFS_NAME, testPrefsName)
    }
}
