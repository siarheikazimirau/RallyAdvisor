package com.kazimirau.rallyadvisor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kazimirau.rallyadvisor.recce.RecceScreen
import com.kazimirau.rallyadvisor.recce.RecceSettingsScreen
import com.kazimirau.rallyadvisor.recce.RecceViewModel
import com.kazimirau.rallyadvisor.recce.SettingsScreen

/** Which screen the Recce mode shows: the Recce screen itself, the grade settings, or the Recce app settings. */
private enum class RecceSubScreen { None, Grades, AppSettings }

/**
 * [backHandler] is a platform hook: while a settings screen is open it must call `onBack` when the system Back action
 * happens, so that Back closes it (for the grade settings it acts as Cancel). The default does nothing (for platforms
 * without a Back action).
 * [onSettingsOpenChange] reports whether either settings screen is showing (false again when Recce leaves the screen).
 */
@Composable
fun App(
    viewModel: RecceViewModel,
    backHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> },
    onSwitchMode: () -> Unit = {},
    onSettingsOpenChange: (Boolean) -> Unit = {},
    version: String = "",
    volumeKeysAvailable: Boolean = true,
) {
    val state by viewModel.state.collectAsState()
    val config by viewModel.config.collectAsState()
    val library by viewModel.library.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var subScreen by remember { mutableStateOf(RecceSubScreen.None) }
    val settingsOpen = subScreen != RecceSubScreen.None
    backHandler(settingsOpen) { subScreen = RecceSubScreen.None }
    // The platform needs to know (the volume keys act only on the Recce screen itself, not in its settings).
    LaunchedEffect(settingsOpen) { onSettingsOpenChange(settingsOpen) }
    DisposableEffect(Unit) { onDispose { onSettingsOpenChange(false) } }

    when (subScreen) {
        RecceSubScreen.Grades -> SettingsScreen(
            appliedConfig = config,
            library = library,
            onSave = { lib, cfg ->
                viewModel.updateLibrary(lib)
                viewModel.applyConfig(cfg)
                subScreen = RecceSubScreen.None
            },
            onLibraryChange = viewModel::updateLibrary,
            onCancel = { subScreen = RecceSubScreen.None },
        )
        RecceSubScreen.AppSettings -> RecceSettingsScreen(
            settings = settings,
            onChange = viewModel::updateSettings,
            version = version,
            onBack = { subScreen = RecceSubScreen.None },
            volumeKeysAvailable = volumeKeysAvailable,
        )
        RecceSubScreen.None -> RecceScreen(
            state = state,
            settings = settings,
            onSetStraight = viewModel::setStraight,
            onOpenSettings = { subScreen = RecceSubScreen.AppSettings },
            onOpenGrades = { subScreen = RecceSubScreen.Grades },
            onSwitchMode = onSwitchMode,
        )
    }
}
