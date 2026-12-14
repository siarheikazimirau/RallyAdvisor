package com.kazimirau.rallyadvisor.liaison

import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SlotColorsTest {
    private val o1 = SlotType.Odometer1
    private val o2 = SlotType.Odometer2
    private val speed = SlotType.Speed
    private val default = SlotColors(SlotBackground.Slate, SlotDigits.White)

    @Test
    fun defaultsAreTodaysColors() {
        assertEquals(default, SlotStyles().colorsOf(speed))
        assertEquals(0xFF0E171B, SlotBackground.Slate.argb)
        assertEquals(0xFFFFFFFF, SlotDigits.White.argb)
    }

    @Test
    fun withChangesOnlyThatType() {
        val styles = SlotStyles().with(speed, SlotColors(SlotBackground.Black, SlotDigits.Amber))
        assertEquals(SlotColors(SlotBackground.Black, SlotDigits.Amber), styles.colorsOf(speed))
        assertEquals(default, styles.colorsOf(o1))
    }

    @Test
    fun encodeIsTheThreeTypesInOrder() {
        assertEquals("odometer1=slate:white;odometer2=slate:white;speed=slate:white", SlotStyles().encode())
        val styles = SlotStyles().with(speed, SlotColors(SlotBackground.DarkRed, SlotDigits.Cyan))
        assertEquals("odometer1=slate:white;odometer2=slate:white;speed=darkred:cyan", styles.encode())
    }

    @Test
    fun encodeAndDecodeRoundTripEveryPair() {
        for (b in SlotBackground.entries) for (d in SlotDigits.entries) {
            val colors = SlotColors(b, d)
            val decoded = SlotStyles.decode(SlotStyles().with(o2, colors).encode())
            assertEquals(colors, decoded.colorsOf(o2), "pair $b/$d")
        }
    }

    @Test
    fun decodeKeepsValidPartsAndDefaultsTheRest() {
        val a = SlotStyles.decode("odometer1=black:amber;odometer2=slate;speed=darkred:cyan:extra")
        assertEquals(SlotColors(SlotBackground.Black, SlotDigits.Amber), a.colorsOf(o1))
        assertEquals(default, a.colorsOf(o2))
        assertEquals(default, a.colorsOf(speed))
        val b = SlotStyles.decode("odometer1=black:amber;speed=nope:white")
        assertEquals(SlotColors(SlotBackground.Black, SlotDigits.Amber), b.colorsOf(o1))
        assertEquals(default, b.colorsOf(speed))
        val c = SlotStyles.decode("clock=black:amber")
        for (type in SlotType.entries) assertEquals(default, c.colorsOf(type))
    }

    @Test
    fun decodeNeverThrowsOnJunk() {
        for (text in listOf(null, "", ";;", "=:", "odometer1")) {
            val styles = SlotStyles.decode(text)
            for (type in SlotType.entries) assertEquals(default, styles.colorsOf(type), "text=$text")
        }
    }

    @Test
    fun stylesEqualTheirDecodedSavedForm() {
        val changed = SlotStyles().with(o1, SlotColors(SlotBackground.Navy, SlotDigits.Teal))
        assertEquals(changed, SlotStyles.decode(changed.encode()))
        assertEquals(SlotStyles(), SlotStyles.decode(SlotStyles().encode()))
        assertEquals(SlotStyles(), SlotStyles().with(speed, SlotColors()))
    }

    private fun luminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val c = ((argb shr shift) and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    @Test
    fun everyPairHasAtLeast4Point5Contrast() {
        for (b in SlotBackground.entries) for (d in SlotDigits.entries) {
            val l1 = luminance(d.argb)
            val l2 = luminance(b.argb)
            val ratio = (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
            assertTrue(ratio >= 4.5, "$b/$d contrast $ratio")
        }
    }
}
