package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BleButtonProtocolTest {
    @Test
    fun onlyDownIsAPress() {
        assertTrue(BleButtonProtocol.isPress(byteArrayOf(7, 1)))
        assertTrue(BleButtonProtocol.isPress(byteArrayOf(-1, 1)))
        assertFalse(BleButtonProtocol.isPress(byteArrayOf(7, 0)))
    }

    @Test
    fun anythingElseIsIgnored() {
        assertFalse(BleButtonProtocol.isPress(byteArrayOf()))
        assertFalse(BleButtonProtocol.isPress(byteArrayOf(1)))
        assertFalse(BleButtonProtocol.isPress(byteArrayOf(1, 1, 1)))
        assertFalse(BleButtonProtocol.isPress(byteArrayOf(1, 2)))
    }
}
