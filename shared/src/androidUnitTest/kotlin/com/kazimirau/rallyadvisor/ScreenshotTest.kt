package com.kazimirau.rallyadvisor

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RoborazziRule
import com.github.takahirom.roborazzi.captureRoboImage
import com.kazimirau.rallyadvisor.app.RallyTheme
import com.kazimirau.rallyadvisor.liaison.DistanceTracker
import com.kazimirau.rallyadvisor.liaison.EditorTarget
import com.kazimirau.rallyadvisor.liaison.GpsFix
import com.kazimirau.rallyadvisor.liaison.LiaisonModel
import com.kazimirau.rallyadvisor.liaison.LiaisonScreen
import com.kazimirau.rallyadvisor.liaison.LiaisonSettingsScreen
import com.kazimirau.rallyadvisor.liaison.LiaisonSnapshot
import com.kazimirau.rallyadvisor.liaison.LiaisonStorage
import com.kazimirau.rallyadvisor.liaison.WallClock
import com.kazimirau.rallyadvisor.recce.Clock
import com.kazimirau.rallyadvisor.recce.GradeConfig
import com.kazimirau.rallyadvisor.recce.ScaleLibrary
import com.kazimirau.rallyadvisor.recce.SettingsScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshot tests of the screens a driver reads at a glance. Robolectric draws them on the JVM (native graphics) and
 * Roborazzi compares each picture with the reference PNG in `shared/screenshots/`:
 * - `./gradlew :shared:verifyRoborazziDebug` fails when a screen looks different (diff images in `shared/build/outputs/roborazzi`);
 * - `./gradlew :shared:recordRoborazziDebug` writes new reference PNGs after an intended change (review them, then commit).
 * A plain `testDebugUnitTest` only renders the screens (it catches crashes, not visual changes).
 * The clock is fixed and nothing animates, so the pictures are the same on every run on the same JDK and OS.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Below API 26 Robolectric does not capture real pictures; 35 is the newest platform this Robolectric ships with a
// stable image of and matches the emulator used for the instrumented tests.
@Config(sdk = [35])
class ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val roborazzi = RoborazziRule(compose, compose.onRoot())

    private fun shoot(name: String, content: @Composable () -> Unit) {
        compose.setContent { RallyTheme { content() } }
        // Compose resources (fonts, strings) load asynchronously: let the clock run until the screen has drawn them.
        compose.mainClock.advanceTimeBy(2_000L)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/$name.png")
    }

    // 12:34:56 local time (UTC offset 0), arrival 13:00:00; Odometer 1 at 12.34 km, Odometer 2 at 101.70 km.
    private object Wall : WallClock {
        override fun nowMillis(): Long = (12 * 3600L + 34 * 60 + 56) * 1000
        override fun utcOffsetMillis(atMillis: Long): Long = 0L
    }

    private object Monotonic : Clock {
        override fun nowMs(): Long = 100_000L
    }

    private class Storage : LiaisonStorage {
        override fun load() = LiaisonSnapshot(odometer1Mm = 12_340_000L, odometer2Mm = 101_700_000L, arrivalMillis = 13 * 3600_000L)
        override fun save(snapshot: LiaisonSnapshot) = Unit
    }

    /** A Liaison model with GPS on and a good fix at 54 km/h, so the screen shows the green dot and a speed. */
    private fun liaisonModel() = LiaisonModel(Storage(), Wall, Monotonic, DistanceTracker()).apply {
        setPermission(true)
        setLocationEnabled(true)
        setTracking(true)
        onFix(GpsFix(timeMs = 100_000L, latitude = 54.0, longitude = 27.0, accuracyM = 5f, speedMps = 15f))
    }

    @Composable
    private fun Liaison(model: LiaisonModel = liaisonModel()) = LiaisonScreen(
        model = model,
        wallClock = Wall,
        monotonic = Monotonic,
        onSwitchMode = {},
        onOpenSettings = {},
        onStartGps = {},
        onStopGps = {},
    )

    @Test
    @Config(qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun liaisonPortrait() = shoot("liaison-portrait") { Liaison() }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land-xxhdpi")
    fun liaisonLandscape() = shoot("liaison-landscape") { Liaison() }

    /** The digit editor takes over the screen in landscape; its 48 dp arrows must still fit the short side. */
    @Test
    @Config(qualifiers = "w891dp-h411dp-land-xxhdpi")
    fun liaisonEditorLandscape() = shoot("liaison-editor-landscape") {
        Liaison(liaisonModel().apply { openOdometerEditor(EditorTarget.Odometer2) })
    }

    @Test
    @Config(qualifiers = "ru-w411dp-h891dp-port-xxhdpi")
    fun liaisonPortraitRussian() = shoot("liaison-portrait-ru") { Liaison() }

    /** Liaison settings on Android: the "Integration with third-party services" group with the OsmAnd widget switch (off). */
    @Composable
    private fun LiaisonSettings(osmandOn: Boolean = false) = LiaisonSettingsScreen(
        keepScreenOn = true,
        onKeepScreenOn = {},
        volumeKeyResets = true,
        onVolumeKeyResets = {},
        previousTrackResets = false,
        onPreviousTrackResets = {},
        useMiles = false,
        onUseMiles = {},
        version = "1.0",
        onBack = {},
        osmandWidgets = osmandOn,
        onOsmandWidgets = {},
        osmandAvailable = true,
    )

    @Test
    @Config(qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun liaisonSettings() = shoot("liaison-settings") { LiaisonSettings() }

    @Test
    @Config(qualifiers = "ru-w411dp-h891dp-port-xxhdpi")
    fun liaisonSettingsRussian() = shoot("liaison-settings-ru") { LiaisonSettings() }

    /** With the OsmAnd switch on, the hint how to add the widgets in OsmAnd appears under it. */
    @Test
    @Config(qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun liaisonSettingsOsmandOn() = shoot("liaison-settings-osmand-on") { LiaisonSettings(osmandOn = true) }

    @Test
    @Config(qualifiers = "ru-w411dp-h891dp-port-xxhdpi")
    fun liaisonSettingsOsmandOnRussian() = shoot("liaison-settings-osmand-on-ru") { LiaisonSettings(osmandOn = true) }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun gradeScale() = shoot("grade-scale") {
        SettingsScreen(
            appliedConfig = GradeConfig(),
            library = ScaleLibrary.initial(GradeConfig(), "Custom"),
            onSave = { _, _ -> },
            onLibraryChange = {},
            onCancel = {},
        )
    }
}
