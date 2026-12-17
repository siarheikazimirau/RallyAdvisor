package com.kazimirau.rallyadvisor.liaison

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.RallyColors
import com.kazimirau.rallyadvisor.app.TopBarPadding
import com.kazimirau.rallyadvisor.recce.Clock
import com.kazimirau.rallyadvisor.resources.*
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

internal data class Tick(val wallMs: Long, val monotonicMs: Long)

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
