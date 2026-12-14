package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LiaisonLayoutTest {
    @Test
    fun isLandscapeNeedsWidthGreaterThanHeight() {
        assertTrue(isLandscape(780f, 360f))
        assertFalse(isLandscape(360f, 780f))
        assertFalse(isLandscape(360f, 360f))
    }

    @Test
    fun isLandscapeIsFalseInSideBySideSplitScreen() {
        assertFalse(isLandscape(450f, 340f))
    }

    @Test
    fun isLandscapeIsFalseInShortWindow() {
        assertFalse(isLandscape(780f, 160f))
    }

    @Test
    fun isLandscapeNeedsMinimumWidth() {
        assertTrue(isLandscape(480f, 300f))
        assertFalse(isLandscape(479f, 300f))
    }

    @Test
    fun isLandscapeNeedsMinimumHeight() {
        assertTrue(isLandscape(700f, 300f))
        assertFalse(isLandscape(700f, 299f))
    }

    @Test
    fun fitNumberSpIsLimitedByWidth() {
        assertEquals(78, fitNumberSp(250f, 200f, 86))
    }

    @Test
    fun fitNumberSpIsLimitedByHeight() {
        assertEquals(58, fitNumberSp(400f, 70f, 86))
    }

    @Test
    fun fitNumberSpNeverExceedsMax() {
        assertEquals(86, fitNumberSp(900f, 900f, 86))
        assertEquals(92, fitNumberSp(300f, 200f, 92))
    }

    @Test
    fun fitNumberSpNeverFallsBelowMin() {
        assertEquals(24, fitNumberSp(40f, 200f, 86))
        assertEquals(30, fitNumberSp(40f, 200f, 86, minSp = 30))
    }

    @Test
    fun integerDigitsCountsTheDigitsBeforeThePoint() {
        assertEquals(1, integerDigits("0.00"))
        assertEquals(1, integerDigits("9.99"))
        assertEquals(2, integerDigits("10.00"))
        assertEquals(2, integerDigits("99.99"))
        assertEquals(3, integerDigits("100.00"))
        assertEquals(3, integerDigits("999.99"))
    }

    @Test
    fun integerDigitsFollowsTheOdometerDisplay() {
        assertEquals(1, integerDigits(Odometer.fromHundredths(999).display()))
        assertEquals(2, integerDigits(Odometer.fromHundredths(1_000).display()))
        assertEquals(2, integerDigits(Odometer.fromHundredths(9_999).display()))
        assertEquals(3, integerDigits(Odometer.fromHundredths(10_000).display()))
    }

    @Test
    fun odometerWidthDropsHalfAnEmPerDigit() {
        assertEquals(3.2f, odometerWidthEm(3))
        assertEquals(2.7f, odometerWidthEm(2))
        assertEquals(2.2f, odometerWidthEm(1))
    }

    @Test
    fun fewerOdometerDigitsAreStrictlyBiggerWhenNotCapped() {
        val one = odometerDigitsDp(300f, 1, capDp = 200)
        val two = odometerDigitsDp(300f, 2, capDp = 200)
        val three = odometerDigitsDp(300f, 3, capDp = 200)
        assertEquals(listOf(136, 111, 93), listOf(one, two, three))
        assertTrue(one > two && two > three)
    }

    @Test
    fun odometerDigitsStopAtTheCap() {
        assertEquals(100, odometerDigitsDp(300f, 1, capDp = 100))
        assertEquals(100, odometerDigitsDp(300f, 2, capDp = 100))
        assertEquals(93, odometerDigitsDp(300f, 3, capDp = 100))
    }

    @Test
    fun threeOdometerDigitsGiveTheOldFitNumberSp() {
        for (width in listOf(40f, 100f, 250f, 292.6f, 300f, 351f, 400f, 900f)) {
            for (height in listOf(20f, 70f, 102f, 118f, 200f, 900f)) {
                assertEquals(
                    fitNumberSp(width, height, maxSp = 86),
                    odometerDigitsDp(width, 3, lineCapDp(height, maxDp = 86)),
                    "width $width, height $height",
                )
            }
        }
    }

    @Test
    fun odometerDigitsNeverFallBelowMin() {
        assertEquals(24, odometerDigitsDp(40f, 3, capDp = 86))
        assertEquals(24, odometerDigitsDp(400f, 1, capDp = 10))
        assertEquals(30, odometerDigitsDp(40f, 1, capDp = 86, minDp = 30))
    }

    @Test
    fun speedIsFittedForThreeDigits() {
        assertEquals(136, speedDigitsDp(300f, capDp = 200))
        assertEquals(odometerDigitsDp(300f, 1, capDp = 200), speedDigitsDp(300f, capDp = 200))
        assertEquals(56, speedDigitsDp(330f, capDp = 56))
        assertEquals(24, speedDigitsDp(20f, capDp = 56))
    }

    @Test
    fun lineCapIsTheHeightOverTheLineHeight() {
        assertEquals(58, lineCapDp(70f, maxDp = 86))
        assertEquals(86, lineCapDp(900f, maxDp = 86))
    }

    @Test
    fun portraitOdometerGrowsForFewerDigitsInATallWindow() {
        // 360 dp wide (300 dp inside a card), 642 dp left for the three cards: the cap is 138, so 1 > 2 > 3 digits.
        assertEquals(listOf(136, 111, 93), (1..3).map { portraitOdometerDigitsDp(300f, it, cardsHeightDp = 642f, cardChromeDp = 48f) })
        assertEquals(136, portraitReserveDp(300f, cardsHeightDp = 642f, cardChromeDp = 48f))
    }

    @Test
    fun portraitOdometerIsTheThreeDigitSizeInAPhoneWindow() {
        // 411 x 914 dp (351 dp inside, 537 dp for the cards) and 360 x 780 dp (300 dp inside, about 422 dp):
        // no spare height, so every digit count, the reserve and the Speed are the 3-digit size.
        assertEquals(listOf(109, 109, 109), (1..3).map { portraitOdometerDigitsDp(351f, it, cardsHeightDp = 537f, cardChromeDp = 48f) })
        assertEquals(109, portraitReserveDp(351f, cardsHeightDp = 537f, cardChromeDp = 48f))
        assertEquals(listOf(93, 93, 93), (1..3).map { portraitOdometerDigitsDp(300f, it, cardsHeightDp = 422f, cardChromeDp = 48f) })
        assertEquals(93, portraitReserveDp(300f, cardsHeightDp = 422f, cardChromeDp = 48f))
    }

    @Test
    fun portraitCardsFitWhenTheyFitAtThreeDigits() {
        // Whenever three cards of 3-digit size fit, three cards of the reserved size fit too.
        for (width in listOf(260f, 300f, 351f, 540f)) {
            for (height in listOf(300f, 422f, 537f, 642f, 800f, 1200f)) {
                val three = portraitOdometerDigitsDp(width, 3, height, 48f)
                if (3 * (48f + three * LINE_EM) <= height) {
                    val reserve = portraitReserveDp(width, height, 48f)
                    assertTrue(3 * (48f + reserve * LINE_EM) <= height, "width $width, height $height: reserve $reserve")
                }
            }
        }
    }

    @Test
    fun portraitOdometerKeepsTheThreeDigitWidthSize() {
        for (width in listOf(260f, 300f, 351f, 540f)) {
            assertEquals(fitNumberSp(width, 10_000f, maxSp = PORTRAIT_DIGITS_MAX_DP), portraitOdometerDigitsDp(width, 3, 300f, 48f))
        }
    }

    @Test
    fun portraitOdometerKeepsWithinMinAndMax() {
        // 600 dp wide (540 dp inside) in a very tall window: 1 and 2 digits stop at the 200 dp maximum, 3 digits are 168.
        assertEquals(listOf(200, 200, 168), (1..3).map { portraitOdometerDigitsDp(540f, it, cardsHeightDp = 3000f, cardChromeDp = 48f) })
        assertEquals(24, portraitOdometerDigitsDp(30f, 1, cardsHeightDp = 100f, cardChromeDp = 48f))
    }

    @Test
    fun portraitSpeedIsCappedSoTheThreeCardsFitATallWindow() {
        // 642 dp left for the three cards: (642 / 3 - 48) / 1.2 = 138, so the Speed is its 136 width fit.
        assertEquals(138, portraitCapDp(300f, cardsHeightDp = 642f, cardChromeDp = 48f))
        assertEquals(136, portraitSpeedDigitsDp(300f, cardsHeightDp = 642f, cardChromeDp = 48f))
    }

    @Test
    fun portraitSpeedIsLimitedByTheHeight() {
        // 411 dp wide in a window just tall enough for 3-digit cards: the Speed is the 3-digit odometer size.
        assertEquals(109, portraitCapDp(351f, cardsHeightDp = 537f, cardChromeDp = 48f))
        assertEquals(109, portraitSpeedDigitsDp(351f, cardsHeightDp = 537f, cardChromeDp = 48f))
    }

    @Test
    fun portraitSpeedNeverFallsBelowTheThreeDigitSizeInAShortWindow() {
        assertEquals(93, portraitCapDp(300f, cardsHeightDp = 300f, cardChromeDp = 48f))
        assertEquals(93, portraitSpeedDigitsDp(300f, cardsHeightDp = 300f, cardChromeDp = 48f))
        assertEquals(portraitOdometerDigitsDp(300f, 3, 300f, 48f), portraitSpeedDigitsDp(300f, cardsHeightDp = 300f, cardChromeDp = 48f))
    }

    @Test
    fun portraitCapKeepsWithinMinAndMax() {
        assertEquals(PORTRAIT_DIGITS_MAX_DP, portraitCapDp(900f, cardsHeightDp = 3000f, cardChromeDp = 48f))
        assertEquals(150, portraitCapDp(900f, cardsHeightDp = 3000f, cardChromeDp = 48f, maxDp = 150))
        assertEquals(24, portraitCapDp(30f, cardsHeightDp = 100f, cardChromeDp = 48f))
    }

    @Test
    fun portraitReferenceAt360DpIsCloseToTheOld92Sp() {
        // 360 dp minus the column padding (2 x 16) and the card padding (2 x 14) leaves 300 dp for the digits.
        val threeDigits = portraitOdometerDigitsDp(360f - 32f - 28f, 3, cardsHeightDp = 422f, cardChromeDp = 48f)
        assertTrue(threeDigits in 90..95, "got $threeDigits")
    }

    @Test
    fun landscapeThreeDigitsKeepThe86Cap() {
        assertEquals(86, landscapeOdometerCapDp(152f, 3))
        assertEquals(58, landscapeOdometerCapDp(70f, 3))
        for (width in listOf(292.6f, 366f, 400f)) {
            for (height in listOf(70f, 102f, 151f)) {
                assertEquals(
                    fitNumberSp(width, height, maxSp = 86),
                    odometerDigitsDp(width, 3, landscapeOdometerCapDp(height, 3)),
                    "width $width, height $height",
                )
            }
        }
    }

    @Test
    fun landscapeFewerDigitsMayGrowPast86() {
        // Round inputs in the range of a 914 x 411 dp window on its side: 400 dp of column width and 152 dp of digit height
        // (126 dp by the height). The emulator measured 106 dp there, because the real card height is smaller.
        assertEquals(126, landscapeOdometerCapDp(152f, 2))
        assertEquals(126, landscapeOdometerCapDp(152f, 1))
        assertEquals(126, odometerDigitsDp(400f, 1, landscapeOdometerCapDp(152f, 1)))
        assertEquals(126, odometerDigitsDp(400f, 2, landscapeOdometerCapDp(152f, 2)))
        assertEquals(86, odometerDigitsDp(400f, 3, landscapeOdometerCapDp(152f, 3)))
        // A narrower column: the width decides, still 1 > 2 > 3.
        assertEquals(listOf(113, 92, 78), (1..3).map { odometerDigitsDp(250f, it, landscapeOdometerCapDp(152f, it)) })
    }

    @Test
    fun landscapeFewerDigitsStopAtTheirMaximum() {
        assertEquals(LANDSCAPE_FEW_DIGITS_MAX_DP, landscapeOdometerCapDp(2000f, 1))
        assertEquals(LANDSCAPE_FEW_DIGITS_MAX_DP, landscapeOdometerCapDp(2000f, 2))
        assertEquals(86, landscapeOdometerCapDp(2000f, 3))
    }

    @Test
    fun landscapeShortCardsLimitEveryDigitCount() {
        // 780 x 360 dp: about 102 dp of digit height, so all three are the height fit.
        assertEquals(listOf(85, 85, 85), (1..3).map { odometerDigitsDp(366f, it, landscapeOdometerCapDp(102f, it)) })
    }

    @Test
    fun slotDigitsForSpeedInTheSmallSlotNeverExceedItsCap() {
        assertEquals(LANDSCAPE_SMALL_SPEED_MAX_DP, slotDigitsDp(SlotType.Speed, 3, 400f, 300f, smallSlot = true))
        assertEquals(64, slotDigitsDp(SlotType.Speed, 3, 400f, 77f, smallSlot = true))   // below the cap the height rules, as before
    }

    @Test
    fun slotDigitsForSpeedInABigSlotUseTheOdometerMaximum() {
        assertEquals(86, slotDigitsDp(SlotType.Speed, 3, 600f, 300f, smallSlot = false))
    }

    @Test
    fun slotDigitsForAnOdometerFollowWidthAndHeight() {
        val three = odometerDigitsDp(200f, 3, landscapeOdometerCapDp(300f, 3))
        assertEquals(three, slotDigitsDp(SlotType.Odometer1, 3, 200f, 300f, smallSlot = false))
        assertEquals(three, slotDigitsDp(SlotType.Odometer2, 3, 200f, 300f, smallSlot = false))
        assertTrue(slotDigitsDp(SlotType.Odometer1, 1, 200f, 300f, smallSlot = false) >= three)
    }
}
