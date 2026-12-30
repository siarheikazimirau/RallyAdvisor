package com.kazimirau.rallyadvisor.liaison

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazimirau.rallyadvisor.app.LocalRallyFonts
import com.kazimirau.rallyadvisor.app.PrivacyPolicyLink
import com.kazimirau.rallyadvisor.app.RallyColors
import com.kazimirau.rallyadvisor.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun LiaisonSettingsScreen(
    keepScreenOn: Boolean,
    onKeepScreenOn: (Boolean) -> Unit,
    volumeKeyResets: Boolean,
    onVolumeKeyResets: (Boolean) -> Unit,
    previousTrackResets: Boolean,
    onPreviousTrackResets: (Boolean) -> Unit,
    useMiles: Boolean,
    onUseMiles: (Boolean) -> Unit,
    version: String,
    onBack: () -> Unit,
    volumeKeysAvailable: Boolean = true,
    osmandWidgets: Boolean = false,
    onOsmandWidgets: (Boolean) -> Unit = {},
    osmandAvailable: Boolean = false,
    previousTrackAvailable: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().background(RallyColors.background).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NumberText(stringResource(Res.string.liaison_settings_title), 28.sp)
        SwitchRow(stringResource(Res.string.liaison_keep_screen_on), keepScreenOn, onKeepScreenOn)
        if (volumeKeysAvailable) SwitchRow(stringResource(Res.string.liaison_volume_reset), volumeKeyResets, onVolumeKeyResets)
        if (previousTrackAvailable) {
            SwitchRow(
                stringResource(Res.string.liaison_previous_track_reset), previousTrackResets, onPreviousTrackResets,
                hint = stringResource(Res.string.liaison_previous_track_reset_hint),
            )
        }
        SwitchRow(stringResource(Res.string.liaison_use_miles), useMiles, onUseMiles)
        if (osmandAvailable) {
            // Integration with third-party services. Only on Android: OsmAnd for iOS has no widget API.
            Text(
                stringResource(Res.string.liaison_integrations_title),
                Modifier.padding(top = 8.dp),
                color = RallyColors.caption,
                fontSize = 14.sp,
                fontFamily = LocalRallyFonts.current.caption,
            )
            SwitchRow(stringResource(Res.string.liaison_osmand_widget), osmandWidgets, onOsmandWidgets)
            Text(
                stringResource(Res.string.liaison_osmand_widget_hint),
                color = RallyColors.caption,
                fontSize = 13.sp,
                fontFamily = LocalRallyFonts.current.caption,
            )
            // OsmAnd does not place the widgets itself: the rider adds them once, and OsmAnd remembers the place.
            if (osmandWidgets) {
                Text(
                    stringResource(Res.string.liaison_osmand_add_hint),
                    color = RallyColors.text,
                    fontSize = 13.sp,
                    fontFamily = LocalRallyFonts.current.caption,
                )
            }
        }
        Caption(stringResource(Res.string.liaison_version, version))
        PrivacyPolicyLink()
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.liaison_back).uppercase())
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, hint: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, color = RallyColors.text, fontSize = 18.sp, fontFamily = LocalRallyFonts.current.caption)
            if (hint != null) {
                Text(hint, color = RallyColors.caption, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = LocalRallyFonts.current.caption)
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
