package com.kazimirau.rallyadvisor.liaison

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.TopBarPadding
import com.kazimirau.rallyadvisor.resources.*
import kotlin.math.floor

/** Portrait outer padding and the gap between cards. */
internal const val PORTRAIT_PADDING_DP = 16f
internal const val PORTRAIT_GAP_DP = 10f

/**
 * For the portrait digit cap (see [portraitCapDp]): the top bar is the 48 dp touch target of its buttons, or their
 * label line (labelLarge, [TOP_BAR_LABEL_LINE_SP] for [TOP_BAR_LABEL_SP]) plus [TopBarPadding] when that is taller; a
 * [Caption] line is the bodyLarge line of [CAPTION_LINE_SP] for its [CAPTION_SP]. Both follow the system font scale; a
 * line grows by the same ratio as its font size, which under Android 14+'s non-linear scaling is not the ratio of the
 * line's own sp value.
 */
internal const val TOP_BAR_MIN_DP = 48f
internal const val TOP_BAR_LABEL_SP = 14f
internal const val TOP_BAR_LABEL_LINE_SP = 20f
internal const val CAPTION_SP = 13f
internal const val CAPTION_LINE_SP = 24f

/** The portrait clock and arrival values, in sp (they follow the system font scale). */
internal const val PORTRAIT_CLOCK_SP = 56

/** The landscape clock, in dp (it was 40): a smaller clock leaves the height to the Speed. */
internal const val LANDSCAPE_CLOCK_DP = 28f
internal const val PORTRAIT_ARRIVAL_SP = 34

/** Landscape outer padding and the gap between cards and columns. */
internal const val LANDSCAPE_PADDING_DP = 10f
internal const val LANDSCAPE_GAP_DP = 8f

/** The inner padding of [PanelCard], horizontal and vertical. */
internal const val CARD_PADDING_H_DP = 14f
internal const val CARD_PADDING_V_DP = 12f

/**
 * Landscape captions: at most 13 sp (as [Caption]), shrunk down to [LANDSCAPE_CAPTION_MIN_SP] to fit the width on one
 * line, on a fixed line of [LANDSCAPE_CAPTION_LINE_SP] (tighter than the 24 sp bodyLarge line of [Caption]), so a card's
 * height does not depend on the language.
 */
internal const val LANDSCAPE_CAPTION_MAX_SP = 13
internal const val LANDSCAPE_CAPTION_MIN_SP = 9
internal const val LANDSCAPE_CAPTION_LINE_SP = 16

/**
 * The widest the landscape editor takeover gets: about the 480 dp of the digit cells, plus Reset and Apply in a column
 * to their right (beside the cells, so the editor fits the height of a phone on its side).
 */
internal const val LANDSCAPE_EDITOR_MAX_WIDTH_DP = 600f

/** The smallest the landscape GPS banner text gets, in dp. */
internal const val BANNER_TEXT_MIN_DP = 9f

/** The unit label is this share of the digit size (20 beside 92, the portrait sizes before D36), and never smaller than 10 dp. */
private const val UNIT_SHARE = 20f / 92f
private const val UNIT_MIN_DP = 10f

/** The unit label size, in dp, beside digits of [digitsDp]. */
internal fun unitDp(digitsDp: Int): Int = floor(maxOf(UNIT_MIN_DP, digitsDp * UNIT_SHARE)).toInt()

/**
 * A dp budget as a font size: the density's own conversion, which follows Android 14+'s non-linear font scaling;
 * rounded down, so the rendered size never exceeds the size fitted in dp.
 */
internal fun Density.floorSp(dp: Float): Int = floor(dp.dp.toSp().value).toInt()
