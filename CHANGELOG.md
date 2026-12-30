# Changelog

One version for Android and iOS. The version and build number live in `iosApp/Version.xcconfig`.

## 0.7.1 (build 27) - 2026-12-30

Android: the "previous track" button of a headset resets Odometer 1. No changes for iOS users.

- **"Previous track" resets Odometer 1 (Android):** while GPS tracking runs, "previous track" on a Bluetooth headset or a handlebar remote resets Odometer 1, the same as a tap on its card, also with another app in front, the screen off or music playing. Next, play and pause go on to the music app; volume and call buttons are not touched. Thanks to @temichus (#10).
- **Off by default:** turn on **“Previous track” button resets Odometer 1** in the Liaison settings. Stop GPS or turning the switch off gives the button back at once. No new permissions.
- **Known limitations:** after a pause from the headset, "previous track" controls the music app until the music plays again; after a pause on the phone's screen, "play" on the headset does not start the music; on Android 7 a music app that starts after GPS keeps the buttons.
- **Settings screen:** switch labels keep a 12 dp gap to the switch, so long labels wrap instead of touching it.
- **Tested:** by the contributor on a Pixel 7 (Android 17) with a Cardo headset and Spotify. Other headsets, remotes and music apps were not tried.

## 0.7.0 (build 26) - 2026-12-29

Android: the odometers on the OsmAnd map. No changes for iOS users.

- **OsmAnd widgets (Android):** both odometers can be shown as widgets on the map of OsmAnd, OsmAnd+ or the nightly build, in km or miles; a tap on the ODO 1 widget resets Odometer 1. Thanks to @temichus (#9).
- **Off by default:** turn on "OsmAnd widget" under "Integration with third-party services" in the Liaison settings. While it is off, RallyAdvisor does not contact OsmAnd. Allow RallyAdvisor once in OsmAnd's dialog, then add the widgets in OsmAnd: Menu, Configure screen, Right panel (#11).
- **Licence:** the Android build now includes OsmAnd API files under GPL 3.0 (see `third_party/osmand-api/`).
- **Tested:** the switch and widgets on an Android 15 emulator with OsmAnd 5.5.4. OsmAnd+ and the nightly build were not tried.

## 0.6.3 (build 25) - 2026-12-17

Accessibility and polish; no new features.

- **Icons:** the text characters used as icons (mode arrows, settings gear, slot "three dots" menu, digit-editor arrows, the tick in menus) are now Lucide vector icons. The gear is announced as "Settings" / "Настройки".
- **Touch targets:** the digit-editor arrows, the colour dots of the slot menu, the info button and the preview header are at least 48 dp (the slot menu is 312 dp wide, up from 274). Tappable rows are announced as buttons; the current slot type and colour are announced as selected.
- **Notification:** the Liaison tracking notification has its own status-bar icon (a map pin) instead of a system drawable.
- **Tests:** screenshot tests (Roborazzi + Robolectric) for Liaison in portrait, Russian, landscape, the landscape digit editor and the grade scale screen; 437 JVM unit tests now.
- **Docs:** README notes that Google Play is in closed testing.

## 0.6.2 (build 24) - 2026-12-17

Maintenance release, no new features.

- **Libraries:** Kotlin 2.3.21, Compose Multiplatform 1.11.1, AndroidX activity 1.13.0, core 1.18.0, lifecycle 2.10.0, kotlinx-coroutines 1.11.0, AndroidX Test runner 1.7.0 and ext-junit 1.3.0. These are the newest versions that work with AGP 8.13 and compileSdk 36.
- **Recce:** the steering-wheel view model is created once per app process (as on iOS), so the calibration survives Android rebuilding the screen.
- **One version number:** Android `versionName` / `versionCode` and iOS `MARKETING_VERSION` / `CURRENT_PROJECT_VERSION` come from `iosApp/Version.xcconfig`. The iOS build number moves from 1 to 24 to match Android.
- **Build:** `kotlinOptions` replaced by `compilerOptions`; the version shown in settings comes from `BuildConfig.VERSION_NAME`; the Intel simulator target (`iosX64`) is removed.
- **Code:** the grade-scale settings screen and the Liaison screen are split into smaller files (code moved, no behaviour change).
- **Repository:** GitHub Actions workflow for tests, release build and Lint (currently disabled).

## 0.6.1 (Android 23, iOS build 1)

First source release. New app icon; Liaison: one Start GPS / Stop GPS button with a GPS-fix dot, centred arrival card, landscape sizing; Recce: bigger grade when peak and angle are hidden, outlined "Set straight", "Hysteresis" renamed "Dead zone".
