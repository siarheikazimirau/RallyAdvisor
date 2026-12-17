package com.kazimirau.rallyadvisor.liaison

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.CheckVector
import com.kazimirau.rallyadvisor.app.EllipsisVerticalVector
import com.kazimirau.rallyadvisor.app.RallyColors
import com.kazimirau.rallyadvisor.resources.*
import org.jetbrains.compose.resources.stringResource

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
internal fun SlotCard(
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
internal fun SlotBox(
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

/** The ellipsis button (a 48 dp target) and its menu of the three types; the current one is ticked. */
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
            Modifier.size(48.dp).clickable(role = Role.Button) { open = true }.semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Icon(EllipsisVerticalVector, contentDescription = null, Modifier.size(24.dp), tint = RallyColors.caption)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SlotType.entries.forEach { type ->
                val current = type == slots.slots[index]
                DropdownMenuItem(
                    text = { Text(type.label()) },
                    // The tick is drawn only; screen readers get the "selected" state instead.
                    leadingIcon = { if (current) Icon(CheckVector, contentDescription = null, Modifier.size(20.dp)) else Box(Modifier.size(20.dp)) },
                    modifier = Modifier.semantics { selected = current },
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

/** A titled row of colour dots (48 dp targets, 28 dp circles); the selected one has a ring. A pick leaves the menu open. */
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
        Row {
            options.forEach { option ->
                val description = name(option)
                val isSelected = option == selected
                Box(
                    Modifier.size(48.dp).clickable(role = Role.Button) { onPick(option) }
                        .semantics { contentDescription = description; this.selected = isSelected },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(28.dp).background(Color(argb(option)), CircleShape).border(1.dp, RallyColors.caption, CircleShape))
                    if (option == selected) Box(Modifier.size(36.dp).border(2.dp, RallyColors.accent, CircleShape))
                }
            }
        }
    }
}
