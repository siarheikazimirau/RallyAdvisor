package com.kazimirau.rallyadvisor.ios

import androidx.compose.ui.window.ComposeUIViewController
import com.kazimirau.rallyadvisor.app.AppRoot
import com.kazimirau.rallyadvisor.recce.MonotonicClock
import platform.UIKit.UIViewController

/** The root view controller of the iOS app. The Swift shell hosts it. */
fun MainViewController(): UIViewController {
    IosApp.start()
    return ComposeUIViewController {
        AppRoot(
            navigator = IosApp.navigator,
            recce = IosApp.recce,
            liaison = IosApp.liaisonModel,
            wallClock = IosWallClock,
            monotonic = MonotonicClock,
            appVersion = IosApp.appVersion,
            onStartGps = IosApp.liaisonController::userStart,
            onStopGps = IosApp.liaisonController::userStop,
            // Close app and the volume keys do not exist on iOS.
            onCloseApp = null,
            volumeKeysAvailable = false,
            bleButtonStatus = IosApp.bleButton.status,
        )
    }
}
