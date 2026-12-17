package com.kazimirau.rallyadvisor.recce

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.resources.*
import org.jetbrains.compose.resources.stringResource

/** [value] dp as a text size that ignores the system font scale. */
@Composable
internal fun fixedSp(value: Int): TextUnit = with(LocalDensity.current) { value.dp.toSp() }

/** [value] as a text size that follows the system font scale only up to [maxScale] times, for text in a space that cannot grow. */
@Composable
internal fun cappedSp(value: Int, maxScale: Float): TextUnit = fixedSp(value) * minOf(LocalDensity.current.fontScale, maxScale)

/** A single-line, rounded input with an optional unit at its end; [description] is what a screen reader says. */
@Composable
internal fun InputField(
    value: String,
    onChange: (String) -> Unit,
    description: String,
    modifier: Modifier,
    background: Color,
    isError: Boolean = false,
    suffix: String? = null,
    numeric: Boolean = true,
    focusRequester: FocusRequester? = null,
) {
    val fonts = LocalRallyFonts.current
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = GradeUi.text, fontSize = 16.sp, fontFamily = fonts.caption, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(GradeUi.accent),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
        modifier = modifier.height(48.dp).let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
            .semantics { contentDescription = description },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().background(background, shape).border(1.dp, if (isError) MaterialTheme.colorScheme.error else GradeUi.border, shape).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) { inner() }
                if (suffix != null) Text(suffix, color = GradeUi.secondary, fontSize = 16.sp, fontFamily = fonts.caption)
            }
        },
    )
}

@Composable
internal fun ErrorText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp, bottom = 2.dp))
}

/** The small "i" icon (18 dp drawn, 48 dp touch target); tapping it opens the explanation of the field next to it. */
@Composable
internal fun InfoButton(onClick: () -> Unit) {
    val description = stringResource(Res.string.settings_info)
    Box(Modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        InfoIcon(GradeUi.secondary)
    }
}

/** The "+" at the right end of the scale row: a round outlined button (46 dp drawn inside a 48 dp touch area); dimmed and inert when off. */
@Composable
internal fun PlusButton(enabled: Boolean, description: String, onClick: () -> Unit) {
    val color = if (enabled) GradeUi.text else GradeUi.border
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(1.dp)
            .border(1.dp, GradeUi.border, CircleShape),
        contentAlignment = Alignment.Center,
    ) { PlusIcon(color) }
}

/** A chip of the scale row: tap selects, long press asks for the menu. Filled when [selected], outlined otherwise. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PresetChip(title: String, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val fonts = LocalRallyFonts.current
    val longClickLabel = stringResource(Res.string.settings_delete_menu)
    // The touch target is at least 48 dp; the 1 dp padding keeps the drawn chip 46 dp high.
    Box(
        Modifier.heightIn(min = 48.dp).clip(shape)
            .combinedClickable(role = Role.Button, onLongClickLabel = longClickLabel, onClick = onClick, onLongClick = onLongClick)
            .semantics { this.selected = selected }
            .padding(vertical = 1.dp)
            .clip(shape)
            .let { if (selected) it.background(GradeUi.accent, shape) else it.border(1.dp, GradeUi.border, shape) }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            color = if (selected) GradeUi.onAccent else GradeUi.text,
            fontSize = 14.sp,
            fontFamily = fonts.number,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
internal fun FieldMessage.text(): String = when (this) {
    FieldMessage.EnterWholeNumber -> stringResource(Res.string.msg_enter_whole_number)
    FieldMessage.DigitsOnly -> stringResource(Res.string.msg_digits_only)
    is FieldMessage.AtMostDigits -> stringResource(Res.string.msg_at_most_digits, max)
    is FieldMessage.AtMostAngle -> stringResource(Res.string.msg_at_most_angle, max)
    is FieldMessage.EnterLabel -> stringResource(Res.string.msg_enter_label, max)
    is FieldMessage.EnterName -> stringResource(Res.string.msg_enter_name, max)
    is FieldMessage.AtMostChars -> stringResource(Res.string.msg_at_most_chars, max)
    FieldMessage.AlreadyUsed -> stringResource(Res.string.msg_already_used)
    is FieldMessage.MustExceedNothing -> stringResource(Res.string.msg_must_exceed_nothing, value)
    is FieldMessage.MustExceedGrade -> stringResource(Res.string.msg_must_exceed_grade, gradeName, value)
    is FieldMessage.HysteresisBelowNothing -> stringResource(Res.string.msg_hysteresis_below_nothing, nothingEnd)
    is FieldMessage.HysteresisTooLarge -> stringResource(Res.string.msg_hysteresis_too_large, smallestGap, max)
    FieldMessage.InvalidCombination -> stringResource(Res.string.msg_invalid_combination)
}

@Composable
internal fun GradeScalePreset.displayTitle(): String = when (this) {
    GradeScalePreset.ONE_TO_SIX -> stringResource(Res.string.settings_preset_one_to_six)
    GradeScalePreset.SIX_TO_ONE -> stringResource(Res.string.settings_preset_six_to_one)
    GradeScalePreset.ONE_TO_NINE -> stringResource(Res.string.settings_preset_one_to_nine)
    GradeScalePreset.NINE_TO_ONE -> stringResource(Res.string.settings_preset_nine_to_one)
}
