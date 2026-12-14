package com.kazimirau.rallyadvisor.recce

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.app.ModeSettingsButtons
import com.kazimirau.rallyadvisor.app.TopBarPadding
import com.kazimirau.rallyadvisor.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun RecceScreen(
    state: RecceUiState,
    settings: RecceSettings,
    onSetStraight: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGrades: () -> Unit,
    onSwitchMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)) {
        // The top row and the bottom button have the same height, so the grade between them sits in the middle of the screen.
        Row(Modifier.fillMaxWidth().height(BAR_HEIGHT), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            ModeSettingsButtons(
                modeLabel = stringResource(Res.string.recce_switch_mode),
                onSwitchMode = onSwitchMode,
                onOpenSettings = onOpenSettings,
                onOpenGrades = onOpenGrades,
                gradesDescription = stringResource(Res.string.recce_grade_settings),
            )
        }
        Spacer(Modifier.height(8.dp))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (state.status == SensorStatus.Unavailable) {
                Text(
                    stringResource(Res.string.recce_sensor_unavailable),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            } else {
                GradeDisplay(state, settings, availableWidthDp = maxWidth.value, availableHeightDp = maxHeight.value)
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onSetStraight, modifier = Modifier.fillMaxWidth().height(BAR_HEIGHT), contentPadding = TopBarPadding) { Text(stringResource(Res.string.recce_set_straight)) }
    }
}

private val BAR_HEIGHT = 48.dp

/**
 * The phone turns with the wheel, so the grade is rotated back to stay upright in the driver's view. Upright means
 * relative to gravity, so this uses the gravity angle (rawAngleDeg), not the Set-straight-relative angleDeg: a phone
 * mounted crooked or in landscape still shows an upright grade. Above the big grade sits the peak grade, below it,
 * small, the wheel angle (or the waiting message), each in a box of the same height so the big grade is exactly at the
 * centre of the block. The label is sized from the free area ([gradeLabelFontSizeDp]), so the block fits at every rotation on
 * any screen size and aspect ratio. Text sizes are fixed dp: this is a dashboard, not reading text.
 */
@Composable
private fun GradeDisplay(state: RecceUiState, settings: RecceSettings, availableWidthDp: Float, availableHeightDp: Float) {
    val live = state.status == SensorStatus.Live
    val fonts = LocalRallyFonts.current
    val rotation = if (live) state.rawAngleDeg else 0f   // Compose rotates clockwise for positive values; angle is CCW positive
    val bigLabel = gradeLabel(state.liveGrade)
    // With the peak and angle lines off (and no waiting message to show) the side boxes are dropped and the label gets their room.
    val sideLine = if (settings.showPeak || settings.showAngle || !live) BIG_GRADE_SIDE_LINE_DP else 0f
    val labelSize = with(LocalDensity.current) { gradeLabelFontSizeDp(bigLabel, availableWidthDp, availableHeightDp, 2 * sideLine).dp.toSp() }
    val peakSize = with(LocalDensity.current) { 40.dp.toSp() }
    val angleSize = with(LocalDensity.current) { 14.dp.toSp() }
    Column(Modifier.rotate(rotation), horizontalAlignment = Alignment.CenterHorizontally) {
        // The peak line above and the angle line below sit in boxes of the same height, so the big grade is at the
        // exact centre of the block (the block turns around its centre, so the grade does not move while it turns).
        Box(Modifier.height(sideLine.dp), contentAlignment = Alignment.BottomCenter) {
            if (settings.showPeak) {
                Text(
                    stringResource(Res.string.recce_peak, gradeLabel(state.peakGrade)),
                    color = gradeColor(state.peakGrade),
                    fontSize = peakSize,
                    fontFamily = fonts.number,
                )
            }
        }
        Text(
            bigLabel,
            color = gradeColor(state.liveGrade),
            fontSize = labelSize,
            fontFamily = fonts.number,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.wrapContentWidth(unbounded = true),   // never cut a wide label at the edge of its box
        )
        Box(Modifier.height(sideLine.dp), contentAlignment = Alignment.TopCenter) {
            if (live) {
                if (settings.showAngle) Text(
                    stringResource(Res.string.recce_angle, formatDeg(state.angleDeg)),
                    color = Color.LightGray,
                    fontSize = angleSize,
                    fontFamily = fonts.caption,
                )
            } else {
                Text(stringResource(Res.string.recce_waiting), color = Color.Gray, fontSize = angleSize, fontFamily = fonts.caption)
            }
        }
    }
}
