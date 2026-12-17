package com.kazimirau.rallyadvisor.liaison

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.ChevronDownVector
import com.kazimirau.rallyadvisor.app.ChevronUpVector
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.app.RallyColors
import com.kazimirau.rallyadvisor.resources.*
import org.jetbrains.compose.resources.stringResource

/** A bordered dark card, as in the mock-ups. */
@Composable
internal fun PanelCard(modifier: Modifier = Modifier, background: Color = RallyColors.card, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(16.dp))
            .border(1.dp, RallyColors.cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) { content() }
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier, color: Color = RallyColors.caption, textAlign: TextAlign? = null) {
    Text(text, modifier, color = color, fontSize = 13.sp, fontFamily = LocalRallyFonts.current.caption, maxLines = 1, textAlign = textAlign)
}

/** Digits in the number font; tabular figures keep them from jittering as they tick. */
@Composable
internal fun NumberText(
    text: String,
    size: TextUnit,
    color: Color = RallyColors.text,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    Text(
        text,
        modifier,
        style = TextStyle(
            color = color,
            fontSize = size,
            fontFamily = LocalRallyFonts.current.number,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
            textAlign = textAlign ?: TextAlign.Unspecified,
        ),
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun Arrow(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(48.dp).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, Modifier.size(28.dp), tint = RallyColors.accent) }
}

@Composable
private fun DigitBox(digit: Int, digitColor: Color) {
    Box(
        Modifier.fillMaxWidth().height(64.dp)
            .background(RallyColors.background, RoundedCornerShape(10.dp))
            .border(1.dp, RallyColors.cardBorder, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) { NumberText(digit.toString(), 44.sp, digitColor) }
}

/** One column per digit (up arrow, digit, down arrow); [separators] maps a cell index to the text shown after it. */
@Composable
internal fun DigitCells(
    editor: DigitEditor,
    separators: Map<Int, String>,
    onUp: (Int) -> Unit,
    onDown: (Int) -> Unit,
    modifier: Modifier = Modifier,
    digitColor: Color = RallyColors.text,
) {
    val up = stringResource(Res.string.liaison_digit_up)
    val down = stringResource(Res.string.liaison_digit_down)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        editor.digits.forEachIndexed { index, digit ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Arrow(ChevronUpVector, up) { onUp(index) }
                DigitBox(digit, digitColor)
                Arrow(ChevronDownVector, down) { onDown(index) }
            }
            separators[index]?.let { NumberText(it, 36.sp, RallyColors.caption) }
        }
    }
}

/**
 * Title, digit cells, and the Reset and Apply buttons: below the cells, Reset left and Apply right; or, with
 * [buttonsBeside] (the landscape takeover), in a column to the right of the cells, Reset over Apply, which saves the
 * height of the button row.
 */
@Composable
internal fun EditorBody(
    title: String,
    editor: DigitEditor,
    separators: Map<Int, String>,
    model: LiaisonModel,
    buttonsBeside: Boolean = false,
    digitColor: Color = RallyColors.text,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Caption(title.uppercase())
        if (buttonsBeside) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DigitCells(editor, separators, model::editorUp, model::editorDown, Modifier.weight(1f), digitColor)
                Column(Modifier.width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResetButton(model, Modifier.fillMaxWidth())
                    ApplyButton(model, Modifier.fillMaxWidth())
                }
            }
        } else {
            DigitCells(editor, separators, model::editorUp, model::editorDown, digitColor = digitColor)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResetButton(model, Modifier.weight(1f))
                ApplyButton(model, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ResetButton(model: LiaisonModel, modifier: Modifier) {
    OutlinedButton(onClick = model::editorReset, modifier = modifier) {
        Text(stringResource(Res.string.liaison_reset).uppercase())
    }
}

@Composable
private fun ApplyButton(model: LiaisonModel, modifier: Modifier) {
    Button(onClick = model::applyEditor, modifier = modifier) {
        Text(stringResource(Res.string.liaison_apply).uppercase())
    }
}
