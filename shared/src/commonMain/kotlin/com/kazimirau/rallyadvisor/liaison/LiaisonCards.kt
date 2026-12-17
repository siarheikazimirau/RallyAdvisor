package com.kazimirau.rallyadvisor.liaison

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.app.RallyColors
import com.kazimirau.rallyadvisor.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ClockCard(text: String, sizeSp: Int) {
    PanelCard {
        NumberText(text, sizeSp.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
internal fun ArrivalCard(
    model: LiaisonModel,
    state: LiaisonUiState,
    nowMs: Long,
    wallClock: WallClock,
    numberSp: Int = PORTRAIT_ARRIVAL_SP,
    fitCaption: Boolean = false,
    editorButtonsBeside: Boolean = false,
) {
    val editor = state.editor?.takeIf { it.target == EditorTarget.Arrival }
    PanelCard {
        if (editor != null) {
            EditorBody(stringResource(Res.string.liaison_time_to_arrival), editor.editor, mapOf(1 to ":", 3 to ":"), model, editorButtonsBeside)
        } else {
            val arrival = state.arrivalMillis
            val remaining = arrival?.let { ArrivalTime.remainingSeconds(it, nowMs) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).tapOrLongPressWithinSlop(model, onLongPress = { model.openArrivalEditor() }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CardCaption(stringResource(Res.string.liaison_time_to_arrival).uppercase(), fitCaption, centered = true)
                    NumberText(
                        arrival?.let { formatTimeOfDay(ArrivalTime.secondsOfDay(it, wallClock)) } ?: NO_TIME,
                        numberSp.sp,
                        if (arrival == null) RallyColors.caption else RallyColors.text,
                    )
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    CardCaption(stringResource(Res.string.liaison_time_remaining).uppercase(), fitCaption, centered = true)
                    NumberText(
                        remaining?.let { formatDuration(it) } ?: NO_TIME,
                        numberSp.sp,
                        when {
                            remaining == null -> RallyColors.caption
                            remaining < 0 -> RallyColors.overtime
                            else -> RallyColors.accent
                        },
                    )
                }
            }
        }
    }
}

/**
 * A big number with a unit label to its right, centred; used by the odometers and the speedometer. Both are dp budgets
 * ([digitsDp], and the unit [unitDp] of it), so they ignore the system font scale. The unit's line height (1.2 em) and
 * bottom padding (0.7 of the unit size) scale with it; at 20 dp they are 24 dp and 14 dp, the portrait sizes before D36.
 */
@Composable
private fun BigNumber(text: String, unit: String, digitsDp: Int, modifier: Modifier = Modifier, digitColor: Color = RallyColors.text) {
    val density = LocalDensity.current
    val unitDp = unitDp(digitsDp)
    val unitSp = density.floorSp(unitDp.toFloat())
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
        NumberText(text, density.floorSp(digitsDp.toFloat()).sp, digitColor)
        Text(
            unit.uppercase(),
            Modifier.padding(start = 6.dp, bottom = (unitDp * 7 / 10).dp),
            color = RallyColors.caption,
            fontSize = unitSp.sp,
            lineHeight = (unitSp * 6 / 5).sp,
            fontFamily = LocalRallyFonts.current.caption,
            textAlign = TextAlign.Start,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Odometer 1: a short tap anywhere in the card resets it, a long press anywhere in the card opens its editor (neither
 * is attached while the editor is showing). Odometer 2: only a long press on its digits opens the editor. The digits
 * are [digitsDp] (not used while the editor shows), centred in [reserveDp] of digit size when given (see [CentredInRest]).
 */
@Composable
internal fun OdometerCard(
    model: LiaisonModel,
    target: EditorTarget,
    title: String,
    odometer: Odometer,
    activeEditor: ActiveEditor?,
    modifier: Modifier = Modifier,
    digitsDp: Int = DIGITS_MIN_DP,
    reserveDp: Int? = null,
    fitCaption: Boolean = false,
    editorButtonsBeside: Boolean = false,
    distanceUnit: DistanceUnit = DistanceUnit.Km,
    colors: SlotColors = SlotColors(),
) {
    val editor = activeEditor?.takeIf { it.target == target }
    val cardGestures = if (target == EditorTarget.Odometer1 && editor == null) {
        Modifier.tapOrLongPressWithinSlop(
            model,
            onTap = { model.tapReset() },
            onLongPress = { model.openOdometerEditor(EditorTarget.Odometer1, distanceUnit) },
        )
    } else {
        Modifier
    }
    val digitColor = Color(colors.digits.argb)
    PanelCard(modifier.then(cardGestures), Color(colors.background.argb)) {
        if (editor != null) {
            EditorBody(title, editor.editor, mapOf(2 to "."), model, editorButtonsBeside, digitColor)
        } else {
            Column(Modifier.fillMaxHeight()) {
                CardCaption(title.uppercase(), fitCaption)
                val digitGestures = if (target == EditorTarget.Odometer2) {
                    Modifier.tapOrLongPressWithinSlop(model, onLongPress = { model.openOdometerEditor(target, distanceUnit) })
                } else {
                    Modifier
                }
                val unit = stringResource(if (distanceUnit == DistanceUnit.Mi) Res.string.liaison_unit_mi else Res.string.liaison_unit_km)
                CentredInRest(reserveDp?.let { { BigNumber("0", unit, it, digitColor = digitColor) } }) {
                    BigNumber(odometer.display(distanceUnit), unit, digitsDp, digitGestures, digitColor)
                }
            }
        }
    }
}

/** The Speed card: the digits are [digitsDp] whatever the value. */
@Composable
internal fun SpeedCard(
    speed: String,
    modifier: Modifier = Modifier,
    digitsDp: Int,
    fitCaption: Boolean = false,
    distanceUnit: DistanceUnit = DistanceUnit.Km,
    colors: SlotColors = SlotColors(),
) {
    PanelCard(modifier, Color(colors.background.argb)) {
        Column(Modifier.fillMaxHeight()) {
            CardCaption(stringResource(Res.string.liaison_speed).uppercase(), fitCaption)
            CentredInRest { BigNumber(speed, stringResource(if (distanceUnit == DistanceUnit.Mi) Res.string.liaison_unit_mph else Res.string.liaison_unit_kmh), digitsDp, digitColor = Color(colors.digits.argb)) }
        }
    }
}

/** A card's caption: the portrait [Caption], or with [fit] the landscape one (see [LANDSCAPE_CAPTION_MAX_SP]). */
@Composable
private fun CardCaption(text: String, fit: Boolean, centered: Boolean = false) {
    val align = if (centered) TextAlign.Center else null
    if (!fit) {
        Caption(text, Modifier.then(if (centered) Modifier.fillMaxWidth() else Modifier), textAlign = align)
        return
    }
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current.copy(fontFamily = LocalRallyFonts.current.caption, lineHeight = LANDSCAPE_CAPTION_LINE_SP.sp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        var size = LANDSCAPE_CAPTION_MAX_SP
        while (
            size > LANDSCAPE_CAPTION_MIN_SP &&
            measurer.measure(text, style.copy(fontSize = size.sp), maxLines = 1, softWrap = false).size.width > constraints.maxWidth
        ) {
            size--
        }
        Text(text, Modifier.fillMaxWidth(), color = RallyColors.caption, style = style.copy(fontSize = size.sp), maxLines = 1, softWrap = false, textAlign = align)
    }
}

/**
 * Centres [content] in the rest of a card's height when the card has a fixed height (landscape). In the scrolling
 * portrait column the height is unbounded, so the fill does nothing: there [reserve], when given, is laid out under
 * the content, invisible and without semantics, so the box is as tall as the biggest number the card can show and the
 * content is centred in it.
 */
@Composable
private fun CentredInRest(reserve: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
        if (reserve != null) Box(Modifier.alpha(0f).clearAndSetSemantics {}) { reserve() }
        content()
    }
}
