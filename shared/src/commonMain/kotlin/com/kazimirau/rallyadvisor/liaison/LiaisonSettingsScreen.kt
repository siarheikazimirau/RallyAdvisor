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
    bleButtonResets: Boolean,
    onBleButtonResets: (Boolean) -> Unit,
    useMiles: Boolean,
    onUseMiles: (Boolean) -> Unit,
    version: String,
    onBack: () -> Unit,
    volumeKeysAvailable: Boolean = true,
    bleButtonStatus: BleButtonStatus? = null,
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
        if (bleButtonStatus != null) {
            SwitchRow(
                stringResource(Res.string.liaison_ble_button_reset), bleButtonResets, onBleButtonResets,
                hint = stringResource(
                    if (!bleButtonResets) Res.string.liaison_ble_button_hint
                    else when (bleButtonStatus) {
                        BleButtonStatus.Off -> Res.string.liaison_ble_button_waits
                        BleButtonStatus.NoPermission -> Res.string.liaison_ble_button_no_permission
                        BleButtonStatus.BluetoothOff -> Res.string.liaison_ble_button_bluetooth_off
                        BleButtonStatus.Binding -> Res.string.liaison_ble_button_binding
                        BleButtonStatus.Searching -> Res.string.liaison_ble_button_searching
                        BleButtonStatus.Connected -> Res.string.liaison_ble_button_connected
                    },
                ),
            )
        }
        SwitchRow(stringResource(Res.string.liaison_use_miles), useMiles, onUseMiles)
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
