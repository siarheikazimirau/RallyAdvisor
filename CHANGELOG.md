# Changelog

One version for Android and iOS. The version and build number live in `iosApp/Version.xcconfig`.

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
