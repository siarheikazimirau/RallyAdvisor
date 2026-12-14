package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FakeZeroStorage(var value: Float? = null) : ZeroStorage {
    var saveCount = 0
    override fun load(): Float? = value
    override fun save(offsetDeg: Float) {
        value = offsetDeg
        saveCount++
    }
}

class ZeroReferenceTest {
    @Test
    fun startsUncalibratedWithZeroOffset() {
        val zero = ZeroReference(FakeZeroStorage())
        assertFalse(zero.isCalibrated)
        assertEquals(0f, zero.offsetDeg)
    }

    @Test
    fun setStraightCapturesAndSavesTheOffset() {
        val storage = FakeZeroStorage()
        val zero = ZeroReference(storage)
        zero.setStraight(12f)
        assertTrue(zero.isCalibrated)
        assertEquals(12f, zero.offsetDeg)
        assertEquals(12f, storage.value)
    }

    @Test
    fun secondSetStraightAddsToTheExistingOffset() {
        val zero = ZeroReference(FakeZeroStorage())
        zero.setStraight(12f)
        zero.setStraight(8f)
        assertEquals(20f, zero.offsetDeg)
    }

    @Test
    fun offsetIsWrappedIntoHalfOpenRange() {
        val zero = ZeroReference(FakeZeroStorage(170f))
        zero.setStraight(20f)
        assertEquals(-170f, zero.offsetDeg)
    }

    @Test
    fun reloadsFromStorage() {
        val storage = FakeZeroStorage()
        ZeroReference(storage).setStraight(20f)
        val reloaded = ZeroReference(storage)
        assertTrue(reloaded.isCalibrated)
        assertEquals(20f, reloaded.offsetDeg)
    }

    @Test
    fun nothingIsSavedUntilSetStraightIsCalled() {
        val storage = FakeZeroStorage()
        ZeroReference(storage)
        assertNull(storage.value)
        assertEquals(0, storage.saveCount)
    }

    @Test
    fun nonFiniteStoredValueCountsAsNothingStored() {
        for (bad in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            val zero = ZeroReference(FakeZeroStorage(bad))
            assertFalse(zero.isCalibrated, "stored $bad")
            assertEquals(0f, zero.offsetDeg, "stored $bad")
        }
    }

    @Test
    fun storedZeroIsCalibrated() {
        val zero = ZeroReference(FakeZeroStorage(0f))
        assertTrue(zero.isCalibrated)
        assertEquals(0f, zero.offsetDeg)
    }

    @Test
    fun setStraightIgnoresNonFiniteAngles() {
        val storage = FakeZeroStorage()
        val zero = ZeroReference(storage)
        zero.setStraight(Float.NaN)
        zero.setStraight(Float.POSITIVE_INFINITY)
        assertFalse(zero.isCalibrated)
        assertEquals(0f, zero.offsetDeg)
        assertEquals(0, storage.saveCount)
        assertNull(storage.value)
    }
}
