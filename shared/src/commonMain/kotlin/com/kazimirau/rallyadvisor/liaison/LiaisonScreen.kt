package com.kazimirau.rallyadvisor.liaison

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.app.ModeSettingsButtons
import com.kazimirau.rallyadvisor.app.RallyColors
import com.kazimirau.rallyadvisor.app.TopBarPadding
import com.kazimirau.rallyadvisor.recce.Clock
import com.kazimirau.rallyadvisor.resources.*
import kotlinx.coroutines.delay
import kotlin.math.floor
import org.jetbrains.compose.resources.stringResource

/** Portrait outer padding and the gap between cards. */
private const val PORTRAIT_PADDING_DP = 16f
private const val PORTRAIT_GAP_DP = 10f

/**
 * For the portrait digit cap (see [portraitCapDp]): the top bar is the 48 dp touch target of its buttons, or their
 * label line (labelLarge, [TOP_BAR_LABEL_LINE_SP] for [TOP_BAR_LABEL_SP]) plus [TopBarPadding] when that is taller; a
 * [Caption] line is the bodyLarge line of [CAPTION_LINE_SP] for its [CAPTION_SP]. Both follow the system font scale; a
 * line grows by the same ratio as its font size, which under Android 14+'s non-linear scaling is not the ratio of the
 * line's own sp value.
 */
private const val TOP_BAR_MIN_DP = 48f
private const val TOP_BAR_LABEL_SP = 14f
private const val TOP_BAR_LABEL_LINE_SP = 20f
private const val CAPTION_SP = 13f
private const val CAPTION_LINE_SP = 24f

/** The portrait clock and arrival values, in sp (they follow the system font scale). */
private const val PORTRAIT_CLOCK_SP = 56

/** The landscape clock, in dp (it was 40): a smaller clock leaves the height to the Speed. */
private const val LANDSCAPE_CLOCK_DP = 28f
private const val PORTRAIT_ARRIVAL_SP = 34

/** Landscape outer padding and the gap between cards and columns. */
private const val LANDSCAPE_PADDING_DP = 10f
private const val LANDSCAPE_GAP_DP = 8f

/** The inner padding of [PanelCard], horizontal and vertical. */
private const val CARD_PADDING_H_DP = 14f
private const val CARD_PADDING_V_DP = 12f

/**
 * Landscape captions: at most 13 sp (as [Caption]), shrunk down to [LANDSCAPE_CAPTION_MIN_SP] to fit the width on one
 * line, on a fixed line of [LANDSCAPE_CAPTION_LINE_SP] (tighter than the 24 sp bodyLarge line of [Caption]), so a card's
 * height does not depend on the language.
 */
private const val LANDSCAPE_CAPTION_MAX_SP = 13
private const val LANDSCAPE_CAPTION_MIN_SP = 9
private const val LANDSCAPE_CAPTION_LINE_SP = 16

/**
 * The widest the landscape editor takeover gets: about the 480 dp of the digit cells, plus Reset and Apply in a column
 * to their right (beside the cells, so the editor fits the height of a phone on its side).
 */
private const val LANDSCAPE_EDITOR_MAX_WIDTH_DP = 600f

/** The smallest the landscape GPS banner text gets, in dp. */
private const val BANNER_TEXT_MIN_DP = 9f

/** The unit label is this share of the digit size (20 beside 92, the portrait sizes before D36), and never smaller than 10 dp. */
private const val UNIT_SHARE = 20f / 92f
private const val UNIT_MIN_DP = 10f

/** The unit label size, in dp, beside digits of [digitsDp]. */
private fun unitDp(digitsDp: Int): Int = floor(maxOf(UNIT_MIN_DP, digitsDp * UNIT_SHARE)).toInt()

/**
 * A dp budget as a font size: the density's own conversion, which follows Android 14+'s non-linear font scaling;
 * rounded down, so the rendered size never exceeds the size fitted in dp.
 */
private fun Density.floorSp(dp: Float): Int = floor(dp.dp.toSp().value).toInt()

private data class Tick(val wallMs: Long, val monotonicMs: Long)

/**
 * The Liaison main screen. A short tap inside the Odometer 1 card resets Odometer 1 (the model ignores it while an editor
 * is open); a long press on an odometer's digits or on the arrival time opens an editor. The GPS button at the top-left
 * stops tracking while it runs and starts it otherwise. Time Remaining and the clock come from [wallClock] once a second;
 * nothing here counts, so a paused or frozen app shows the right values on return.
 */
@Composable
fun LiaisonScreen(
    model: LiaisonModel,
    wallClock: WallClock,
    monotonic: Clock,
    onSwitchMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartGps: () -> Unit,
    onStopGps: () -> Unit,
    unit: DistanceUnit = DistanceUnit.Km,
    slots: SlotLayout = SlotLayout(),
    onChooseSlot: (slot: Int, type: SlotType) -> Unit = { _, _ -> },
    styles: SlotStyles = SlotStyles(),
    onSetColors: (type: SlotType, colors: SlotColors) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val state by model.state.collectAsState()
    val tick by produceState(Tick(wallClock.nowMillis(), monotonic.nowMs()), wallClock, monotonic) {
        while (true) {
            val wall = wallClock.nowMillis()
            value = Tick(wall, monotonic.nowMs())
            delay(1005L - wall.mod(1000L))
        }
    }
    val gps = gpsStatus(state, tick.monotonicMs)

    BoxWithConstraints(
        modifier.fillMaxSize()
            .background(RallyColors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (isLandscape(maxWidth.value, maxHeight.value)) {
            LandscapeContent(
                model, state, tick, gps, wallClock, onSwitchMode, onOpenSettings, onStartGps, onStopGps,
                maxWidth.value, maxHeight.value, unit, slots, onChooseSlot, styles, onSetColors,
            )
        } else {
            PortraitContent(
                model, state, tick, gps, wallClock, onSwitchMode, onOpenSettings, onStartGps, onStopGps,
                maxWidth.value, maxHeight.value, unit, slots, onChooseSlot, styles, onSetColors,
            )
        }
    }
}

/**
 * One scrolling column: the top bar, the clock, the arrival card, the odometers, the speed, and the banner at the end.
 * The odometer and Speed digits are fitted to the card width (each odometer to the digits it shows), capped so that the
 * three big cards fit the window when it is tall enough ([portraitCapDp]); each odometer card reserves the height of
 * its biggest size ([portraitReserveDp]), so a value that gains a digit does not move the cards below and the Speed card
 * stays where the 3-digit case puts it. The digits are dp budgets, so they ignore the system font scale; the rows above
 * them do not, and the cap is computed from their heights at the current scale.
 */
@Composable
private fun PortraitContent(
    model: LiaisonModel,
    state: LiaisonUiState,
    tick: Tick,
    gps: GpsStatus,
    wallClock: WallClock,
    onSwitchMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartGps: () -> Unit,
    onStopGps: () -> Unit,
    widthDp: Float,
    heightDp: Float,
    unit: DistanceUnit,
    slots: SlotLayout,
    onChooseSlot: (Int, SlotType) -> Unit,
    styles: SlotStyles,
    onSetColors: (SlotType, SlotColors) -> Unit,
) {
    val density = LocalDensity.current
    fun spToDp(sp: Float): Float = with(density) { sp.sp.toDp() }.value
    fun lineDp(fontSp: Float, lineSp: Float): Float = lineSp * spToDp(fontSp) / fontSp
    val innerWidth = widthDp - 2 * PORTRAIT_PADDING_DP - 2 * CARD_PADDING_H_DP
    val cardChrome = 2 * CARD_PADDING_V_DP + lineDp(CAPTION_SP, CAPTION_LINE_SP)
    val topBar = maxOf(TOP_BAR_MIN_DP, lineDp(TOP_BAR_LABEL_SP, TOP_BAR_LABEL_LINE_SP) + 2 * 8f)   // 8 dp: TopBarPadding, top and bottom
    val clockCard = 2 * CARD_PADDING_V_DP + LINE_EM * spToDp(PORTRAIT_CLOCK_SP.toFloat())
    val arrivalCard = cardChrome + LINE_EM * spToDp(PORTRAIT_ARRIVAL_SP.toFloat())
    // Everything but the three big cards: the paddings, the five gaps between the six rows and the rows above them.
    val otherRows = 2 * PORTRAIT_PADDING_DP + 5 * PORTRAIT_GAP_DP + topBar + clockCard + arrivalCard
    val cardsHeight = heightDp - otherRows
    // One size for every slot and type, fitted for three digits: the slots are equal and never change size.
    val slotDp = portraitOdometerDigitsDp(innerWidth, 3, cardsHeight, cardChrome)
    Column(
        Modifier.fillMaxSize().padding(PORTRAIT_PADDING_DP.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(PORTRAIT_GAP_DP.dp),
    ) {
        TopBar(gps, state.tracking, onStartGps, onStopGps, onSwitchMode, onOpenSettings)
        ClockCard(formatClock(tick.wallMs, wallClock), PORTRAIT_CLOCK_SP)
        ArrivalCard(model, state, tick.wallMs, wallClock)
        slots.slots.forEachIndexed { index, type ->
            SlotBox(slots, index, menuVisible = state.editor == null, onChooseSlot, styles, onSetColors) {
                SlotCard(type, model, state, tick, slotDp, unit, colors = styles.colorsOf(type))
            }
        }
        if (gps.showsBanner) GpsBanner(gps)
    }
}

/**
 * Option C of the landscape design: the odometers on the left; the top bar, the clock, the arrival card and the speed
 * (or the GPS banner, while the speed would read "--" anyway) on the right. An open editor takes over everything below
 * the top bar instead, as it is taller than a card here. Digit sizes are fitted to the space and kept in dp, so a large
 * system font does not clip them; each odometer is fitted to the digits it shows, under a cap that keeps three digits
 * at the D34 maximum and lets one or two grow as far as the card allows ([landscapeOdometerCapDp]), and the Speed is
 * fitted to three digits (D36).
 */
@Composable
private fun LandscapeContent(
    model: LiaisonModel,
    state: LiaisonUiState,
    tick: Tick,
    gps: GpsStatus,
    wallClock: WallClock,
    onSwitchMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartGps: () -> Unit,
    onStopGps: () -> Unit,
    widthDp: Float,
    heightDp: Float,
    unit: DistanceUnit,
    slots: SlotLayout,
    onChooseSlot: (Int, SlotType) -> Unit,
    styles: SlotStyles,
    onSetColors: (SlotType, SlotColors) -> Unit,
) {
    val density = LocalDensity.current
    fun dpToSp(dp: Float): Int = density.floorSp(dp)
    val captionDp = with(density) { LANDSCAPE_CAPTION_LINE_SP.sp.toDp() }.value
    val editor = state.editor
    if (editor != null) {
        Column(Modifier.fillMaxSize().padding(LANDSCAPE_PADDING_DP.dp), verticalArrangement = Arrangement.spacedBy(LANDSCAPE_GAP_DP.dp)) {
            FittingTopBar(gps, state.tracking, onStartGps, onStopGps, onSwitchMode, onOpenSettings)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(Modifier.widthIn(max = LANDSCAPE_EDITOR_MAX_WIDTH_DP.dp).verticalScroll(rememberScrollState())) {
                    if (editor.target == EditorTarget.Arrival) {
                        ArrivalCard(model, state, tick.wallMs, wallClock, editorButtonsBeside = true)
                    } else {
                        val title = if (editor.target == EditorTarget.Odometer1) Res.string.liaison_odometer_1 else Res.string.liaison_odometer_2
                        val odometer = if (editor.target == EditorTarget.Odometer1) state.odometer1 else state.odometer2
                        val slotType = if (editor.target == EditorTarget.Odometer1) SlotType.Odometer1 else SlotType.Odometer2
                        OdometerCard(
                            model, editor.target, stringResource(title), odometer, editor,
                            editorButtonsBeside = true, distanceUnit = unit, colors = styles.colorsOf(slotType),
                        )
                    }
                }
            }
        }
        return
    }
    val rowWidth = widthDp - 2 * LANDSCAPE_PADDING_DP - LANDSCAPE_GAP_DP
    val leftInnerWidth = rowWidth * 1.1f / 2.1f - 2 * CARD_PADDING_H_DP
    val rightInnerWidth = rowWidth / 2.1f - 2 * CARD_PADDING_H_DP
    val odometerInnerHeight = (heightDp - 2 * LANDSCAPE_PADDING_DP - LANDSCAPE_GAP_DP) / 2 - 2 * CARD_PADDING_V_DP
    val gpsBanner = gps.showsBanner
    // The digit size of a slot: an odometer by the digits it shows, Speed for three; [small] is the slot beside the clock.
    fun digitsFor(type: SlotType, innerWidth: Float, innerHeight: Float, small: Boolean): Int {
        val digits = when (type) {
            SlotType.Odometer1 -> integerDigits(state.odometer1.display(unit))
            SlotType.Odometer2 -> integerDigits(state.odometer2.display(unit))
            SlotType.Speed -> 3
        }
        return slotDigitsDp(type, digits, innerWidth, innerHeight - captionDp, small)
    }
    Row(Modifier.fillMaxSize().padding(LANDSCAPE_PADDING_DP.dp), horizontalArrangement = Arrangement.spacedBy(LANDSCAPE_GAP_DP.dp)) {
        Column(Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(LANDSCAPE_GAP_DP.dp)) {
            for (index in 0..1) {
                val type = slots.slots[index]
                if (type == SlotType.Speed && gpsBanner) {
                    GpsBanner(gps, Modifier.weight(1f), fitText = true)
                } else {
                    SlotBox(slots, index, menuVisible = true, onChooseSlot, styles, onSetColors, Modifier.weight(1f)) {
                        SlotCard(
                            type, model, state, tick, digitsFor(type, leftInnerWidth, odometerInnerHeight, small = false), unit,
                            Modifier.fillMaxHeight(), fitCaption = true, colors = styles.colorsOf(type),
                        )
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(LANDSCAPE_GAP_DP.dp)) {
            FittingTopBar(gps, state.tracking, onStartGps, onStopGps, onSwitchMode, onOpenSettings)
            ClockCard(formatClock(tick.wallMs, wallClock), dpToSp(LANDSCAPE_CLOCK_DP))
            ArrivalCard(model, state, tick.wallMs, wallClock, numberSp = dpToSp(26f), fitCaption = true)
            // The slot is measured rather than computed: the rows above it depend on the font metrics.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val type = slots.slots[2]
                if (type == SlotType.Speed && gpsBanner) {
                    GpsBanner(gps, Modifier.fillMaxHeight(), fitText = true)
                } else {
                    val slotInnerHeight = maxHeight.value - 2 * CARD_PADDING_V_DP
                    SlotBox(slots, 2, menuVisible = true, onChooseSlot, styles, onSetColors, Modifier.fillMaxHeight()) {
                        SlotCard(
                            type, model, state, tick, digitsFor(type, rightInnerWidth, slotInnerHeight, small = true), unit,
                            Modifier.fillMaxHeight(), fitCaption = true, colors = styles.colorsOf(type),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The landscape top bar: the full [TopBar] when it fits the width it is given, else the compact one (Switch mode shows
 * only its glyph). Chosen by measuring the full bar, so the label stays wherever it fits, in any language.
 */
@Composable
private fun FittingTopBar(
    gps: GpsStatus,
    tracking: Boolean,
    onStartGps: () -> Unit,
    onStopGps: () -> Unit,
    onSwitchMode: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    SubcomposeLayout { constraints ->
        val full = subcompose(false) { TopBar(gps, tracking, onStartGps, onStopGps, onSwitchMode, onOpenSettings) }
        val fits = full.sumOf { it.maxIntrinsicWidth(Constraints.Infinity) } <= constraints.maxWidth
        val bar = if (fits) {
            full
        } else {
            subcompose(true) { TopBar(gps, tracking, onStartGps, onStopGps, onSwitchMode, onOpenSettings, compactSwitch = true) }
        }
        val placeables = bar.map { it.measure(constraints.copy(minHeight = 0)) }
        layout(constraints.maxWidth, placeables.maxOf { it.height }) { placeables.forEach { it.place(0, 0) } }
    }
}

/**
 * The GPS button on the left; Switch mode and the settings gear on the right. With [compactSwitch] the Switch mode
 * button shows only "⇄" and keeps its label as the content description.
 */
@Composable
private fun TopBar(
    gps: GpsStatus,
    tracking: Boolean,
    onStartGps: () -> Unit,
    onStopGps: () -> Unit,
    onSwitchMode: () -> Unit,
    onOpenSettings: () -> Unit,
    compactSwitch: Boolean = false,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        GpsButton(gps, tracking, onClick = if (tracking) onStopGps else onStartGps)
        ModeSettingsButtons(stringResource(Res.string.liaison_switch_mode), onSwitchMode, onOpenSettings, compactSwitch)
    }
}

@Composable
private fun ClockCard(text: String, sizeSp: Int) {
    PanelCard {
        NumberText(text, sizeSp.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

/**
 * Shown while GPS is stopped or not permitted: why. The top-bar GPS button starts and stops tracking, so the banner has
 * no button. With [fitText] (landscape, where the banner has only the Speed card's slot) the text shrinks until the
 * whole message fits (see [FittedBannerText]).
 */
@Composable
private fun GpsBanner(gps: GpsStatus, modifier: Modifier = Modifier, fitText: Boolean = false) {
    val text = stringResource(
        when (gps) {
            GpsStatus.NoPermission -> Res.string.liaison_gps_permission_needed
            GpsStatus.LocationOff -> Res.string.liaison_gps_location_off
            else -> Res.string.liaison_gps_stopped
        },
    )
    PanelCard(modifier) {
        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            if (fitText) {
                FittedBannerText(text, Modifier.weight(1f).fillMaxHeight())
            } else {
                Text(text, Modifier.weight(1f), color = RallyColors.caption, fontFamily = LocalRallyFonts.current.caption)
            }
        }
    }
}

/**
 * The landscape banner text: the portrait size (the inherited bodyLarge) shrunk until the whole text fits the box, with
 * the line height (1.2 em) and the letter spacing shrinking with it, but not below [BANNER_TEXT_MIN_DP] (a dp floor, so
 * the text can also shrink under a large system font). If it still does not fit at the floor, it scrolls rather than
 * being cut.
 */
@Composable
private fun FittedBannerText(text: String, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = LocalTextStyle.current.copy(color = RallyColors.caption, fontFamily = LocalRallyFonts.current.caption)
    val minSp = with(density) { BANNER_TEXT_MIN_DP.dp.toSp() }.value
    BoxWithConstraints(modifier, contentAlignment = Alignment.CenterStart) {
        val fullSp = style.fontSize.value
        fun styleAt(sizeSp: Float) = style.copy(
            fontSize = sizeSp.sp,
            lineHeight = (sizeSp * 1.2f).sp,
            letterSpacing = (style.letterSpacing.value * sizeSp / fullSp).sp,
        )
        var size = fullSp
        while (
            size > minSp &&
            measurer.measure(text, styleAt(size), constraints = Constraints(maxWidth = constraints.maxWidth)).size.height >
            constraints.maxHeight
        ) {
            size = maxOf(minSp, size - 1f)
        }
        Text(text, Modifier.verticalScroll(rememberScrollState()), style = styleAt(size))
    }
}

@Composable
private fun ArrivalCard(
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

/** The name of a slot type, as shown on its card and in the slot menu. */
@Composable
private fun SlotType.label(): String = stringResource(
    when (this) {
        SlotType.Odometer1 -> Res.string.liaison_odometer_1
        SlotType.Odometer2 -> Res.string.liaison_odometer_2
        SlotType.Speed -> Res.string.liaison_speed
    },
)

/** The card of a [type] (Odometer 1, Odometer 2 or Speed) with [digitsDp] digits; its gestures belong to the type, not the slot. */
@Composable
private fun SlotCard(
    type: SlotType,
    model: LiaisonModel,
    state: LiaisonUiState,
    tick: Tick,
    digitsDp: Int,
    unit: DistanceUnit,
    modifier: Modifier = Modifier,
    fitCaption: Boolean = false,
    colors: SlotColors = SlotColors(),
) {
    when (type) {
        SlotType.Odometer1 -> OdometerCard(
            model, EditorTarget.Odometer1, type.label(), state.odometer1, state.editor, modifier,
            digitsDp, fitCaption = fitCaption, distanceUnit = unit, colors = colors,
        )
        SlotType.Odometer2 -> OdometerCard(
            model, EditorTarget.Odometer2, type.label(), state.odometer2, state.editor, modifier,
            digitsDp, fitCaption = fitCaption, distanceUnit = unit, colors = colors,
        )
        SlotType.Speed -> SpeedCard(
            speedText(state, tick.monotonicMs, model.minSpeedMps, unit), modifier, digitsDp, fitCaption, unit, colors,
        )
    }
}

/** A slot: its card from [content] with the three-dot menu laid over its top-right corner, above the card's own taps. */
@Composable
private fun SlotBox(
    slots: SlotLayout,
    index: Int,
    menuVisible: Boolean,
    onChoose: (Int, SlotType) -> Unit,
    styles: SlotStyles,
    onSetColors: (SlotType, SlotColors) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier) {
        content()
        if (menuVisible) {
            val type = slots.slots[index]
            SlotMenu(slots, index, onChoose, styles.colorsOf(type), { onSetColors(type, it) }, Modifier.align(Alignment.TopEnd))
        }
    }
}

/** The "⋮" button (a 48 dp target) and its menu of the three types; the current one is ticked. */
@Composable
private fun SlotMenu(
    slots: SlotLayout,
    index: Int,
    onChoose: (Int, SlotType) -> Unit,
    colors: SlotColors,
    onSetColors: (SlotColors) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(Res.string.liaison_slot_menu)
    Box(modifier) {
        Box(
            Modifier.size(48.dp).clickable { open = true }.semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text("⋮", color = RallyColors.caption, fontSize = 24.sp)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SlotType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text((if (type == slots.slots[index]) "✓ " else "    ") + type.label()) },
                    onClick = {
                        open = false
                        onChoose(index, type)
                    },
                )
            }
            HorizontalDivider()
            ColorRow(
                stringResource(Res.string.liaison_color_background), SlotBackground.entries, colors.background,
                { it.argb }, { it.label() }, { onSetColors(colors.copy(background = it)) },
            )
            ColorRow(
                stringResource(Res.string.liaison_color_digits), SlotDigits.entries, colors.digits,
                { it.argb }, { it.label() }, { onSetColors(colors.copy(digits = it)) },
            )
        }
    }
}

@Composable
private fun SlotBackground.label(): String = stringResource(
    when (this) {
        SlotBackground.Slate -> Res.string.liaison_color_bg_slate
        SlotBackground.Black -> Res.string.liaison_color_bg_black
        SlotBackground.Navy -> Res.string.liaison_color_bg_navy
        SlotBackground.DarkGreen -> Res.string.liaison_color_bg_darkgreen
        SlotBackground.DarkRed -> Res.string.liaison_color_bg_darkred
    },
)

@Composable
private fun SlotDigits.label(): String = stringResource(
    when (this) {
        SlotDigits.White -> Res.string.liaison_color_digits_white
        SlotDigits.Teal -> Res.string.liaison_color_digits_teal
        SlotDigits.Amber -> Res.string.liaison_color_digits_amber
        SlotDigits.Red -> Res.string.liaison_color_digits_red
        SlotDigits.Yellow -> Res.string.liaison_color_digits_yellow
        SlotDigits.Cyan -> Res.string.liaison_color_digits_cyan
    },
)

/** A titled row of colour dots (40 dp targets, 28 dp circles); the selected one has a ring. A pick leaves the menu open. */
@Composable
private fun <T> ColorRow(
    title: String,
    options: List<T>,
    selected: T,
    argb: (T) -> Long,
    name: @Composable (T) -> String,
    onPick: (T) -> Unit,
) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
        Caption(title)
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEach { option ->
                val description = name(option)
                Box(
                    Modifier.size(40.dp).clickable { onPick(option) }.semantics { contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(28.dp).background(Color(argb(option)), CircleShape).border(1.dp, RallyColors.caption, CircleShape))
                    if (option == selected) Box(Modifier.size(36.dp).border(2.dp, RallyColors.accent, CircleShape))
                }
            }
        }
    }
}

/**
 * Odometer 1: a short tap anywhere in the card resets it, a long press anywhere in the card opens its editor (neither
 * is attached while the editor is showing). Odometer 2: only a long press on its digits opens the editor. The digits
 * are [digitsDp] (not used while the editor shows), centred in [reserveDp] of digit size when given (see [CentredInRest]).
 */
@Composable
private fun OdometerCard(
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
private fun SpeedCard(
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

/**
 * The GPS button: "Start GPS" while tracking is off, "Stop GPS" while it runs. The dot is green with a good fix, amber
 * while searching, grey when off or without permission.
 */
@Composable
private fun GpsButton(status: GpsStatus, tracking: Boolean, onClick: () -> Unit) {
    val color: Color = when (status) {
        GpsStatus.Good -> RallyColors.gpsGreen
        GpsStatus.Searching -> RallyColors.gpsAmber
        GpsStatus.Off, GpsStatus.NoPermission, GpsStatus.LocationOff -> RallyColors.gpsGrey
    }
    OutlinedButton(onClick = onClick, contentPadding = TopBarPadding) {
        Text(stringResource(if (tracking) Res.string.liaison_stop_gps else Res.string.liaison_start_gps), fontSize = 13.sp, maxLines = 1, softWrap = false)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.size(10.dp).background(color, CircleShape))
    }
}
