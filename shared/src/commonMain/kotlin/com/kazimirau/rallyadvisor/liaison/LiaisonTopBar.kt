package com.kazimirau.rallyadvisor.liaison

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.app.ModeSettingsButtons
import com.kazimirau.rallyadvisor.app.RallyColors
import com.kazimirau.rallyadvisor.app.TopBarPadding
import com.kazimirau.rallyadvisor.resources.*
import kotlin.math.floor
import org.jetbrains.compose.resources.stringResource

/**
 * The landscape top bar: the full [TopBar] when it fits the width it is given, else the compact one (Switch mode shows
 * only its glyph). Chosen by measuring the full bar, so the label stays wherever it fits, in any language.
 */
@Composable
internal fun FittingTopBar(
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
internal fun TopBar(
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

/**
 * Shown while GPS is stopped or not permitted: why. The top-bar GPS button starts and stops tracking, so the banner has
 * no button. With [fitText] (landscape, where the banner has only the Speed card's slot) the text shrinks until the
 * whole message fits (see [FittedBannerText]).
 */
@Composable
internal fun GpsBanner(gps: GpsStatus, modifier: Modifier = Modifier, fitText: Boolean = false) {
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
