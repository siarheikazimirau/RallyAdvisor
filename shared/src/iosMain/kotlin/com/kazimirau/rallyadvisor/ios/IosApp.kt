package com.kazimirau.rallyadvisor.ios

import com.kazimirau.rallyadvisor.app.AppMode
import com.kazimirau.rallyadvisor.app.AppNavigator
import com.kazimirau.rallyadvisor.app.activeMode
import com.kazimirau.rallyadvisor.app.requiresPortrait
import com.kazimirau.rallyadvisor.liaison.DistanceTracker
import com.kazimirau.rallyadvisor.liaison.LiaisonModel
import com.kazimirau.rallyadvisor.recce.MonotonicClock
import com.kazimirau.rallyadvisor.recce.RecceViewModel
import com.kazimirau.rallyadvisor.recce.ZeroReference
import com.kazimirau.rallyadvisor.resources.Res
import com.kazimirau.rallyadvisor.resources.migrated_scale_name
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSBundle
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationState
import platform.UIKit.UIApplicationWillResignActiveNotification

/**
 * The objects that must live as long as the process, built the way `RallyAdvisorApp` and `MainActivity.onCreate` build
 * them on Android, and the lifecycle hooks `MainActivity` runs: Recce sensors, keep-awake, the orientation lock, the flush.
 */
@OptIn(ExperimentalForeignApi::class)
object IosApp {
    val navigator: AppNavigator by lazy { AppNavigator(UserDefaultsAppSettingsStorage()) }

    val liaisonModel: LiaisonModel by lazy {
        LiaisonModel(UserDefaultsLiaisonStorage(), IosWallClock, MonotonicClock, DistanceTracker())
    }

    val recce: RecceViewModel by lazy {
        RecceViewModel(
            source = IosOrientationSource(),
            zero = ZeroReference(UserDefaultsZeroStorage()),
            configStorage = UserDefaultsGradeConfigStorage(),
            libraryStorage = UserDefaultsScaleLibraryStorage(),
            migratedScaleName = runBlocking { getString(Res.string.migrated_scale_name) },
            settingsStorage = UserDefaultsRecceSettingsStorage(),
            clock = MonotonicClock,
        )
    }

    val liaisonController: IosLiaisonController by lazy {
        IosLiaisonController(liaisonModel) { navigator.screen.value.activeMode == AppMode.Liaison }
    }

    /** Held while tracking runs. */
    val bleButton: IosBleButton by lazy { IosBleButton { liaisonModel.tapReset() } }

    val appVersion: String
        get() = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

    /** Read by the Swift app delegate: Recce stays upright on the wheel, every other screen follows the phone. */
    var portraitOnly: Boolean = false
        private set

    private val appActive = MutableStateFlow(UIApplication.sharedApplication.applicationState == UIApplicationState.UIApplicationStateActive)
    private var started = false

    /** Once per process, before the first screen: a fresh launch re-evaluates the start screen. */
    fun start() {
        if (started) return
        started = true
        navigator.onLaunch()
        val center = NSNotificationCenter.defaultCenter
        val main = NSOperationQueue.mainQueue
        center.addObserverForName(UIApplicationDidBecomeActiveNotification, null, main) { appActive.value = true }
        center.addObserverForName(UIApplicationWillResignActiveNotification, null, main) { appActive.value = false }
        // The user may not come back soon, and iOS may end the process without a call: write the unsaved distance now.
        center.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, main) { liaisonModel.flush() }

        val scope = MainScope()
        // Recce's sensors run only while Recce is the active mode and the app is in the foreground.
        scope.launch {
            combine(navigator.screen.map { it.activeMode == AppMode.Recce }, appActive) { recceOn, active -> recceOn && active }
                .distinctUntilChanged()
                .collectLatest { run -> if (run) recce.run() }
        }
        // GPS runs while Liaison is the active mode and survives the app going to the background (background location).
        // Back in the foreground it starts again unless the user stopped it; leaving Liaison stops it and forgets a Stop.
        scope.launch {
            combine(navigator.screen.map { it.activeMode == AppMode.Liaison }, appActive) { liaisonOn, active -> liaisonOn to active }
                .distinctUntilChanged()
                .collect { (liaisonOn, active) ->
                    when {
                        liaisonOn && active -> liaisonController.ensureRunning()
                        !liaisonOn -> {
                            liaisonModel.clearUserStop()
                            liaisonController.stop()
                        }
                    }
                }
        }
        // The Bluetooth button works while tracking runs, if the rider turned it on; turning it off forgets the button.
        scope.launch {
            combine(liaisonModel.state.map { it.tracking }, navigator.bleButtonResets) { tracking, on -> tracking && on }
                .distinctUntilChanged()
                .collect(bleButton::hold)
        }
        scope.launch { navigator.bleButtonResets.collect { on -> if (!on) bleButton.forget() } }
        // The screen stays on in Recce always, and in Liaison when the setting is on.
        scope.launch(Dispatchers.Main) {
            combine(navigator.screen, navigator.keepScreenOn) { screen, keepOn ->
                when (screen.activeMode) {
                    AppMode.Recce -> true
                    AppMode.Liaison -> keepOn
                    null -> false
                }
            }.collect { on -> UIApplication.sharedApplication.idleTimerDisabled = on }
        }
        scope.launch(Dispatchers.Main) {
            navigator.screen.map { it.requiresPortrait() }.distinctUntilChanged().collect { portrait ->
                portraitOnly = portrait
                applyOrientationLock(portrait)
            }
        }
    }
}
