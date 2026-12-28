package com.kazimirau.rallyadvisor.liaison

/** What the settings show about the RallyAdvisor Bluetooth button. */
enum class BleButtonStatus { Off, NoPermission, BluetoothOff, Searching, Connected }

/** What the button's firmware (`firmware/ble-button`) and the app agree on. */
object BleButtonProtocol {
    const val SERVICE = "6b1f0001-3c5e-4c0b-9d57-5a3f7e2ab6c4"
    const val PRESS = "6b1f0002-3c5e-4c0b-9d57-5a3f7e2ab6c4"

    /** The button sends [press count, 1 for down or 0 for up] on every change; only "down" counts. */
    fun isPress(value: ByteArray): Boolean = value.size == 2 && value[1] == 1.toByte()
}
