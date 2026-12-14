package com.kazimirau.rallyadvisor.liaison

import kotlin.math.floor
import kotlin.math.min

/**
 * The smallest space, in dp, inside the system bars, that gets the landscape layout. Its sizes are fixed or fitted
 * without a scroll, so a narrower space (a phone on its side in side-by-side split-screen) or a shorter one (a
 * top/bottom split, a pop-up window) uses the scrolling portrait layout instead. Below 300 dp of height the Speed digits
 * no longer fit their slot at the system font size; a phone of 360 dp on its side has about 312.
 */
const val LANDSCAPE_MIN_WIDTH_DP = 480f
const val LANDSCAPE_MIN_HEIGHT_DP = 300f

/** True when the landscape layout is used: the space is wider than tall and at least the minimum size above. */
fun isLandscape(widthDp: Float, heightDp: Float): Boolean =
    widthDp > heightDp && widthDp >= LANDSCAPE_MIN_WIDTH_DP && heightDp >= LANDSCAPE_MIN_HEIGHT_DP

/**
 * The largest font size, in sp, at which the digits fit a box of [widthDp] by [heightDp], kept within [minSp]..[maxSp].
 * [widthDp] is the room for the digits plus the unit label ("999.99" plus "KM" takes about 3.2 em);
 * [heightDp] is the room for one line of digits (about 1.2 em).
 */
fun fitNumberSp(widthDp: Float, heightDp: Float, maxSp: Int, minSp: Int = 24): Int =
    floor(min(widthDp / 3.2f, heightDp / 1.2f)).toInt().coerceIn(minSp, maxSp)

/**
 * Widths, in em of the digit size, of the big numbers with their unit label (D36). "999.99" plus "KM" takes about
 * [ODOMETER_WIDTH_EM] (the rule of [fitNumberSp]); each digit fewer before the point frees [DIGIT_EM] (a Roboto
 * Condensed Bold digit is 0.505 em). The Speed is fitted for "123" plus "KM/H" ([SPEED_WIDTH_EM]), whatever it shows.
 * One line of digits is about [LINE_EM] high.
 */
const val ODOMETER_WIDTH_EM = 3.2f
const val DIGIT_EM = 0.5f
const val SPEED_WIDTH_EM = 2.2f
const val LINE_EM = 1.2f

/** The smallest digit size, in dp, and the largest in portrait (a tablet does not get digits taller than this). */
const val DIGITS_MIN_DP = 24
const val PORTRAIT_DIGITS_MAX_DP = 200

/**
 * The landscape odometer maxima, in dp: three digits before the point keep the D34 maximum; one or two digits may grow
 * past it, as far as the card's height and the column's width allow, up to [LANDSCAPE_FEW_DIGITS_MAX_DP].
 */
const val LANDSCAPE_ODOMETER_MAX_DP = 86
const val LANDSCAPE_FEW_DIGITS_MAX_DP = 160

/** The cap of the Speed digits in the small landscape slot (beside the clock and the arrival card), in dp. */
const val LANDSCAPE_SMALL_SPEED_MAX_DP = 80

/** The number of digits before the point of an odometer display ("0.00" to "999.99"), 1 to 3. */
fun integerDigits(display: String): Int = display.substringBefore('.').length.coerceIn(1, 3)

/** The width, in em, of an odometer value with [integerDigits] digits before the point, plus its unit label. */
fun odometerWidthEm(integerDigits: Int): Float = ODOMETER_WIDTH_EM - (3 - integerDigits.coerceIn(1, 3)) * DIGIT_EM

/** The largest size, in dp, of one line of digits in [heightDp], at most [maxDp]. */
fun lineCapDp(heightDp: Float, maxDp: Int): Int = min(floor(heightDp / LINE_EM).toInt(), maxDp)

/**
 * The size, in dp, of odometer digits showing [integerDigits] digits before the point: the largest at which the value
 * and the unit label fit [widthDp], at most [capDp] and never below [minDp]. With 3 digits it is [fitNumberSp] with
 * the cap as its height limit; with fewer digits it is bigger, until it reaches the cap.
 */
fun odometerDigitsDp(widthDp: Float, integerDigits: Int, capDp: Int, minDp: Int = DIGITS_MIN_DP): Int =
    min(floor(widthDp / odometerWidthEm(integerDigits)).toInt(), capDp).coerceAtLeast(minDp)

/** The size, in dp, of the Speed digits: fitted for three digits and the unit in [widthDp], within [minDp]..[capDp]. */
fun speedDigitsDp(widthDp: Float, capDp: Int, minDp: Int = DIGITS_MIN_DP): Int =
    min(floor(widthDp / SPEED_WIDTH_EM).toInt(), capDp).coerceAtLeast(minDp)

/**
 * The size, in dp, of portrait odometer digits showing [integerDigits] digits before the point: fitted to the card's
 * inner [widthDp] under [portraitCapDp]. Where the window has spare height, 1.23 is bigger than 12.34, which is bigger
 * than 123.45; on a phone-shaped window all three are the 3-digit size.
 */
fun portraitOdometerDigitsDp(widthDp: Float, integerDigits: Int, cardsHeightDp: Float, cardChromeDp: Float): Int =
    odometerDigitsDp(widthDp, integerDigits, portraitCapDp(widthDp, cardsHeightDp, cardChromeDp))

/**
 * The digit size, in dp, whose line height every portrait odometer card reserves: the 1-digit size under the cap, the
 * biggest the card can show. So a value that gains or loses a digit does not move the cards below, and the three cards
 * still fit [cardsHeightDp] whenever they fit at the 3-digit size.
 */
fun portraitReserveDp(widthDp: Float, cardsHeightDp: Float, cardChromeDp: Float): Int =
    portraitOdometerDigitsDp(widthDp, 1, cardsHeightDp, cardChromeDp)

/**
 * The cap of the portrait digit sizes, in dp, for cards [widthDp] wide inside. It is the largest size at which the three
 * big cards (two odometers and the Speed, each [cardChromeDp] of padding and caption plus one line of digits) fit
 * [cardsHeightDp], the height the column leaves them; but never below the 3-digit odometer size, so a short window
 * keeps the width-fitted size and scrolls. Kept within [minDp]..[maxDp].
 */
fun portraitCapDp(
    widthDp: Float,
    cardsHeightDp: Float,
    cardChromeDp: Float,
    maxDp: Int = PORTRAIT_DIGITS_MAX_DP,
    minDp: Int = DIGITS_MIN_DP,
): Int {
    val heightFit = floor((cardsHeightDp / 3 - cardChromeDp) / LINE_EM).toInt()
    val threeDigits = floor(widthDp / ODOMETER_WIDTH_EM).toInt()
    return maxOf(heightFit, threeDigits).coerceIn(minDp, maxDp)
}

/**
 * The size, in dp, of the portrait Speed digits: fitted for three digits to [widthDp] under [portraitCapDp], one size
 * whatever the value shows.
 */
fun portraitSpeedDigitsDp(widthDp: Float, cardsHeightDp: Float, cardChromeDp: Float): Int =
    speedDigitsDp(widthDp, portraitCapDp(widthDp, cardsHeightDp, cardChromeDp))

/**
 * The cap, in dp, of landscape odometer digits showing [integerDigits] digits before the point, for [heightDp] of digit
 * height in the card: one line of digits in that height, at most [LANDSCAPE_ODOMETER_MAX_DP] for three digits and
 * [LANDSCAPE_FEW_DIGITS_MAX_DP] for one or two.
 */
fun landscapeOdometerCapDp(heightDp: Float, integerDigits: Int): Int =
    lineCapDp(heightDp, if (integerDigits >= 3) LANDSCAPE_ODOMETER_MAX_DP else LANDSCAPE_FEW_DIGITS_MAX_DP)

/**
 * The landscape digit size, in dp, for [type] in a slot [innerWidthDp] wide with [digitHeightDp] left for the digit line
 * (after the caption). A Speed in the small slot (beside the clock and the arrival) stays at most [LANDSCAPE_SMALL_SPEED_MAX_DP] (raised from 56 when the landscape clock got smaller); in a
 * left slot it may reach the odometer maximum. An odometer shows [integerDigits] digits before the point.
 */
fun slotDigitsDp(type: SlotType, integerDigits: Int, innerWidthDp: Float, digitHeightDp: Float, smallSlot: Boolean): Int =
    when (type) {
        SlotType.Speed ->
            speedDigitsDp(innerWidthDp, lineCapDp(digitHeightDp, if (smallSlot) LANDSCAPE_SMALL_SPEED_MAX_DP else LANDSCAPE_ODOMETER_MAX_DP))
        SlotType.Odometer1, SlotType.Odometer2 ->
            odometerDigitsDp(innerWidthDp, integerDigits, landscapeOdometerCapDp(digitHeightDp, integerDigits))
    }
