package com.kazimirau.rallyadvisor.android

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SharedPrefsZeroStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** A file of the tests' own, never the one the app uses, so running the tests cannot clear a saved offset. */
    private val testPrefsName = "recce_test_zero"

    private fun storage() = SharedPrefsZeroStorage(context, testPrefsName)

    @Before
    fun clear() {
        context.getSharedPreferences(testPrefsName, android.content.Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun loadReturnsNullWhenNothingWasSaved() {
        assertNull(storage().load())
    }

    @Test
    fun savedValueSurvivesANewInstance() {
        storage().save(-37.5f)
        assertEquals(-37.5f, storage().load()!!, 0.0001f)
    }

    @Test
    fun zeroIsStoredAsAValueNotAsMissing() {
        storage().save(0f)
        assertEquals(0f, storage().load()!!, 0.0001f)
    }

    @Test
    fun mistypedValueLoadsAsNull() {
        context.getSharedPreferences(testPrefsName, android.content.Context.MODE_PRIVATE)
            .edit().putString("zero_offset_deg", "oops").commit()
        assertNull(storage().load())
    }

    @Test
    fun theTestsDoNotUseTheFileTheAppUses() {
        assertNotEquals(SharedPrefsZeroStorage.DEFAULT_PREFS_NAME, testPrefsName)
    }
}
