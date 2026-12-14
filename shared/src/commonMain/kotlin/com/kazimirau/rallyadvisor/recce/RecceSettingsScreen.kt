package com.kazimirau.rallyadvisor.recce

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.app.PrivacyPolicyLink
import com.kazimirau.rallyadvisor.app.RallyColors
import com.kazimirau.rallyadvisor.liaison.Caption
import com.kazimirau.rallyadvisor.liaison.NumberText
import com.kazimirau.rallyadvisor.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * The Recce app settings: three switches and the peak delay (shown only while "Show peak" is on). Every change goes to
 * [onChange] at once; there is no Save button. The delay text is a draft owned by this screen: a valid value is sent on
 * every edit, an invalid one shows an error and sends nothing, so the caller always holds the last valid delay.
 * Same look as the Liaison settings screen.
 */
@Composable
fun RecceSettingsScreen(
    settings: RecceSettings,
    onChange: (RecceSettings) -> Unit,
    version: String,
    onBack: () -> Unit,
    volumeKeysAvailable: Boolean = true,
    modifier: Modifier = Modifier,
) {
    // The draft starts from the saved delay; it lives outside the delay row so hiding and showing the row keeps it.
    var delayText by remember { mutableStateOf(formatPeakDelaySeconds(settings.peakDelayMs)) }
    val delayInvalid = parsePeakDelaySeconds(delayText) == null
    val fonts = LocalRallyFonts.current
    Column(
        modifier.fillMaxSize().background(RallyColors.background).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NumberText(stringResource(Res.string.recce_settings_title), 28.sp)
        if (volumeKeysAvailable) {
            SwitchRow(
                label = stringResource(Res.string.recce_settings_volume_keys),
                checked = settings.volumeKeysSetStraight,
                onCheckedChange = { onChange(settings.copy(volumeKeysSetStraight = it)) },
            )
        }
        SwitchRow(
            label = stringResource(Res.string.recce_settings_show_peak),
            checked = settings.showPeak,
            onCheckedChange = {
                // A half-typed delay is dropped with the row: it comes back showing the last valid value, no error.
                if (!it && parsePeakDelaySeconds(delayText) == null) delayText = formatPeakDelaySeconds(settings.peakDelayMs)
                onChange(settings.copy(showPeak = it))
            },
        )
        if (settings.showPeak) {
            val delayLabel = stringResource(Res.string.recce_settings_peak_delay)
            Column(Modifier.fillMaxWidth().padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        delayLabel,
                        Modifier.weight(1f),
                        color = RallyColors.text,
                        fontSize = 18.sp,
                        fontFamily = fonts.caption,
                    )
                    DelayField(
                        value = delayText,
                        onValueChange = { text ->
                            delayText = text
                            parsePeakDelaySeconds(text)?.let { ms -> onChange(settings.copy(peakDelayMs = ms)) }
                        },
                        description = delayLabel,
                        isError = delayInvalid,
                        unit = stringResource(Res.string.recce_settings_seconds_unit),
                    )
                }
                if (delayInvalid) {
                    Text(
                        stringResource(Res.string.recce_settings_delay_error),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        fontFamily = fonts.caption,
                    )
                }
                Text(
                    stringResource(Res.string.recce_settings_peak_delay_hint),
                    color = RallyColors.caption,
                    fontSize = 13.sp,
                    fontFamily = fonts.caption,
                )
            }
        }
        SwitchRow(
            label = stringResource(Res.string.recce_settings_show_angle),
            checked = settings.showAngle,
            onCheckedChange = { onChange(settings.copy(showAngle = it)) },
        )
        Caption(stringResource(Res.string.app_version, version))
        PrivacyPolicyLink()
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(Res.string.recce_settings_back).uppercase())
        }
    }
}

/** A label with a switch at its end; the switch carries the label as its screen-reader description. */
@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            Modifier.weight(1f).padding(end = 12.dp),
            color = RallyColors.text,
            fontSize = 18.sp,
            fontFamily = LocalRallyFonts.current.caption,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

/** A single-line, 48 dp high decimal input with [unit] at its end; the border turns red while [isError]. */
@Composable
private fun DelayField(
    value: String,
    onValueChange: (String) -> Unit,
    description: String,
    isError: Boolean,
    unit: String,
) {
    val fonts = LocalRallyFonts.current
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = RallyColors.text, fontSize = 18.sp, fontFamily = fonts.caption, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(RallyColors.accent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.width(112.dp).height(48.dp).semantics { contentDescription = description },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().background(RallyColors.card, shape)
                    .border(1.dp, if (isError) MaterialTheme.colorScheme.error else RallyColors.cardBorder, shape)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) { inner() }
                Text(unit, color = RallyColors.caption, fontSize = 16.sp, fontFamily = fonts.caption)
            }
        },
    )
}
