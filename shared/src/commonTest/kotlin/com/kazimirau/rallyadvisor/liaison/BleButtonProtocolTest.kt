package com.kazimirau.rallyadvisor.liaison

import com.kazimirau.rallyadvisor.liaison.BleButtonProtocol.Event
import com.kazimirau.rallyadvisor.liaison.BleButtonProtocol.event
import com.kazimirau.rallyadvisor.liaison.BleButtonProtocol.isForMe
import com.kazimirau.rallyadvisor.liaison.BleButtonProtocol.keyFromText
import com.kazimirau.rallyadvisor.liaison.BleButtonProtocol.keyToText
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BleButtonProtocolTest {
    private val key = ByteArray(BleButtonProtocol.KEY_LENGTH) { (it + 200).toByte() }
    private val free = byteArrayOf(0, 0, 0, 0, 0)
    private val pressed = byteArrayOf(1, 0, 0, 0, 0)
    private val mine = byteArrayOf(2) + key.copyOf(4)
    private val foreign = byteArrayOf(2, 9, 9, 9, 9)

    @Test
    fun eventsAreReadFromTheSecondByte() {
        assertEquals(Event.Up, event(byteArrayOf(7, 0)))
        assertEquals(Event.Down, event(byteArrayOf(-1, 1)))
        assertEquals(Event.Accepted, event(byteArrayOf(0, 2)))
        assertEquals(Event.Refused, event(byteArrayOf(0, 3)))
    }

    @Test
    fun anythingElseIsNoEvent() {
        listOf(byteArrayOf(), byteArrayOf(1), byteArrayOf(1, 1, 1), byteArrayOf(1, 4), byteArrayOf(1, -1)).forEach { assertNull(event(it)) }
    }

    @Test
    fun ownButtonIsAlwaysForMe() {
        assertTrue(isForMe(mine, key, binding = false))
        assertTrue(isForMe(mine, key, binding = true))
    }

    @Test
    fun aButtonOfAnotherPhoneIsNeverForMe() {
        assertFalse(isForMe(foreign, key, binding = false))
        assertFalse(isForMe(foreign, key, binding = true))
    }

    @Test
    fun aFreeButtonHasToBePressedWhileBinding() {
        assertFalse(isForMe(free, key, binding = true))
        assertTrue(isForMe(pressed, key, binding = true))
        assertFalse(isForMe(pressed, key, binding = false))
    }

    @Test
    fun theKeySurvivesSaving() {
        assertContentEquals(key, keyFromText(keyToText(key)))
        assertEquals("c8c9", keyToText(key).take(4))
    }

    @Test
    fun aBrokenSavedKeyIsNoKey() {
        listOf(null, "", "c8", "zz".repeat(BleButtonProtocol.KEY_LENGTH), "00".repeat(BleButtonProtocol.KEY_LENGTH + 1)).forEach {
            assertNull(keyFromText(it))
        }
    }

    @Test
    fun aBrokenAdvertIsNotForMe() {
        listOf(null, byteArrayOf(), byteArrayOf(1), byteArrayOf(2, 1), byteArrayOf(7, 0, 0, 0, 0)).forEach {
            assertFalse(isForMe(it, key, binding = true))
        }
    }
}
