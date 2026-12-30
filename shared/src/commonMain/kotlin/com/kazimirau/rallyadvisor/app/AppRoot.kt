package com.kazimirau.rallyadvisor.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kazimirau.rallyadvisor.App
import com.kazimirau.rallyadvisor.liaison.DistanceUnit
import com.kazimirau.rallyadvisor.liaison.LiaisonModel
import com.kazimirau.rallyadvisor.liaison.LiaisonScreen
import com.kazimirau.rallyadvisor.liaison.LiaisonSettingsScreen
import com.kazimirau.rallyadvisor.liaison.WallClock
import com.kazimirau.rallyadvisor.recce.Clock
import com.kazimirau.rallyadvisor.recce.RecceViewModel

/**
 * The app shell: the mode selection, Recce, or Liaison. [backHandler] is the platform hook: while enabled it must call
 * `onBack` when the system Back action happens. A null [onCloseApp] hides the Close app button, and
 * [volumeKeysAvailable] false hides the two volume-key switches (iOS can do neither), [osmandAvailable] true shows
 * the "Integration with third-party services" group with the OsmAnd widget switch (Android only), and
 * [previousTrackAvailable] true shows the switch for the "previous track" button (Android only).
 */
@Composable
fun AppRoot(
    navigator: AppNavigator,
    recce: RecceViewModel,
    liaison: LiaisonModel,
    wallClock: WallClock,
    monotonic: Clock,
    appVersion: String,
    onStartGps: () -> Unit,
    onStopGps: () -> Unit,
    onCloseApp: (() -> Unit)?,
    backHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> },
    onRecceSettingsOpenChange: (Boolean) -> Unit = {},
    onLiaisonSettingsOpenChange: (Boolean) -> Unit = {},
    volumeKeysAvailable: Boolean = true,
    osmandAvailable: Boolean = false,
    previousTrackAvailable: Boolean = false,
) {
    val screen by navigator.screen.collectAsState()
    val launchInLast by navigator.launchInLastMode.collectAsState()
    val keepScreenOn by navigator.keepScreenOn.collectAsState()
    val volumeKeyResets by navigator.volumeKeyResets.collectAsState()
    val previousTrackResets by navigator.previousTrackResets.collectAsState()
    val useMiles by navigator.useMiles.collectAsState()
    val osmandWidgets by navigator.osmandWidgets.collectAsState()
    val slotLayout by navigator.slotLayout.collectAsState()
    val slotStyles by navigator.slotStyles.collectAsState()
    val liaisonState by liaison.state.collectAsState()
    var liaisonSettingsOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(liaisonSettingsOpen) { onLiaisonSettingsOpenChange(liaisonSettingsOpen) }
    DisposableEffect(Unit) { onDispose { onLiaisonSettingsOpenChange(false) } }

    val current = screen
    val selectingFromMode = current is AppScreen.Selecting && current.cameFrom != null
    val inLiaison = current is AppScreen.Running && current.mode == AppMode.Liaison
    backHandler(selectingFromMode || (inLiaison && (liaisonSettingsOpen || liaisonState.editor != null))) {
        when {
            selectingFromMode -> navigator.back()
            liaisonSettingsOpen -> liaisonSettingsOpen = false
            else -> liaison.closeEditor()
        }
    }

    fun switchMode() {
        liaison.closeEditor()
        liaisonSettingsOpen = false
        navigator.openSelection()
    }

    RallyTheme {
        when (current) {
            is AppScreen.Selecting -> ModeSelectionScreen(
                current = current.cameFrom,
                launchInLastMode = launchInLast,
                onSelectMode = navigator::selectMode,
                onToggleLaunch = navigator::setLaunchInLastMode,
                onCloseApp = onCloseApp,
            )
            is AppScreen.Running -> when (current.mode) {
                AppMode.Recce -> App(recce, backHandler, onSwitchMode = ::switchMode, onSettingsOpenChange = onRecceSettingsOpenChange, version = appVersion, volumeKeysAvailable = volumeKeysAvailable)
                AppMode.Liaison -> if (liaisonSettingsOpen) {
                    LiaisonSettingsScreen(
                        keepScreenOn = keepScreenOn,
                        onKeepScreenOn = navigator::setKeepScreenOn,
                        volumeKeyResets = volumeKeyResets,
                        onVolumeKeyResets = navigator::setVolumeKeyResets,
                        previousTrackResets = previousTrackResets,
                        onPreviousTrackResets = navigator::setPreviousTrackResets,
                        useMiles = useMiles,
                        onUseMiles = navigator::setUseMiles,
                        version = appVersion,
                        onBack = { liaisonSettingsOpen = false },
                        volumeKeysAvailable = volumeKeysAvailable,
                        osmandWidgets = osmandWidgets,
                        onOsmandWidgets = navigator::setOsmandWidgets,
                        osmandAvailable = osmandAvailable,
                        previousTrackAvailable = previousTrackAvailable,
                    )
                } else {
                    LiaisonScreen(
                        model = liaison,
                        wallClock = wallClock,
                        monotonic = monotonic,
                        onSwitchMode = ::switchMode,
                        onOpenSettings = { liaisonSettingsOpen = true },
                        onStartGps = onStartGps,
                        onStopGps = onStopGps,
                        unit = if (useMiles) DistanceUnit.Mi else DistanceUnit.Km,
                        slots = slotLayout,
                        onChooseSlot = navigator::chooseSlot,
                        styles = slotStyles,
                        onSetColors = navigator::setSlotColors,
                    )
                }
            }
        }
    }
}
