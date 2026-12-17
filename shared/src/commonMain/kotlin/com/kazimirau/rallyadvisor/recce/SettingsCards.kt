package com.kazimirau.rallyadvisor.recce

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.resources.*
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource

/** A rounded dark card that groups related controls. */
@Composable
internal fun SettingCard(
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    borderColor: Color = GradeUi.border,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(shape).background(GradeUi.surface, shape).border(1.dp, borderColor, shape).padding(padding),
        content = content,
    )
}

/** A card with an icon, a title with an info button and one angle field ("Grade nothing to", hysteresis). */
@Composable
internal fun AngleCard(
    icon: @Composable () -> Unit,
    title: String,
    onInfo: () -> Unit,
    value: String,
    error: String?,
    onChange: (String) -> Unit,
) {
    SettingCard(RoundedCornerShape(14.dp), padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(12.dp))
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                // The title shares the row with a 112 dp field, so its growth with the system font size stops at 1.15 times
                // (a longer word such as "Гистерезис" would otherwise break in the middle at 1.5 times).
                Text(
                    title,
                    color = GradeUi.text,
                    fontSize = cappedSp(16, 1.15f),
                    fontFamily = LocalRallyFonts.current.number,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f, fill = false),
                )
                InfoButton(onInfo)
            }
            InputField(value, onChange, title, Modifier.width(112.dp), GradeUi.elevated, isError = error != null, suffix = "°")
        }
        error?.let { ErrorText(it) }
    }
}

/**
 * The first row of the thresholds card: the "grade nothing to" angle, shown as the row "None". It is not a grade, so it
 * has no menu button and no delete button (their places stay empty, so the angle field lines up with the grades below)
 * and its label is a fixed box in the form of the label fields, not an input. [description] is what a screen reader says.
 */
@Composable
internal fun NothingToRow(description: String, value: String, error: String?, onChange: (String) -> Unit) {
    val fonts = LocalRallyFonts.current
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(48.dp))   // where the menu button of a grade sits
            Box(
                Modifier.weight(0.9f).height(48.dp).clip(shape).border(1.dp, GradeUi.border, shape).padding(horizontal = 12.dp)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    stringResource(Res.string.settings_none),
                    color = GradeUi.secondary,
                    fontSize = cappedSp(16, 1.3f),
                    fontFamily = fonts.caption,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            InputField(value, onChange, description, Modifier.weight(1.1f), GradeUi.surface, isError = error != null, suffix = "°")
            Spacer(Modifier.width(48.dp))   // where the delete button of a grade sits
        }
        error?.let { Column(Modifier.padding(start = 52.dp)) { ErrorText(it) } }
    }
}

/** One grade: the add menu, the label, the upper bound (or "and above" for the sharpest) and the delete button. */
@Composable
internal fun GradeRow(
    row: GradeRowDraft,
    isSharpest: Boolean,
    canAdd: Boolean,
    canDelete: Boolean,
    labelError: String?,
    boundError: String?,
    angleDescription: String,
    requestFocus: Boolean,
    onFocusDone: () -> Unit,
    onAddAbove: () -> Unit,
    onAddBelow: () -> Unit,
    onLabel: (String) -> Unit,
    onBound: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val deleteDescription = stringResource(Res.string.settings_delete)
    val labelFocus = remember { FocusRequester() }
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            labelFocus.requestFocus()
            onFocusDone()
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            AddRowMenuButton(enabled = canAdd, onAddAbove = onAddAbove, onAddBelow = onAddBelow)
            InputField(
                row.label, onLabel, stringResource(Res.string.settings_label), Modifier.weight(0.9f), GradeUi.elevated,
                isError = labelError != null, numeric = false, focusRequester = labelFocus,
            )
            if (isSharpest) {
                Box(
                    Modifier.weight(1.1f).height(48.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, GradeUi.border, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        stringResource(Res.string.settings_and_above),
                        color = GradeUi.secondary,
                        fontSize = cappedSp(16, 1.3f),
                        fontFamily = LocalRallyFonts.current.caption,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                InputField(row.bound, onBound, angleDescription, Modifier.weight(1.1f), GradeUi.surface, isError = boundError != null, suffix = "°")
            }
            IconButton(
                onClick = onDelete,
                enabled = canDelete,
                modifier = Modifier.size(48.dp).semantics { contentDescription = deleteDescription },
            ) { TrashIcon(if (canDelete) GradeUi.text else GradeUi.border) }
        }
        Column(Modifier.padding(start = 52.dp)) {
            labelError?.let { ErrorText(it) }
            boundError?.let { ErrorText(it) }
        }
    }
}

/** The three-dot button on the left of a grade row: opens a menu to add a grade above or below the row. */
@Composable
private fun AddRowMenuButton(enabled: Boolean, onAddAbove: () -> Unit, onAddBelow: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(Res.string.settings_add_grade)
    val fonts = LocalRallyFonts.current
    Box {
        IconButton(
            onClick = { open = true },
            enabled = enabled,
            modifier = Modifier.size(48.dp).semantics { contentDescription = description },
        ) { MoreVerticalIcon(if (enabled) GradeUi.secondary else GradeUi.border) }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.width(232.dp),
            shape = RoundedCornerShape(10.dp),
            containerColor = GradeUi.popup,
        ) {
            for ((label, action) in listOf(Res.string.settings_add_above to onAddAbove, Res.string.settings_add_below to onAddBelow)) {
                DropdownMenuItem(
                    text = { Text(stringResource(label), color = GradeUi.text, fontSize = 16.sp, fontFamily = fonts.number, fontWeight = FontWeight.SemiBold) },
                    onClick = { open = false; action() },
                    modifier = Modifier.height(56.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                )
            }
        }
    }
}

/** The collapsible bar that shows the grades over the angle axis, drawn from the form as typed. */
@Composable
internal fun PreviewCard(segments: List<PreviewSegment>?, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    SettingCard(RoundedCornerShape(16.dp), modifier, borderColor = GradeUi.previewBorder) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onToggle), verticalAlignment = Alignment.CenterVertically) {
            ChartSplineIcon(GradeUi.text)
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(Res.string.settings_preview_title),
                color = GradeUi.text,
                fontSize = 16.sp,
                fontFamily = LocalRallyFonts.current.caption,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            ChevronDownIcon(GradeUi.secondary)
        }
        if (open) {
            Spacer(Modifier.height(16.dp))
            if (segments == null) {
                Text(stringResource(Res.string.settings_preview_empty), color = GradeUi.muted, fontSize = 13.sp)
            } else {
                PreviewBar(segments)
            }
        }
    }
}

@Composable
private fun PreviewBar(segments: List<PreviewSegment>) {
    val deadZone = segments.first().fromDeg
    val total = segments.last().toDeg
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().height(40.dp).clip(shape)) {
        if (deadZone > 0) Box(Modifier.weight(deadZone.toFloat()).fillMaxHeight().background(GradeUi.elevated))
        segments.forEachIndexed { i, s ->
            Box(
                Modifier.weight((s.toDeg - s.fromDeg).toFloat()).fillMaxHeight().background(previewGradeColor(i, segments.size)),
                contentAlignment = Alignment.Center,
            ) { Text(s.label, color = GradeUi.onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
        }
    }
    val fontScale = LocalDensity.current.fontScale
    val labelWidth = 32.dp * fontScale
    BoxWithConstraints(Modifier.fillMaxWidth().height(32.dp * fontScale)) {
        var lastLabelX = -100f
        for (deg in listOf(0) + segments.map { it.fromDeg }) {
            val x = maxWidth * (deg.toFloat() / total)
            Box(Modifier.offset(x = x).width(1.dp).height(8.dp).background(GradeUi.muted))
            if (x.value - lastLabelX >= 18f * fontScale) {   // skip a label that would sit on top of the previous one
                lastLabelX = x.value
                Text(
                    "$deg°",
                    color = GradeUi.secondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.offset(x = x - labelWidth / 2, y = 10.dp).width(labelWidth),
                )
            }
        }
    }
}
