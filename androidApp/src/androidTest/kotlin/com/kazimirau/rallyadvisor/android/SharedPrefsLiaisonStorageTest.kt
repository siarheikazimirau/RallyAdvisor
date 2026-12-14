package com.kazimirau.rallyadvisor.android

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.kazimirau.rallyadvisor.liaison.LiaisonSnapshot
import com.kazimirau.rallyadvisor.liaison.Odometer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SharedPrefsLiaisonStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val testPrefsName = "liaison_test"

    private fun storage() = SharedPrefsLiaisonStorage(context, testPrefsName)
    private fun edit(block: android.content.SharedPreferences.Editor.() -> Unit) =
        context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE).edit().apply(block).commit()

    @Before
    fun clear() {
        edit { clear() }
    }

    @Test
    fun loadReturnsNullWhenNothingWasSaved() {
        assertNull(storage().load())
    }

    @Test
    fun aSnapshotSurvivesANewInstance() {
        storage().save(LiaisonSnapshot(12_345_000L, 987_000L, 1_700_000_000_000L))
        assertEquals(LiaisonSnapshot(12_345_000L, 987_000L, 1_700_000_000_000L), storage().load())
    }

    @Test
    fun aMissingArrivalLoadsAsNullAndSavingNullRemovesIt() {
        storage().save(LiaisonSnapshot(1L, 2L, 5L))
        storage().save(LiaisonSnapshot(1L, 2L, null))
        assertEquals(LiaisonSnapshot(1L, 2L, null), storage().load())
    }

    @Test
    fun anOdometerOutOfRangeLoadsAsNothing() {
        edit { putLong("odo1_mm", -1L); putLong("odo2_mm", 5L) }
        assertNull(storage().load())
        edit { putLong("odo1_mm", 5L); putLong("odo2_mm", Odometer.WRAP_MM) }
        assertNull(storage().load())
    }

    @Test
    fun aValueOfTheWrongTypeLoadsAsNothingInsteadOfCrashing() {
        edit { putString("odo1_mm", "abc"); putLong("odo2_mm", 5L) }
        assertNull(storage().load())
    }

    @Test
    fun anArrivalOfTheWrongTypeIsIgnoredButTheOdometersLoad() {
        edit { putLong("odo1_mm", 7L); putLong("odo2_mm", 8L); putString("arrival_ms", "soon") }
        assertEquals(LiaisonSnapshot(7L, 8L, null), storage().load())
    }

    @Test
    fun theStoppedFlagRoundTrips() {
        storage().save(LiaisonSnapshot(1L, 2L, null, stoppedByUser = true))
        assertEquals(LiaisonSnapshot(1L, 2L, null, stoppedByUser = true), storage().load())
        storage().save(LiaisonSnapshot(1L, 2L, null, stoppedByUser = false))
        assertEquals(LiaisonSnapshot(1L, 2L, null, stoppedByUser = false), storage().load())
    }

    @Test
    fun aMissingStoppedFlagLoadsAsFalse() {
        edit { putLong("odo1_mm", 7L); putLong("odo2_mm", 8L) }
        assertEquals(LiaisonSnapshot(7L, 8L, null, stoppedByUser = false), storage().load())
    }

    @Test
    fun aStoppedFlagOfTheWrongTypeLoadsAsFalseAndTheOdometersStillLoad() {
        edit { putLong("odo1_mm", 7L); putLong("odo2_mm", 8L); putString("stopped_by_user", "yes") }
        assertEquals(LiaisonSnapshot(7L, 8L, null, stoppedByUser = false), storage().load())
    }
}
