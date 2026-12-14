package com.kazimirau.rallyadvisor.android

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.kazimirau.rallyadvisor.recce.GradeScalePreset
import com.kazimirau.rallyadvisor.recce.ScaleLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SharedPrefsScaleLibraryStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** A file of the tests' own, never the one the app uses, so running the tests cannot clear saved scales. */
    private val testPrefsName = "recce_test_scale_library"
    private val prefs = context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE)

    private fun storage() = SharedPrefsScaleLibraryStorage(context, testPrefsName)

    private fun library(count: Int): ScaleLibrary {
        val seeded = ScaleLibrary.seeded()
        var library = seeded
        if (count < seeded.items.size) {
            repeat(seeded.items.size - count) { library = library.delete(library.items.size - 1) }
        } else {
            for (i in seeded.items.size until count) {
                library = library.saveAs("Mine $i", GradeScalePreset.ONE_TO_SIX.config())
            }
        }
        return library
    }

    @Before
    fun clear() {
        prefs.edit().clear().commit()
    }

    @Test
    fun nothingStoredLoadsNull() {
        assertNull(storage().load())
    }

    @Test
    fun saveThenLoadRoundTrips() {
        val seeded = ScaleLibrary.seeded()
        storage().save(seeded)
        assertEquals(seeded, storage().load())

        val three = library(3)
        assertEquals(3, three.items.size)
        storage().save(three)
        assertEquals(three, storage().load())
    }

    @Test
    fun savingAShorterLibraryRemovesStaleKeys() {
        storage().save(library(5))
        assertTrue(prefs.all.keys.any { it.startsWith("scales_v3_4_") })
        val two = library(2)
        storage().save(two)
        assertEquals(two, storage().load())
        assertFalse(prefs.all.keys.any { it.startsWith("scales_v3_2_") })
        assertFalse(prefs.all.keys.any { it.startsWith("scales_v3_4_") })
        assertTrue(prefs.all.keys.any { it.startsWith("scales_v3_1_") })
    }

    @Test
    fun mistypedValueLoadsNull() {
        storage().save(ScaleLibrary.seeded())
        prefs.edit().putString("scales_v3_count", "four").commit()
        assertNull(storage().load())
    }

    @Test
    fun doesNotTouchTheAppliedConfigKeys() {
        prefs.edit().putInt("scale_v2_version", 1).commit()
        storage().save(ScaleLibrary.seeded())
        assertEquals(1, prefs.getInt("scale_v2_version", -1))
        assertNotNull(storage().load())
    }

    @Test
    fun testFileIsNotTheRealOne() {
        assertNotEquals(SharedPrefsScaleLibraryStorage.DEFAULT_PREFS_NAME, testPrefsName)
    }
}
