package com.kazimirau.rallyadvisor.liaison

/** What the settings show about the RallyAdvisor Bluetooth button. [Binding]: no button yet, one has to be pressed. */
enum class BleButtonStatus { Off, NoPermission, BluetoothOff, Binding, Searching, Connected }

/**
 * What the button's firmware (`firmware/ble-button`, see its README) and the app agree on.
 *
 * The phone has one random key. A free button that was just pressed takes the key of the phone that connects, and from
 * then on works with that key only. The first [ID_LENGTH] bytes of the key are public: a button shows them in its
 * advert, so that a phone knows its own button and leaves the others alone.
 */
object BleButtonProtocol {
    const val SERVICE = "6b1f0001-3c5e-4c0b-9d57-5a3f7e2ab6c4"
    const val PRESS = "6b1f0002-3c5e-4c0b-9d57-5a3f7e2ab6c4"
    const val KEY = "6b1f0003-3c5e-4c0b-9d57-5a3f7e2ab6c4"

    /** The company number of the advert data: the one kept for tests, there is no registered one. */
    const val COMPANY = 0xFFFF
    const val KEY_LENGTH = 20
    const val ID_LENGTH = 4

    enum class Event { Up, Down, Accepted, Refused }

    /** The button sends [press count, event]. Null for anything else. */
    fun event(value: ByteArray): Event? = if (value.size == 2) Event.entries.getOrNull(value[1].toInt()) else null

    /**
     * Whether to connect to a button with this [advert]: one that [key] owns, or, while [binding], a free one that was
     * just pressed.
     */
    fun isForMe(advert: ByteArray?, key: ByteArray, binding: Boolean): Boolean {
        if (advert == null || advert.size != 1 + ID_LENGTH) return false
        return when (advert[0].toInt()) {
            WAITS_FOR_OWNER -> binding
            OWNED -> (0 until ID_LENGTH).all { advert[1 + it] == key[it] }
            else -> false
        }
    }

    /** How the key is kept in the settings. */
    fun keyToText(key: ByteArray): String = key.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

    /** Null when [text] is missing or is not a key. */
    fun keyFromText(text: String?): ByteArray? {
        if (text == null || text.length != 2 * KEY_LENGTH) return null
        val bytes = text.chunked(2).map { (it.toIntOrNull(16) ?: return null).toByte() }
        return bytes.toByteArray()
    }

    private const val WAITS_FOR_OWNER = 1
    private const val OWNED = 2
}
