package com.kazimirau.rallyadvisor.recce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecceSettingsTest {
    @Test
    fun defaultsKeepTodaysBehaviour() {
        val s = RecceSettings()
        assertTrue(s.volumeKeysSetStraight)
        assertTrue(s.showPeak)
        assertTrue(s.showAngle)
        assertEquals(1000, s.peakDelayMs)
    }

    @Test
    fun peakDelayOutsideTheRangeIsRejected() {
        assertFailsWith<IllegalArgumentException> { RecceSettings(peakDelayMs = 99) }
        assertFailsWith<IllegalArgumentException> { RecceSettings(peakDelayMs = 5001) }
        assertEquals(100, RecceSettings(peakDelayMs = 100).peakDelayMs)
        assertEquals(5000, RecceSettings(peakDelayMs = 5000).peakDelayMs)
    }

    @Test
    fun parseAcceptsTheValidForms() {
        assertEquals(1000, parsePeakDelaySeconds("1"))
        assertEquals(100, parsePeakDelaySeconds("0.1"))
        assertEquals(100, parsePeakDelaySeconds("0,1"))
        assertEquals(2500, parsePeakDelaySeconds("2,5"))
        assertEquals(5000, parsePeakDelaySeconds("5"))
        assertEquals(5000, parsePeakDelaySeconds("5.00"))
        assertEquals(250, parsePeakDelaySeconds("0.25"))
        assertEquals(2000, parsePeakDelaySeconds(" 2 "))
        assertEquals(1500, parsePeakDelaySeconds("1.5"))
    }

    @Test
    fun parseRejectsTheRest() {
        val bad = listOf(
            "", "   ", "abc", "0", "0.05", "0.09", "5.01", "5.1", "1.234", ".5", "5.", "-1", "1e1", "1.2.3",
            "1,2,3", "1".repeat(40),
        )
        for (text in bad) assertNull(parsePeakDelaySeconds(text), "expected null for \"$text\"")
    }

    @Test
    fun formatMatchesTheSpec() {
        assertEquals("1", formatPeakDelaySeconds(1000))
        assertEquals("0.1", formatPeakDelaySeconds(100))
        assertEquals("2.5", formatPeakDelaySeconds(2500))
        assertEquals("1.25", formatPeakDelaySeconds(1250))
        assertEquals("5", formatPeakDelaySeconds(5000))
        for (x in listOf("0.1", "2.5", "1.25", "5")) {
            assertEquals(x, formatPeakDelaySeconds(parsePeakDelaySeconds(x)!!))
        }
    }

    @Test
    fun codecRoundTrips() {
        val defaults = RecceSettings()
        assertEquals(defaults, RecceSettingsCodec.decode(RecceSettingsCodec.encode(defaults)))
        val custom = RecceSettings(volumeKeysSetStraight = false, showPeak = false, peakDelayMs = 2500, showAngle = false)
        assertEquals(custom, RecceSettingsCodec.decode(RecceSettingsCodec.encode(custom)))
    }

    @Test
    fun codecEncodesTheExactKeys() {
        val map = RecceSettingsCodec.encode(
            RecceSettings(volumeKeysSetStraight = false, showPeak = true, peakDelayMs = 2500, showAngle = false),
        )
        assertEquals(
            setOf("volume_keys_set_straight", "show_peak", "peak_delay_ms", "show_angle"),
            map.keys,
        )
        assertEquals(false, map["volume_keys_set_straight"])
        assertEquals(true, map["show_peak"])
        assertEquals(2500, map["peak_delay_ms"])
        assertEquals(false, map["show_angle"])
    }

    @Test
    fun codecBadValueFallsBackPerField() {
        val custom = RecceSettings(volumeKeysSetStraight = false, showPeak = false, peakDelayMs = 2500, showAngle = false)
        val valid = RecceSettingsCodec.encode(custom)

        for (bad in listOf<Any?>(50, 9999, "1000", null)) {
            val decoded = RecceSettingsCodec.decode(valid + ("peak_delay_ms" to bad))
            assertEquals(custom.copy(peakDelayMs = 1000), decoded, "peak_delay_ms = $bad")
        }
        for (bad in listOf<Any?>(1, "true")) {
            val decoded = RecceSettingsCodec.decode(valid + ("show_peak" to bad))
            assertEquals(custom.copy(showPeak = true), decoded, "show_peak = $bad")
        }
        assertEquals(RecceSettings(), RecceSettingsCodec.decode(emptyMap()))
    }
}
